import argparse, json, os, sys, time, random
import torch, torch.nn.functional as F
sys.path.insert(0, os.path.dirname(__file__))
from model import Config, TinyLM
import load_bin, data
from tokenizers import Tokenizer

TOK = '/workspace/tiny/tokenizer.json'
BASE = '/workspace/tiny/model.bin'
CK = '/workspace/tiny/out/slot.pt'

def cfg_of(h):
    return Config(arm='ple', vocab_size=h['vocab_size'], out_vocab_size=None, d_model=h['d_model'],
                  n_layers=h['n_layers'], n_heads=h['n_heads'], ffn_hidden=h['ffn_hidden'], seq_len=h['seq_len'],
                  ple_dim=h['ple_dim'], rope_theta=h['rope_theta'])

def build_base():
    h, sd = load_bin.read(BASE)
    m = TinyLM(cfg_of(h))
    missing = m.load_state_dict({k: v for k, v in sd.items()}, strict=False)
    assert not missing.missing_keys or set(missing.missing_keys) <= {'head.weight'}, missing
    return m, h

def encode(tok, pairs, maxlen=256):
    xs, ys = [], []
    for p, a in pairs:
        pi = tok.encode(p, add_special_tokens=False).ids
        ai = tok.encode(a, add_special_tokens=False).ids + [0]
        ids = (pi + ai)[:maxlen]
        lab = ([-1] * len(pi) + ai)[:maxlen]
        xs.append(ids); ys.append(lab)
    return xs, ys

def batches(xs, ys, bs, rng):
    idx = list(range(len(xs))); rng.shuffle(idx)
    for i in range(0, len(idx) - bs + 1, bs):
        sel = idx[i:i + bs]
        L = max(len(xs[j]) for j in sel)
        X = torch.zeros(len(sel), L, dtype=torch.long); Y = torch.full((len(sel), L), -1, dtype=torch.long)
        for r, j in enumerate(sel):
            X[r, :len(xs[j])] = torch.tensor(xs[j]); Y[r, :len(ys[j])] = torch.tensor(ys[j])
        yield X[:, :-1], Y[:, 1:]

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--steps', type=int, default=150)
    ap.add_argument('--bench', type=int, default=0)
    ap.add_argument('--lr', type=float, default=1e-3)
    ap.add_argument('--total', type=int, default=900)
    a = ap.parse_args()
    torch.manual_seed(0); torch.set_num_threads(1)
    tok = Tokenizer.from_file(TOK)
    pairs = data.train_set()
    xs, ys = encode(tok, pairs)
    rng = random.Random(1)
    if os.path.exists(CK):
        ck = torch.load(CK, map_location='cpu', weights_only=False)
        m = TinyLM(cfg_of(ck['h'])); m.load_state_dict(ck['state']); h = ck['h']; step = ck['step']
        print('resumed at', step)
    else:
        m, h = build_base(); step = 0
    m.train()
    opt = torch.optim.AdamW(m.parameters(), lr=a.lr, weight_decay=0.01)
    t0 = time.time(); n = 0; run = 0.0
    lim = a.bench or a.steps
    for X, Y in batches(xs, ys, 16, rng):
        logits, loss = m(X, Y)
        opt.zero_grad(); loss.backward()
        torch.nn.utils.clip_grad_norm_(m.parameters(), 1.0)
        # cosine decay over the planned total
        for g in opt.param_groups: g['lr'] = a.lr * (0.1 + 0.9 * max(0.0, 1 - step / a.total))
        opt.step(); step += 1; n += 1; run += float(loss)
        if n % 20 == 0:
            print(f'step {step} loss {run/20:.4f} {time.time()-t0:.1f}s', flush=True); run = 0.0
            torch.save({'h': h, 'state': m.state_dict(), 'step': step}, CK)
        if n >= lim: break
    os.makedirs('/workspace/tiny/out', exist_ok=True)
    torch.save({'h': h, 'state': m.state_dict(), 'step': step}, CK)
    print('saved step', step, 'in', round(time.time() - t0, 1), 's')

if __name__ == '__main__':
    main()
