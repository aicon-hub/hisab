"""Read the PLE int4 binary (slvDev/esp32-ai format, MIT) into torch tensors."""
import struct, numpy as np, torch

GROUP_DEFAULT = 128

def dequant(packed, scales, rows, cols, group):
    nb = (cols + 1) // 2
    p = np.frombuffer(packed, dtype=np.uint8).reshape(rows, nb).astype(np.int16)
    lo = p & 0x0F
    hi = (p >> 4) & 0x0F
    codes = np.empty((rows, nb * 2), dtype=np.int16)
    codes[:, 0::2] = lo
    codes[:, 1::2] = hi
    codes = codes[:, :cols].astype(np.float32) - 8.0
    sc = np.frombuffer(scales, dtype=np.float16).reshape(rows, -1).astype(np.float32)
    out = np.empty((rows, cols), dtype=np.float32)
    for gi in range(sc.shape[1]):
        a, b = gi * group, min((gi + 1) * group, cols)
        out[:, a:b] = codes[:, a:b] * sc[:, gi:gi + 1]
    return out

def read(path):
    b = open(path, 'rb').read()
    magic, ver, hbytes, flags = struct.unpack_from('<IIII', b, 0)
    assert magic == 0x00454C50, hex(magic)
    vocab, out_vocab = struct.unpack_from('<II', b, 16)
    d_model, n_layers, n_heads, ffn, ple_dim, seq_len, group = struct.unpack_from('<7i', b, 24)
    rope_theta = struct.unpack_from('<f', b, 52)[0]
    cfg = dict(vocab_size=vocab, out_vocab=out_vocab, d_model=d_model, n_layers=n_layers,
               n_heads=n_heads, ffn_hidden=ffn, ple_dim=ple_dim, seq_len=seq_len,
               rope_theta=rope_theta, group=group, tied=bool(flags & 1))
    plan = [("tok_emb.weight", (vocab, d_model), True),
            ("ple_model_proj.weight", (n_layers * ple_dim, d_model), True),
            ("ple_proj_norm.weight", (ple_dim,), False),
            ("ple_table.weight", (vocab, n_layers * ple_dim), True)]
    for i in range(n_layers):
        p = f"blocks.{i}."
        plan += [(p + "attn_norm.weight", (d_model,), False),
                 (p + "attn.qkv.weight", (3 * d_model, d_model), True),
                 (p + "attn.proj.weight", (d_model, d_model), True),
                 (p + "ffn_norm.weight", (d_model,), False),
                 (p + "ffn.gate.weight", (ffn, d_model), True),
                 (p + "ffn.up.weight", (ffn, d_model), True),
                 (p + "ffn.down.weight", (d_model, ffn), True),
                 (p + "ple_gate.weight", (ple_dim, d_model), True),
                 (p + "ple_proj.weight", (d_model, ple_dim), True),
                 (p + "ple_norm.weight", (d_model,), False)]
    plan.append(("out_norm.weight", (d_model,), False))
    off = hbytes
    sd = {}
    for name, shape, quant in plan:
        rows, cols = shape[0], (shape[1] if len(shape) > 1 else 1)
        if quant:
            g = struct.unpack_from('<i', b, off)[0]; off += 4
            nb = (cols + 1) // 2
            nbytes = rows * nb
            packed = b[off:off + nbytes]; off += nbytes
            ng = (cols + g - 1) // g
            nsc = rows * ng * 2
            scales = b[off:off + nsc]; off += nsc
            arr = dequant(packed, scales, rows, cols, g)
        else:
            nbytes = rows * cols * 4
            arr = np.frombuffer(b[off:off + nbytes], dtype=np.float32).reshape(shape).copy(); off += nbytes
        sd[name] = torch.from_numpy(arr.reshape(shape))
    assert off == len(b), (off, len(b))
    return cfg, sd

if __name__ == '__main__':
    import sys
    cfg, sd = read(sys.argv[1] if len(sys.argv) > 1 else '/workspace/tiny/model.bin')
    print(cfg)
    tot = sum(v.numel() for v in sd.values())
    print('tensors', len(sd), 'params', tot)
    for k, v in list(sd.items())[:6]:
        print(k, tuple(v.shape), float(v.abs().mean()))
