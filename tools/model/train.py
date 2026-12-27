"""Train the Hisab answer model, in chunks, on a CPU.

Each call trains --steps more steps and checkpoints, so a run can be stopped and resumed without losing work.
--gen evaluates the held-out questions and prints the counts the report is built from.
"""
import argparse, json, math, os, random, sys, time
import torch, torch.nn.functional as F
from tokenizers import Tokenizer
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from model import Cfg, LM, count

PAD, EOS = 0, 3


def load(d):
    tr = [json.loads(l) for l in open(d + "/train.jsonl", encoding="utf-8")]
    he = [json.loads(l) for l in open(d + "/heldout.jsonl", encoding="utf-8")]
    return tr, he


def prompt(e):
    return "Q: " + e["q"] + "\nF: " + e["f"] + "\nA: "


def encode(tok, ex, seq):
    p = tok.encode(prompt(ex), add_special_tokens=False).ids
    a = tok.encode(ex["a"], add_special_tokens=False).ids + [EOS]
    ids = (p + a)[:seq]
    lab = ([-100] * len(p) + a)[:seq]
    return ids, lab


def batches(data, bs, seq, rng):
    order = list(range(len(data))); rng.shuffle(order)
    for i in range(0, len(order) - bs + 1, bs):
        sel = order[i:i + bs]
        L = max(len(data[j][0]) for j in sel)
        X = torch.zeros(len(sel), L, dtype=torch.long)
        Y = torch.full((len(sel), L), -100, dtype=torch.long)
        for r, j in enumerate(sel):
            ids, lab = data[j]
            X[r, :len(ids)] = torch.tensor(ids); Y[r, :len(lab)] = torch.tensor(lab)
        yield X[:, :-1], Y[:, 1:]


@torch.no_grad()
def generate_batch(m, tok, pids_list, n=44):
    """Greedy decode a batch. Each row keeps its own length, so a padded row never reads a pad token as context."""
    B = len(pids_list)
    W = min(m.c.seq, max(len(p) for p in pids_list) + n)
    X = torch.zeros(B, W, dtype=torch.long)
    lens = [len(p) for p in pids_list]
    for i, p in enumerate(pids_list):
        X[i, :len(p)] = torch.tensor(p)
    out = [[] for _ in range(B)]
    live = list(range(B))
    for _ in range(n):
        lg = m(X[:, :max(lens)])
        keep = []
        for i in live:
            t = int(lg[i, lens[i] - 1].argmax())
            if t == EOS or lens[i] >= W:
                continue
            out[i].append(t); X[i, lens[i]] = t; lens[i] += 1; keep.append(i)
        if not keep:
            break
        live = keep
    return [tok.decode(o).strip() for o in out]


def gate_en(kind, low, cat):
    """The app's own check (TinySlots.kindMatches), so a sentence that passes here would be shown."""
    has = lambda *w: any(x in low for x in w)
    c = (cat or "").lower()
    if kind == "balance":
        return (has("have", "balance", "there is", "total")) and not has("spent", "spend", "budget", "left", "received", "income", "day")
    if kind == "spend":
        return has("spent") and not has("budget", "left", "balance", "accounts", "received", "income", "a day")
    if kind == "spend_cat":
        return bool(c) and c in low and has("spent", "cost", "put") and not has("budget", "left", "balance", "accounts")
    if kind == "compare":
        return has("this month") and has("last month") and not has("budget", "balance", "left")
    if kind == "left":
        return has("left") and not has("budget", "balance", "spent", "received", "a day")
    if kind == "budget":
        return bool(c) and c in low and has("budget") and not has("balance", "accounts")
    if kind == "income":
        return has("received", "income", "got", "earned") and not has("spent", "spend", "budget", "balance", "left", "a day")
    if kind == "top":
        return bool(c) and c in low and has("biggest", "top", "most") and not has("budget", "balance")
    if kind == "average":
        return has("a day", "per day", "daily", "each day")
    return False


def structure(kind, s):
    """What has to hold whatever the language: one sentence, the right placeholders, no figure of its own."""
    t = " ".join(s.split())
    if not t.endswith(".") or t.count(".") != 1:
        return False
    want2 = kind in ("compare", "budget")
    if t.count("[AMT]") != 1 or t.count("[AMT2]") != (1 if want2 else 0):
        return False
    bare = t.replace("[AMT2]", "").replace("[AMT]", "")
    return not any(ch.isdigit() for ch in bare) and len(t) <= 200



