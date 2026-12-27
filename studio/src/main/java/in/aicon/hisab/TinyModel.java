/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * The runtime for Hisab's tiny slot model: a 28.9M-parameter decoder whose parameters are mostly a per-layer
 * embedding table, stored as int4 with fp16 group scales in a 14.9 MB file that llama.cpp cannot read.
 *
 * Layout (little endian, MIT reference: slvDev/esp32-ai research/tinystories/export.py):
 *   magic "PLE\0", version, header bytes, flags, input vocab, output vocab,
 *   d_model, layers, heads, ffn, ple_dim, seq_len, group, rope theta,
 *   then tensors in a fixed order: int4 codes packed 2 per byte (group-wise along the last dim) followed by
 *   one fp16 scale per group, or raw fp32 for the norms.
 *
 * The table stays packed and only the rows a token needs are unpacked, which is the whole reason the format
 * exists. Everything else is unpacked once at load. Pure Java: no native code, no Android types.
 */
final class TinyModel {
 int vocab, outVocab, d, layers, heads, ffn, pleDim, seq, group;
 float ropeTheta;
 private float[] tokEmb;              // vocab x d, the tied input embedding and output head
 private float[] pleProj;             // (layers*pleDim) x d
 private float[] pleProjNorm;         // pleDim
 private byte[] tableQ;               // vocab x rowBytes, int4 codes
 private float[] tableScales;         // vocab x groups
 private int tableRowBytes, tableGroups, tableCols;
 private float[] outNorm;
 private Layer[] L;
 private int headDim;

 private float[] cos, sin;            // seq x (headDim/2)
 private float[][] kCache, vCache;    // layer x (seq x d)
 private int pos;
 private float[] logits;
 private final float[] pleBuf, gBuf, hBuf, qkvBuf, ffnBuf, tmpBuf;

 private static final class Layer {
  float[] attnNorm, qkv, attnProj, ffnNorm, gate, up, down, pleGate, pleProj, pleNorm;
  float[] attnBuf, xBuf;
 }

 private TinyModel(int vocab, int outVocab, int d, int layers, int heads, int ffn, int pleDim, int seq, int group, float ropeTheta) {
  this.vocab = vocab; this.outVocab = outVocab; this.d = d; this.layers = layers; this.heads = heads; this.ffn = ffn;
  this.pleDim = pleDim; this.seq = seq; this.group = group; this.ropeTheta = ropeTheta;
  this.headDim = d / heads;
  pleBuf = new float[layers * pleDim]; gBuf = new float[pleDim]; hBuf = new float[d]; qkvBuf = new float[3 * d];
  ffnBuf = new float[ffn]; tmpBuf = new float[d];
 }

 /** Opens a model file. Throws IOException with a plain message when the file is not one of these. */
 static TinyModel load(File f) throws IOException {
  try (InputStream in = new BufferedInputStream(new FileInputStream(f), 1 << 16)) { return load(in); }
 }

 static TinyModel load(InputStream in) throws IOException {
  byte[] all = readAll(in);
  ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
  if (b.getInt(0) != 0x00454C50) throw new IOException("This is not a Hisab tiny model file.");
  int version = b.getInt(4), headerBytes = b.getInt(8), flags = b.getInt(12);
  if (version != 1) throw new IOException("Unsupported model version " + version + ".");
  if ((flags & 1) == 0) throw new IOException("Unsupported model layout (the output head is not tied).");
  int vocab = b.getInt(16), outVocab = b.getInt(20);
  int d = b.getInt(24), layers = b.getInt(28), heads = b.getInt(32), ffn = b.getInt(36), pleDim = b.getInt(40), seq = b.getInt(44), group = b.getInt(48);
  float theta = b.getFloat(52);
  if (d <= 0 || d % heads != 0 || layers <= 0 || pleDim <= 0 || group <= 0) throw new IOException("Model header is damaged.");
  TinyModel m = new TinyModel(vocab, outVocab, d, layers, heads, ffn, pleDim, seq, group, theta);
  m.L = new Layer[layers];
  int p = headerBytes;
  p = m.readTokEmb(all, p);
  p = m.readPleProj(all, p);
  p = m.readFloats(all, p, m.pleProjNorm = new float[pleDim]);
  p = m.readTable(all, p);
  for (int i = 0; i < layers; i++) {
   Layer l = new Layer();
   l.attnNorm = new float[d]; l.qkv = new float[3 * d * d]; l.attnProj = new float[d * d];
   l.ffnNorm = new float[d]; l.gate = new float[ffn * d]; l.up = new float[ffn * d]; l.down = new float[d * ffn];
   l.pleGate = new float[pleDim * d]; l.pleProj = new float[d * pleDim]; l.pleNorm = new float[d];
   l.attnBuf = new float[d]; l.xBuf = new float[d];
   p = m.readFloats(all, p, l.attnNorm);
   p = m.readQuant(all, p, l.qkv, 3 * d, d);
   p = m.readQuant(all, p, l.attnProj, d, d);
   p = m.readFloats(all, p, l.ffnNorm);
   p = m.readQuant(all, p, l.gate, ffn, d);
   p = m.readQuant(all, p, l.up, ffn, d);
   p = m.readQuant(all, p, l.down, d, ffn);
   p = m.readQuant(all, p, l.pleGate, pleDim, d);
   p = m.readQuant(all, p, l.pleProj, d, pleDim);
   p = m.readFloats(all, p, l.pleNorm);
   m.L[i] = l;
  }
  p = m.readFloats(all, p, m.outNorm = new float[d]);
  if (p != all.length) throw new IOException("Model file has trailing bytes (" + p + " of " + all.length + ").");
  m.prepare();
  return m;
 }

