package in.aicon.hisab;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Headless check of the ported runtime: golden logits, tokenizer parity, and the gate on a question set. */
public final class Eval {
 public static void main(String[] a) throws Exception {
  if (a[0].equals("golden")) golden(a[1], a[2]);
  else if (a[0].equals("tok")) tok(a[1], a[2]);
  else if (a[0].equals("ask")) ask(a[1], a[2], a[3]);
  else throw new IllegalArgumentException(a[0]);
 }

 static void golden(String modelPath, String goldPath) throws Exception {
  TinyModel m = TinyModel.load(new File(modelPath));
  List<String> lines = Files.readAllLines(new File(goldPath).toPath(), StandardCharsets.UTF_8);
  String[] ids = lines.get(0).trim().split(" ");
  float[] last = null;
  for (String s : ids) last = m.forward(Integer.parseInt(s));
  final float[] lg = last;
  double max = 0; int worst = -1;
  for (int i = 0; i < lg.length; i++) {
   double want = Double.parseDouble(lines.get(i + 1));
   double d = Math.abs(lg[i] - want);
   if (d > max) { max = d; worst = i; }
  }
  Integer[] order = new Integer[lg.length];
  for (int i = 0; i < order.length; i++) order[i] = i;
  Arrays.sort(order, (x, y) -> Float.compare(lg[y], lg[x]));
  System.out.printf(Locale.US, "golden: %d logits, max abs diff %.6f (at %d), java top5 %s%n",
   lg.length, max, worst, Arrays.toString(Arrays.copyOf(order, 5)));
  System.out.printf(Locale.US, "golden: java range [%.3f, %.3f]%n", min(lg), max(lg));
 }

 static float min(float[] v) { float m = Float.POSITIVE_INFINITY; for (float x : v) m = Math.min(m, x); return m; }
 static float max(float[] v) { float m = Float.NEGATIVE_INFINITY; for (float x : v) m = Math.max(m, x); return m; }

 static void tok(String tokPath, String pairsPath) throws Exception {
  TinyBpe bpe = TinyBpe.load(new FileInputStream(tokPath));
  List<String> lines = Files.readAllLines(new File(pairsPath).toPath(), StandardCharsets.UTF_8);
  int bad = 0, n = 0;
  for (String line : lines) {
   if (line.isEmpty()) continue;
   int tab = line.indexOf('\t');
   String text = unescape(line.substring(0, tab));
   String want = line.substring(tab + 1).trim();
   int[] ids = bpe.encode(text);
   StringBuilder b = new StringBuilder();
   for (int i = 0; i < ids.length; i++) { if (i > 0) b.append(' '); b.append(ids[i]); }
   n++;
   if (!b.toString().equals(want)) {
    bad++;
    if (bad <= 5) System.out.println("MISMATCH " + text + "\n  java " + b + "\n  py   " + want);
   }
   String back = bpe.decode(ids);
   if (!back.equals(text)) { System.out.println("ROUNDTRIP " + text + " -> " + back); }
  }
  System.out.println("tokenizer: " + n + " strings, " + bad + " mismatches, vocab " + bpe.size());
 }

 static boolean ml(String s) {
  for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c >= 0x0D00 && c <= 0x0D7F) return true; }
  return false;
 }

 static String unescape(String s) {
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < s.length(); i++) {
   char c = s.charAt(i);
   if (c == '\\' && i + 1 < s.length()) {
    char d = s.charAt(++i);
    if (d == 'n') b.append('\n'); else if (d == 't') b.append('\t'); else if (d == 'r') b.append('\r'); else b.append(d);
   } else b.append(c);
  }
  return b.toString();
 }

 static void ask(String modelPath, String tokPath, String itemsPath) throws Exception {
  TinyModel m = TinyModel.load(new File(modelPath));
  TinyBpe bpe = TinyBpe.load(new FileInputStream(tokPath));
  String[] cats = {"Food", "Travel", "Transport", "Groceries", "Shopping", "Bills", "Rent", "Health",
   "Entertainment", "Education", "Fuel", "Other"};
  List<String> lines = Files.readAllLines(new File(itemsPath).toPath(), StandardCharsets.UTF_8);
  int n = 0, digits = 0, slotOk = 0, gateOk = 0, empty = 0, blocked = 0;
  long t0 = System.currentTimeMillis(); int tokens = 0;
  Map<Integer, int[]> per = new TreeMap<>();
  List<String> samples = new ArrayList<>();
  for (String line : lines) {
   if (line.isEmpty()) continue;
   String[] f = line.split("\t", -1);
   int type = Integer.parseInt(f[0]);
   String cat = f[1].isEmpty() ? null : f[1];
   String q = unescape(f[2]);
   String[] figs = {f[3], f[4]};
   if (ml(q)) { blocked++; n++; continue; }   // the app never asks this model a Malayalam question
   String fact = TinySlots.fact(type, cat);
   String prompt = "Q: " + q + "\nF: " + fact + "\nA: ";
   int[] ids = bpe.encode(prompt);
   int[] gen = m.generate(ids, 40);
   tokens += gen.length;
   String text = bpe.decode(gen).trim();
   n++;
   boolean dig = false;
   for (int i = 0; i < text.length(); i++) if (Character.isDigit(text.charAt(i))) dig = true;
   if (dig) digits++;
   if (text.isEmpty()) empty++;
   int want = TinySlots.slots(type);
   boolean sc = (want == 1 && text.contains("[AMT]") && !text.contains("[AMT2]")) || (want == 2 && text.contains("[AMT]") && text.contains("[AMT2]"));
   if (sc) slotOk++;
   String filled = TinySlots.fill(type, text, figs, cat, cats);
   if (filled != null) gateOk++;
   int[] p = per.computeIfAbsent(type, k -> new int[3]);
   p[0]++; if (sc) p[1]++; if (filled != null) p[2]++;
   if (samples.size() < 200) samples.add(type + "\t" + (cat == null ? "" : cat) + "\t" + q + "\t" + text + "\t" + (filled == null ? "REFUSED" : filled));
  }
  long ms = System.currentTimeMillis() - t0;
  System.out.printf(Locale.US, "items %d | blocked before the model %d | any digit %d | slot count right %d | gate passed %d | empty %d%n", n, blocked, digits, slotOk, gateOk, empty);
  System.out.printf(Locale.US, "speed: %d tokens in %d ms (%.1f ms/token, load excluded)%n", tokens, ms, tokens == 0 ? 0 : (double) ms / tokens);
  for (Map.Entry<Integer, int[]> e : per.entrySet()) System.out.printf("  type %d: %d items, slot %d, gate %d%n", e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]);
  for (String s : samples) System.out.println("S " + s);
 }
}
