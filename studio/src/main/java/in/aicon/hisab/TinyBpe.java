/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Byte-level BPE for the tiny slot model: the same tokenizer its weights were trained with, compiled from
 * tokenizer.json into assets/tiny/tok.bin. Pure Java with no Android types, so the port can be checked on a
 * plain JVM against the Python tokenizer token for token.
 */
final class TinyBpe {
 private final byte[][] bytes;          // token id -> raw bytes
 private final Map<Long, Integer> rank; // (left,right) -> merge rank
 private final Map<Long, Integer> merged; // (left,right) -> result id
 private final Map<Integer, Integer> single = new HashMap<>(); // one byte -> token id
 /** The model's own special token; the tokenizer never produces it from text, and generation stops on it. */
 static final int EOT = 0;

 private TinyBpe(byte[][] bytes, Map<Long, Integer> rank, Map<Long, Integer> merged) {
  this.bytes = bytes; this.rank = rank; this.merged = merged;
  for (int i = 0; i < bytes.length; i++) if (bytes[i].length == 1) single.put((int) bytes[i][0] & 0xFF, i);
 }

 /** The pre-tokenizer the tokenizer.json names: ByteLevel with use_regex, which is the GPT-2 split. */
 private static final Pattern SPLIT = Pattern.compile("'s|'t|'re|'ve|'m|'ll|'d| ?\\p{L}+| ?\\p{N}+| ?[^\\s\\p{L}\\p{N}]+|\\s+(?!\\S)|\\s+");

 static TinyBpe load(InputStream in) throws IOException {
  byte[] all = readAll(in);
  if (all.length < 16 || all[0] != 'T' || all[1] != 'B' || all[2] != 'P' || all[3] != 'E') throw new IOException("not a tokenizer file");
  int p = 4;
  int version = (int) u32(all, p); p += 4;
  if (version != 1) throw new IOException("tokenizer version " + version);
  int vocab = (int) u32(all, p); p += 4;
  int merges = (int) u32(all, p); p += 4;
  byte[][] bytes = new byte[vocab][];
  for (int i = 0; i < vocab; i++) {
   int n = ((all[p] & 0xFF) | ((all[p + 1] & 0xFF) << 8)); p += 2;
   bytes[i] = new byte[n]; System.arraycopy(all, p, bytes[i], 0, n); p += n;
  }
  Map<Long, Integer> rank = new HashMap<>(merges * 2), out = new HashMap<>(merges * 2);
  for (int i = 0; i < merges; i++) {
   int a = (int) u32(all, p), b = (int) u32(all, p + 4), o = (int) u32(all, p + 8); p += 12;
   long k = key(a, b);
   rank.put(k, i); out.put(k, o);
  }
  return new TinyBpe(bytes, rank, out);
 }

 private static long key(int a, int b) { return ((long) a << 32) | (b & 0xFFFFFFFFL); }

 private static long u32(byte[] b, int p) {
  return (b[p] & 0xFFL) | ((b[p + 1] & 0xFFL) << 8) | ((b[p + 2] & 0xFFL) << 16) | ((b[p + 3] & 0xFFL) << 24);
 }

 private static byte[] readAll(InputStream in) throws IOException {
  ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[1 << 16]; int n;
  while ((n = in.read(b)) > 0) o.write(b, 0, n);
  return o.toByteArray();
 }

 /** Text to token ids, exactly as the Python tokenizer does it. */
 int[] encode(String text) {
  List<Integer> ids = new ArrayList<>();
  Matcher m = SPLIT.matcher(text);
  while (m.find()) {
   byte[] chunk = m.group().getBytes(StandardCharsets.UTF_8);
   int[] sym = new int[chunk.length];
   for (int i = 0; i < chunk.length; i++) {
    Integer id = single.get((int) chunk[i] & 0xFF);
    if (id == null) throw new IllegalStateException("byte " + (chunk[i] & 0xFF) + " is not in the vocabulary");
    sym[i] = id;
   }
   int n = merge(sym);
   for (int i = 0; i < n; i++) ids.add(sym[i]);
  }
  int[] out = new int[ids.size()];
  for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
  return out;
 }

 /** Repeatedly applies the lowest-ranked merge, the same order the reference implementation uses. */
 private int merge(int[] sym) {
  int n = sym.length;
  while (n > 1) {
   int best = Integer.MAX_VALUE, at = -1, res = -1;
   for (int i = 0; i < n - 1; i++) {
    long k = key(sym[i], sym[i + 1]);
    Integer r = rank.get(k);
    if (r != null && r < best) { best = r; at = i; res = merged.get(k); }
   }
   if (at < 0) return n;
   sym[at] = res;
   System.arraycopy(sym, at + 2, sym, at + 1, n - at - 2);
   n--;
  }
  return n;
 }

 /** Token ids back to text. */
 String decode(int[] ids) {
  ByteArrayOutputStream o = new ByteArrayOutputStream();
  for (int id : ids) {
   if (id == EOT) break;
   byte[] b = bytes[id];
   o.write(b, 0, b.length);
  }
  return new String(o.toByteArray(), StandardCharsets.UTF_8);
 }

 String tokenText(int id) { return new String(bytes[id], StandardCharsets.UTF_8); }
 int size() { return bytes.length; }
}