 private void prepare() {
  cos = new float[seq * (headDim / 2)]; sin = new float[seq * (headDim / 2)];
  for (int t = 0; t < seq; t++) for (int i = 0; i < headDim / 2; i++) {
   double inv = 1.0 / Math.pow(ropeTheta, (2.0 * i) / headDim);
   double a = t * inv; cos[t * (headDim / 2) + i] = (float) Math.cos(a); sin[t * (headDim / 2) + i] = (float) Math.sin(a);
  }
  kCache = new float[layers][seq * d]; vCache = new float[layers][seq * d];
  logits = new float[outVocab];
  pos = 0;
 }

 /** Clears the context so a new question starts from an empty history. */
 void reset() { pos = 0; }

 int contextSize() { return seq; }

 private int readTokEmb(byte[] all, int p) throws IOException {
  int rows = vocab, cols = d;
  int nb = (cols + 1) / 2;
  int groups = (cols + group - 1) / group;
  int need = p + 4 + rows * nb + rows * groups * 2;
  if (need > all.length) throw new IOException("Model file is shorter than its header says.");
  int g = readInt(all, p); p += 4;
  if (g != group) throw new IOException("Unexpected group size " + g + ".");
  tokEmb = dequant(all, p, rows, cols, nb, groups, group);
  return p + rows * nb + rows * groups * 2;
 }

 private int readPleProj(byte[] all, int p) throws IOException {
  int rows = layers * pleDim, cols = d;
  int nb = (cols + 1) / 2, groups = (cols + group - 1) / group;
  int g = readInt(all, p); p += 4;
  if (g != group) throw new IOException("Unexpected group size " + g + ".");
  pleProj = dequant(all, p, rows, cols, nb, groups, group);
  return p + rows * nb + rows * groups * 2;
 }

 private int readTable(byte[] all, int p) throws IOException {
  int rows = vocab, cols = layers * pleDim;
  tableCols = cols;
  tableRowBytes = (cols + 1) / 2;
  tableGroups = (cols + group - 1) / group;
  int g = readInt(all, p); p += 4;
  if (g != group) throw new IOException("Unexpected group size " + g + ".");
  int nb = rows * tableRowBytes, ns = rows * tableGroups * 2;
  if (p + nb + ns > all.length) throw new IOException("Model file is shorter than its header says.");
  tableQ = new byte[nb]; System.arraycopy(all, p, tableQ, 0, nb); p += nb;
  tableScales = new float[rows * tableGroups];
  for (int i = 0; i < rows * tableGroups; i++) tableScales[i] = half(all, p + i * 2);
  return p + ns;
 }

 private int readFloats(byte[] all, int p, float[] out) throws IOException {
  if (p + out.length * 4 > all.length) throw new IOException("Model file is shorter than its header says.");
  for (int i = 0; i < out.length; i++) out[i] = Float.intBitsToFloat(readInt(all, p + i * 4));
  return p + out.length * 4;
 }

 private int readQuant(byte[] all, int p, float[] out, int rows, int cols) throws IOException {
  int nb = (cols + 1) / 2, groups = (cols + group - 1) / group;
  int g = readInt(all, p); p += 4;
  if (g != group) throw new IOException("Unexpected group size " + g + ".");
  float[] v = dequant(all, p, rows, cols, nb, groups, group);
  System.arraycopy(v, 0, out, 0, v.length);
  return p + rows * nb + rows * groups * 2;
 }

