"""Compile tokenizer.json into tok.bin: raw-byte vocab, merges as id pairs.

Format (little endian):
  "TBPE" u32 version u32 vocab u32 merges
  vocab: for each id 0..V-1  u16 len + len bytes (raw UTF-8 bytes of the token)
  merges: for each merge (rank order) u32 left u32 right u32 out
"""
import json, struct, sys

def byte_decoder():
    bs = list(range(ord("!"), ord("~") + 1)) + list(range(ord("¡"), ord("¬") + 1)) + list(range(ord("®"), ord("ÿ") + 1))
    cs = bs[:]; n = 0
    for b in range(256):
        if b not in bs:
            bs.append(b); cs.append(256 + n); n += 1
    return {chr(c): b for b, c in zip(bs, cs)}

def main(src='/workspace/tiny/tokenizer.json', out='/workspace/tiny/out/tok.bin'):
    t = json.load(open(src))
    assert t['model']['type'] == 'BPE'
    dec = byte_decoder()
    vocab = t['model']['vocab']
    V = max(vocab.values()) + 1
    toks = [None] * V
    for s, i in vocab.items():
        toks[i] = bytes(dec[ch] for ch in s)
    assert all(x is not None for x in toks), 'gap in ids'
    by_bytes = {b: i for i, b in enumerate(toks)}
    merges = []
    for m in t['model']['merges']:
        a, b = m if isinstance(m, list) else m.split(' ', 1)
        ai = by_bytes.get(bytes(dec[ch] for ch in a))
        bi = by_bytes.get(bytes(dec[ch] for ch in b))
        oi = by_bytes.get(bytes(dec[ch] for ch in a + b))
        if ai is None or bi is None or oi is None:
            raise SystemExit('merge not resolvable: %r' % (m,))
        merges.append((ai, bi, oi))
    with open(out, 'wb') as f:
        f.write(b'TBPE'); f.write(struct.pack('<III', 1, V, len(merges)))
        for b in toks:
            if len(b) > 0xFFFF: raise SystemExit('token too long')
            f.write(struct.pack('<H', len(b))); f.write(b)
        for a, b, o in merges:
            f.write(struct.pack('<III', a, b, o))
    import os
    print('wrote', out, os.path.getsize(out), 'bytes; vocab', V, 'merges', len(merges))

if __name__ == '__main__':
    main(*sys.argv[1:])
