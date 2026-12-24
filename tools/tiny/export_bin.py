"""Quantise a fine-tuned slot checkpoint to the PLE int4 binary and write a golden logits file."""
import hashlib, json, os, struct, sys
import numpy as np, torch
sys.path.insert(0, os.path.dirname(__file__))
from model import Config, TinyLM
import load_bin

GROUP = 128
MAGIC = 0x00454C50

def quant_pack(w, group=GROUP):
    w = w.float(); shape = w.shape
    x = w.reshape(-1, shape[-1]); rows, cols = x.shape
    ng = (cols + group - 1) // group
    q = torch.zeros(rows, cols); dq = torch.zeros(rows, cols); sc = torch.zeros(rows, ng)
    for gi in range(ng):
        a, b = gi * group, min((gi + 1) * group, cols)
        seg = x[:, a:b]
        s = (seg.abs().amax(dim=1, keepdim=True) / 7).clamp_min(1e-8).half().float()
        sc[:, gi] = s.squeeze(1)
        qi = torch.clamp(torch.round(seg / s), -7, 7)
        q[:, a:b] = qi; dq[:, a:b] = qi * s
    codes = (q.to(torch.int16) + 8).to(torch.uint8).numpy()
    nb = (cols + 1) // 2
    packed = np.zeros((rows, nb), dtype=np.uint8)
    lo = codes[:, 0::2]; hi = codes[:, 1::2]
    packed[:, :lo.shape[1]] = lo; packed[:, :hi.shape[1]] |= (hi << 4)
    return packed.reshape(-1), sc.numpy().astype(np.float16).reshape(-1), dq.reshape(shape)

def main():
    ck = torch.load('/workspace/tiny/out/slot.pt', map_location='cpu', weights_only=False)
    h = ck['h']
    cfg = Config(arm='ple', vocab_size=h['vocab_size'], out_vocab_size=None, d_model=h['d_model'],
                 n_layers=h['n_layers'], n_heads=h['n_heads'], ffn_hidden=h['ffn_hidden'], seq_len=h['seq_len'],
                 ple_dim=h['ple_dim'], rope_theta=h['rope_theta'])
    m = TinyLM(cfg); m.load_state_dict(ck['state']); m.eval()
    sd = m.state_dict()
    plan = [("tok_emb.weight", True), ("ple_model_proj.weight", True), ("ple_proj_norm.weight", False), ("ple_table.weight", True)]
    for i in range(cfg.n_layers):
        p = f"blocks.{i}."
        plan += [(p+"attn_norm.weight", False), (p+"attn.qkv.weight", True), (p+"attn.proj.weight", True),
                 (p+"ffn_norm.weight", False), (p+"ffn.gate.weight", True), (p+"ffn.up.weight", True), (p+"ffn.down.weight", True),
                 (p+"ple_gate.weight", True), (p+"ple_proj.weight", True), (p+"ple_norm.weight", False)]
    plan.append(("out_norm.weight", False))
    dq_sd = {k: v.clone() for k, v in sd.items()}
    blobs = []
    for name, quant in plan:
        t = sd[name]
        if quant:
            packed, scales, dq = quant_pack(t)
            dq_sd[name] = dq
            blobs.append(('Q', t.shape, packed, scales))
        else:
            blobs.append(('F', t.shape, t.contiguous().numpy().astype(np.float32), None))
    out = '/workspace/tiny/out/model-slot.bin'
    with open(out, 'wb') as f:
        f.write(struct.pack('<IIII', MAGIC, 1, 56, 1))
        f.write(struct.pack('<II', cfg.vocab_size, h['out_vocab']))
        for v in [cfg.d_model, cfg.n_layers, cfg.n_heads, cfg.ffn_hidden, cfg.ple_dim, cfg.seq_len, GROUP]:
            f.write(struct.pack('<i', v))
        f.write(struct.pack('<f', cfg.rope_theta))
        for kind, shape, a, b in blobs:
            if kind == 'Q':
                f.write(struct.pack('<i', GROUP)); f.write(a.tobytes()); f.write(b.tobytes())
            else:
                f.write(a.tobytes())
    size = os.path.getsize(out)
    sha = hashlib.sha256(open(out, 'rb').read()).hexdigest()
    print('wrote', out, size, 'bytes', sha)

    if 'head.weight' in dq_sd: dq_sd['head.weight'] = dq_sd['tok_emb.weight']
    gold = TinyLM(cfg); gold.load_state_dict(dq_sd); gold.eval()
    prompt = [1, 500, 1000, 200, 42, 777, 13, 99]
    with torch.no_grad():
        logits, _ = gold(torch.tensor([prompt]))
    last = logits[0, -1].numpy().astype(np.float32)[:h['out_vocab']]
    json.dump({'prompt': prompt, 'logits': [float(x) for x in last]}, open('/workspace/tiny/out/golden.json', 'w'))
    print('golden top5', np.argsort(last)[-5:][::-1].tolist(), 'range', float(last.min()), float(last.max()))
    json.dump({'size': size, 'sha256': sha, 'step': ck['step']}, open('/workspace/tiny/out/model.json', 'w'), indent=1)

if __name__ == '__main__':
    main()