 /** int4 codes two per byte, offset by 8, times one fp16 scale per group of the row. */
 private static float[] dequant(byte[] all, int p, int rows, int cols, int nb, int groups, int group) throws IOException {
  if (p + rows * nb + rows * groups * 2 > all.length) throw new IOException("Model file is shorter than its header says.");
  float[] out = new float[rows * cols];
  float[] sc = new float[groups];
  for (int r = 0; r < rows; r++) {
   int base = p + r * nb, sbase = p + rows * nb + r * groups * 2;
   for (int i = 0; i < groups; i++) sc[i] = half(all, sbase + i * 2);
   int rowOff = r * cols;
   for (int c = 0; c < cols; c++) {
    int b = all[base + (c >> 1)] & 0xFF;
    int code = ((c & 1) == 0 ? (b & 0x0F) : (b >> 4)) - 8;
    out[rowOff + c] = code * sc[c / group];
   }
  }
  return out;
 }

 private static int readInt(byte[] b, int p) {
  return (b[p] & 0xFF) | ((b[p + 1] & 0xFF) << 8) | ((b[p + 2] & 0xFF) << 16) | ((b[p + 3] & 0xFF) << 24);
 }

 /** IEEE half to float, exactly the conversion the exporter used. */
 static float half(byte[] b, int p) {
  int h = (b[p] & 0xFF) | ((b[p + 1] & 0xFF) << 8);
  int sign = (h & 0x8000) << 16, exp = (h >> 10) & 0x1F, man = h & 0x3FF;
  if (exp == 0) {
   float v = man * (1f / (1 << 24));
   return sign == 0 ? v : -v;
  }
  if (exp == 31) return sign == 0 ? Float.POSITIVE_INFINITY : Float.NEGATIVE_INFINITY;
  int bits = sign | ((exp - 15 + 127) << 23) | (man << 13);
  return Float.intBitsToFloat(bits);
 }

 private static byte[] readAll(InputStream in) throws IOException {
  ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[1 << 16]; int n;
  while ((n = in.read(b)) > 0) o.write(b, 0, n);
  return o.toByteArray();
 }

 // ---------------------------------------------------------------- forward