def tf_eval(m, tok, held, bs=32):
    """Teacher-forced check: does the model, shown the right prefix, put the right token at every step? Cheap."""
    m.eval()
    data = [(e, *encode(tok, e, m.c.seq)) for e in held]
    rows = []
    for i in range(0, len(data), bs):
        chunk = data[i:i + bs]
        L = max(len(x[1]) for x in chunk)
        X = torch.zeros(len(chunk), L, dtype=torch.long)
        Y = torch.full((len(chunk), L), -100, dtype=torch.long)
        for r, (e, ids, lab) in enumerate(chunk):
            X[r, :len(ids)] = torch.tensor(ids); Y[r, :len(lab)] = torch.tensor(lab)
        with torch.no_grad():
            logits = m(X[:, :-1])
        pred = logits.argmax(-1); Yc = Y[:, 1:]
        for r, (e, ids, lab) in enumerate(chunk):
            mask = Yc[r] != -100
            n = int(mask.sum()); ok = int((pred[r][mask] == Yc[r][mask]).sum())
            rows.append({"kind": e["kind"], "lang": e["lang"], "q": e["q"], "want": e["a"],
                         "tok_acc": ok / max(1, n), "all_ok": ok == n})
    m.train()
    return rows


def tf_summary(rows):
    out = {}
    for lang in ("en", "ml"):
        sub = [r for r in rows if r["lang"] == lang]
        if sub:
            out[lang] = {"n": len(sub), "all_tokens_right": sum(r["all_ok"] for r in sub),
                         "tok_acc": round(sum(r["tok_acc"] for r in sub) / len(sub), 3)}
    for kind in sorted({r["kind"] for r in rows}):
        sub = [r for r in rows if r["kind"] == kind]
        out[kind] = {"n": len(sub), "all_tokens_right": sum(r["all_ok"] for r in sub),
                     "tok_acc": round(sum(r["tok_acc"] for r in sub) / len(sub), 3)}
    return out


def stratified(held, per):
    """A few held-out questions per kind and language, so a sample eval still covers every answer shape."""
    seen, out = {}, []
    for e in held:
        k = (e["kind"], e["lang"])
        if seen.get(k, 0) < per:
            seen[k] = seen.get(k, 0) + 1; out.append(e)
    return out


def evaluate(m, tok, held, bs=32, limit=None):
    m.eval()
    data = stratified(held, limit) if limit else held
    rows = []
    for i in range(0, len(data), bs):
        chunk = data[i:i + bs]
        pids = [tok.encode(prompt(e), add_special_tokens=False).ids for e in chunk]
        outs = generate_batch(m, tok, pids)
        for e, out in zip(chunk, outs):
            ok = " ".join(out.split()) == " ".join(e["a"].split())
            st = structure(e["kind"], out)
            g = gate_en(e["kind"], out.lower(), e["cat"]) if e["lang"] == "en" else None
            rows.append({"kind": e["kind"], "lang": e["lang"], "q": e["q"], "want": e["a"], "got": out,
                         "exact": ok, "usable": st, "gate": g})
    m.train()
    return rows


