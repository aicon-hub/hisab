"""The Hisab answer model: a decoder-only transformer, about 30 million dense parameters.

Every parameter here is a weight the model multiplies with on the way to a token - there are no lookup tables
counted in to inflate the number. The figures in the answer are not the model's: it writes [AMT] where Hisab
inserts the number it computed itself.
"""
import math
from dataclasses import dataclass
import torch, torch.nn as nn, torch.nn.functional as F


@dataclass
class Cfg:
    vocab: int = 4096
    d: int = 576
    layers: int = 8
    heads: int = 8
    ffn: int = 1280
    seq: int = 160
    theta: float = 10000.0


class RMS(nn.Module):
    def __init__(self, d, eps=1e-6):
        super().__init__(); self.w = nn.Parameter(torch.ones(d)); self.eps = eps
    def forward(self, x):
        return self.w * x * torch.rsqrt(x.pow(2).mean(-1, keepdim=True) + self.eps)


def rope_cache(seq, dim, theta, device):
    inv = 1.0 / (theta ** (torch.arange(0, dim, 2, device=device).float() / dim))
    t = torch.arange(seq, device=device).float()
    f = torch.outer(t, inv)
    return f.cos(), f.sin()


def apply_rope(x, cos, sin):
    x1, x2 = x[..., 0::2], x[..., 1::2]
    c = cos[None, None, :x.shape[2], :]; s = sin[None, None, :x.shape[2], :]
    o1 = x1 * c - x2 * s
    o2 = x1 * s + x2 * c
    return torch.stack((o1, o2), dim=-1).flatten(-2)


class Attn(nn.Module):
    def __init__(self, c):
        super().__init__()
        self.h = c.heads; self.dk = c.d // c.heads
        self.qkv = nn.Linear(c.d, 3 * c.d, bias=False)
        self.o = nn.Linear(c.d, c.d, bias=False)
    def forward(self, x, cos, sin):
        B, T, D = x.shape
        q, k, v = self.qkv(x).split(D, dim=2)
        q = q.view(B, T, self.h, self.dk).transpose(1, 2)
        k = k.view(B, T, self.h, self.dk).transpose(1, 2)
        v = v.view(B, T, self.h, self.dk).transpose(1, 2)
        q, k = apply_rope(q, cos, sin), apply_rope(k, cos, sin)
        y = F.scaled_dot_product_attention(q, k, v, is_causal=True)
        return self.o(y.transpose(1, 2).reshape(B, T, D))


class FFN(nn.Module):
    def __init__(self, c):
        super().__init__()
        self.w1 = nn.Linear(c.d, c.ffn, bias=False)
        self.w3 = nn.Linear(c.d, c.ffn, bias=False)
        self.w2 = nn.Linear(c.ffn, c.d, bias=False)
    def forward(self, x):
        return self.w2(F.silu(self.w1(x)) * self.w3(x))


class Block(nn.Module):
    def __init__(self, c):
        super().__init__(); self.n1 = RMS(c.d); self.a = Attn(c); self.n2 = RMS(c.d); self.f = FFN(c)
    def forward(self, x, cos, sin):
        x = x + self.a(self.n1(x), cos, sin)
        return x + self.f(self.n2(x))


class LM(nn.Module):
    def __init__(self, c: Cfg):
        super().__init__(); self.c = c
        self.emb = nn.Embedding(c.vocab, c.d)
        self.blocks = nn.ModuleList([Block(c) for _ in range(c.layers)])
        self.nf = RMS(c.d)
        self.head = nn.Linear(c.d, c.vocab, bias=False)
        self.head.weight = self.emb.weight
        nn.init.normal_(self.emb.weight, 0, 0.02)
        for m in self.modules():
            if isinstance(m, nn.Linear):
                nn.init.normal_(m.weight, 0, 0.02)
        cos, sin = rope_cache(c.seq, c.d // c.heads, c.theta, torch.device("cpu"))
        self.register_buffer("cos", cos, persistent=False); self.register_buffer("sin", sin, persistent=False)
    def forward(self, idx):
        x = self.emb(idx)
        for b in self.blocks:
            x = b(x, self.cos, self.sin)
        return self.head(self.nf(x))


def count(c: Cfg):
    return sum(p.numel() for p in LM(c).parameters())


if __name__ == "__main__":
    print("params", count(Cfg()))