 /** One token in, logits out. The returned array is reused, so read it before the next call. */
 float[] forward(int token) throws IOException {
  if (pos >= seq) throw new IOException("The question is too long for this model.");
  float[] x = hBuf;
  System.arraycopy(tokEmb, token * d, x, 0, d);

  /* Per-layer input: a projection of the token embedding, normed per layer, plus that token's table row. */
  for (int i = 0; i < layers * pleDim; i++) {
   float s = 0f;
   int off = i * d;
   for (int j = 0; j < d; j++) s += pleProj[off + j] * x[j];
   pleBuf[i] = s * (float) (1.0 / Math.sqrt(d));
  }
  for (int l = 0; l < layers; l++) {
   int off = l * pleDim;
   float ss = 0f;
   for (int i = 0; i < pleDim; i++) ss += pleBuf[off + i] * pleBuf[off + i];
   float rr = (float) (1.0 / Math.sqrt(ss / pleDim + 1e-6));
   for (int i = 0; i < pleDim; i++) pleBuf[off + i] = pleBuf[off + i] * rr * pleProjNorm[i];
  }
  int tb = token * tableRowBytes, ts = token * tableGroups;
  float tableScaleSqrt = (float) Math.sqrt(pleDim);
  float inv2 = (float) (1.0 / Math.sqrt(2.0));
  for (int l = 0; l < layers; l++) {
   int off = l * pleDim;
   for (int i = 0; i < pleDim; i++) {
    int c = off + i;
    int b = tableQ[tb + (c >> 1)] & 0xFF;
    int code = ((c & 1) == 0 ? (b & 0x0F) : (b >> 4)) - 8;
    float tv = code * tableScales[ts + c / group];
    pleBuf[c] = (pleBuf[c] + tv * tableScaleSqrt) * inv2;
   }
  }

  for (int l = 0; l < layers; l++) {
   Layer y = L[l];
   /* attention */
   rmsnorm(x, y.attnNorm, y.xBuf);
   for (int i = 0; i < 3 * d; i++) qkvBuf[i] = dot(y.qkv, i * d, y.xBuf, d);
   int half = headDim / 2, cs = pos * half;
   for (int h = 0; h < heads; h++) {
    int qo = h * headDim;
    for (int i = 0; i < half; i++) {
     float a = qkvBuf[qo + i], b2 = qkvBuf[qo + i + half];
     qkvBuf[qo + i] = a * cos[cs + i] - b2 * sin[cs + i];
     qkvBuf[qo + i + half] = b2 * cos[cs + i] + a * sin[cs + i];
     float ka = qkvBuf[d + qo + i], kb = qkvBuf[d + qo + i + half];
     qkvBuf[d + qo + i] = ka * cos[cs + i] - kb * sin[cs + i];
     qkvBuf[d + qo + i + half] = kb * cos[cs + i] + ka * sin[cs + i];
    }
   }
   System.arraycopy(qkvBuf, d, kCache[l], pos * d, d);
   System.arraycopy(qkvBuf, 2 * d, vCache[l], pos * d, d);
   float scale = (float) (1.0 / Math.sqrt(headDim));
   for (int h = 0; h < heads; h++) {
    int qo = h * headDim;
    float max = Float.NEGATIVE_INFINITY;
    float[] sc = new float[pos + 1];
    for (int t = 0; t <= pos; t++) {
     float s = 0f;
     int ko = t * d + qo;
     for (int i = 0; i < headDim; i++) s += qkvBuf[qo + i] * kCache[l][ko + i];
     s *= scale; sc[t] = s; if (s > max) max = s;
    }
    float sum = 0f;
    for (int t = 0; t <= pos; t++) { sc[t] = (float) Math.exp(sc[t] - max); sum += sc[t]; }
    for (int i = 0; i < headDim; i++) {
     float a = 0f;
     for (int t = 0; t <= pos; t++) a += sc[t] / sum * vCache[l][t * d + qo + i];
     y.attnBuf[qo + i] = a;
    }
   }
   for (int i = 0; i < d; i++) tmpBuf[i] = dot(y.attnProj, i * d, y.attnBuf, d);
   for (int i = 0; i < d; i++) x[i] += tmpBuf[i];
   /* feed forward */
   rmsnorm(x, y.ffnNorm, y.xBuf);
   for (int i = 0; i < ffn; i++) {
    float g = dot(y.gate, i * d, y.xBuf, d), u = dot(y.up, i * d, y.xBuf, d);
    ffnBuf[i] = (g / (1f + (float) Math.exp(-g))) * u;
   }
   for (int i = 0; i < d; i++) tmpBuf[i] = dot(y.down, i * ffn, ffnBuf, ffn);
   for (int i = 0; i < d; i++) x[i] += tmpBuf[i];
   /* per-layer embedding, gated into the residual */
   for (int i = 0; i < pleDim; i++) {
    float v = dot(y.pleGate, i * d, x, d);
    gBuf[i] = gelu(v) * pleBuf[l * pleDim + i];
   }
   for (int i = 0; i < d; i++) tmpBuf[i] = dot(y.pleProj, i * pleDim, gBuf, pleDim);
   rmsnorm(tmpBuf, y.pleNorm, y.attnBuf);
   for (int i = 0; i < d; i++) x[i] += y.attnBuf[i];
  }

  rmsnorm(x, outNorm, tmpBuf);
  for (int j = 0; j < outVocab; j++) logits[j] = dot(tokEmb, j * d, tmpBuf, d);
  pos++;
  return logits;
 }

 /** Greedy decode; stops at the end-of-text token or when maxNew tokens are written. */
 int[] generate(int[] prompt, int maxNew) throws IOException {
  reset();
  float[] lg = null;
  for (int id : prompt) lg = forward(id);
  int[] out = new int[Math.max(0, maxNew)];
  int n = 0;
  while (n < maxNew) {
   int best = 0; float bv = Float.NEGATIVE_INFINITY;
   for (int j = 0; j < outVocab; j++) if (lg[j] > bv) { bv = lg[j]; best = j; }
   if (best == TinyBpe.EOT) break;
   out[n++] = best;
   lg = forward(best);
  }
  int[] cut = new int[n]; System.arraycopy(out, 0, cut, 0, n); return cut;
 }

 private static void rmsnorm(float[] x, float[] w, float[] out) {
  float ss = 0f;
  for (float v : x) ss += v * v;
  float r = (float) (1.0 / Math.sqrt(ss / x.length + 1e-6));
  for (int i = 0; i < x.length; i++) out[i] = x[i] * r * w[i];
 }

 private static float dot(float[] w, int off, float[] x, int n) {
  float s = 0f;
  for (int i = 0; i < n; i++) s += w[off + i] * x[i];
  return s;
 }

 /** Exact GELU (erf form), the activation the trained weights expect. */
 static float gelu(float v) { return 0.5f * v * (1f + erf(v * 0.70710678f)); }

 /** Abramowitz and Stegun 7.1.26 erfc, |error| below 1.5e-7, plenty for fp32 weights. */
 static float erf(float z) {
  float x = Math.abs(z);
  float t = 1f / (1f + 0.3275911f * x);
  float y = 1f - (((((1.061405429f * t - 1.453152027f) * t) + 1.421413741f) * t - 0.284496736f) * t + 0.254829592f) * t * (float) Math.exp(-x * x);
  return z < 0 ? -y : y;
 }
}