def summarize(rows):
    out = {}
    for lang in ("en", "ml"):
        sub = [r for r in rows if r["lang"] == lang]
        if not sub:
            continue
        out[lang] = {"n": len(sub), "exact": sum(r["exact"] for r in sub), "usable": sum(r["usable"] for r in sub),
                     "gate": (sum(1 for r in sub if r["gate"]) if lang == "en" else None)}
    for kind in sorted({r["kind"] for r in rows}):
        sub = [r for r in rows if r["kind"] == kind]
        out[kind] = {"n": len(sub), "exact": sum(r["exact"] for r in sub), "usable": sum(r["usable"] for r in sub)}
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dir", default="/tmp/hisab-model")
    ap.add_argument("--ck", default="")
    ap.add_argument("--steps", type=int, default=0)
    ap.add_argument("--total", type=int, default=6000)
    ap.add_argument("--bs", type=int, default=16)
    ap.add_argument("--lr", type=float, default=1e-3)
    ap.add_argument("--eval-every", type=int, default=0)
    ap.add_argument("--gen", action="store_true")
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--tf", action="store_true")
    ap.add_argument("--d", type=int, default=576); ap.add_argument("--layers", type=int, default=8)
    ap.add_argument("--ffn", type=int, default=1280); ap.add_argument("--heads", type=int, default=8)
    a = ap.parse_args()
    torch.manual_seed(0); torch.set_num_threads(1)
    tok = Tokenizer.from_file(a.dir + "/tok.json")
    tr, he = load(a.dir)
    cfg = Cfg(vocab=tok.get_vocab_size(), d=a.d, layers=a.layers, ffn=a.ffn, heads=a.heads)
    ck = a.ck or (a.dir + "/ck.pt")
    m = LM(cfg)
    opt = torch.optim.AdamW(m.parameters(), lr=a.lr, betas=(0.9, 0.95), weight_decay=0.01)
    step = 0
    if os.path.exists(ck):
        st = torch.load(ck, map_location="cpu", weights_only=False)
        if st["cfg"] == cfg.__dict__:
            m.load_state_dict(st["m"]); opt.load_state_dict(st["opt"]); step = st["step"]
            print("resumed at", step, flush=True)
        else:
            print("checkpoint config differs, starting fresh", flush=True)
    print("params", count(cfg), "train", len(tr), "held", len(he), "vocab", cfg.vocab, flush=True)
    if a.tf:
        rows = tf_eval(m, tok, he)
        print(json.dumps(tf_summary(rows), ensure_ascii=False, indent=1))
        with open(a.dir + "/tf.json", "w", encoding="utf-8") as f:
            json.dump({"step": step, "summary": tf_summary(rows), "rows": rows}, f, ensure_ascii=False, indent=1)
        for r in rows[:4]:
            print(r["lang"], "|", r["q"], "|", r["want"], "|", r["tok_acc"], r["all_ok"])
        return
    if a.gen:
        rows = evaluate(m, tok, he, limit=a.limit or None)
        s = summarize(rows)
        print(json.dumps(s, ensure_ascii=False, indent=1))
        with open(a.dir + "/gen.json", "w", encoding="utf-8") as f:
            json.dump({"step": step, "summary": s, "rows": rows}, f, ensure_ascii=False, indent=1)
        for r in rows[:6]:
            print(r["lang"], "|", r["q"], "\n  want:", r["want"], "\n  got :", r["got"], "|", r["exact"], r["usable"], r["gate"])
        return
    if a.steps <= 0:
        return
    data = [encode(tok, e, cfg.seq) for e in tr]
    rng = random.Random(step)
    t0 = time.time(); ntok = 0; seen = 0; losses = []
    m.train()
    while seen < a.steps:
        for X, Y in batches(data, a.bs, cfg.seq, rng):
            logits = m(X)
            loss = F.cross_entropy(logits.reshape(-1, logits.shape[-1]), Y.reshape(-1), ignore_index=-100)
            opt.zero_grad(set_to_none=True)
            loss.backward()
            torch.nn.utils.clip_grad_norm_(m.parameters(), 1.0)
            # cosine decay over the whole run, warmup over the first 100 steps
            g = step + seen
            lr = a.lr * (min(1.0, (g + 1) / 100) * (0.1 + 0.9 * 0.5 * (1 + math.cos(math.pi * min(1.0, g / a.total)))))
            for pg in opt.param_groups:
                pg["lr"] = lr
            opt.step()
            seen += 1; ntok += int((Y != -100).sum())
            losses.append(float(loss.detach()))
            if seen % 20 == 0:
                el = time.time() - t0
                print(f"step {step+seen} loss {sum(losses[-20:])/len(losses[-20:]):.4f} "
                      f"lr {lr:.2e} tok/s {ntok/el:.0f} elapsed {el:.0f}s", flush=True)
            if a.eval_every and (step + seen) % a.eval_every == 0:
                rows = evaluate(m, tok, he, limit=216)
                s = summarize(rows)
                print("  eval", (step + seen), json.dumps({k: s[k] for k in s if k in ("en", "ml")}, ensure_ascii=False), flush=True)
                with open(a.dir + "/history.jsonl", "a", encoding="utf-8") as f:
                    f.write(json.dumps({"step": step + seen, "loss": sum(losses[-20:]) / len(losses[-20:]), "s": {k: s[k] for k in s if k in ("en", "ml")}}) + "\n")
                m.train()
            if seen >= a.steps:
                break
    torch.save({"m": m.state_dict(), "opt": opt.state_dict(), "step": step + seen, "cfg": cfg.__dict__}, ck)
    el = time.time() - t0
    print(f"saved {ck} at step {step+seen}; {seen} steps in {el:.0f}s, {ntok/el:.0f} tok/s", flush=True)


if __name__ == "__main__":
    main()
