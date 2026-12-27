/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** hisab-brain intent model: a character n-gram and word naive Bayes, loaded from assets/brain/intent.txt. A port of train_intent.py. Offline, no network. */
final class BrainModel {
 final String[] labels; private final double[] prior; private final double[] total; private final int vocab; private final double rows; private final Map<String, int[]> counts;

 static final class Result { final String label; final double confidence; Result(String l, double c) { label = l; confidence = c; } }

 private BrainModel(String[] labels, double[] prior, double[] total, int vocab, Map<String, int[]> counts) {
  this.labels = labels; this.prior = prior; this.total = total; this.vocab = vocab; this.counts = counts; double r = 0; for (double p : prior) r += p; rows = r;
 }

 static BrainModel load(InputStream in) throws IOException {
  BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 1 << 16);
  String[] labels = br.readLine().split("\t"); String[] pr = br.readLine().trim().split(" "); int vocab = Integer.parseInt(br.readLine().trim());
  int n = labels.length; double[] prior = new double[n], total = new double[n]; for (int i = 0; i < n; i++) prior[i] = Double.parseDouble(pr[i]);
  Map<String, int[]> counts = new HashMap<>(vocab * 2); String line;
  while ((line = br.readLine()) != null) {
   int tab = line.lastIndexOf('\t'); if (tab < 0) continue;
   String[] p = line.substring(tab + 1).split(" "); int[] c = new int[n]; for (int i = 0; i < n; i++) { c[i] = Integer.parseInt(p[i]); total[i] += c[i]; }
   counts.put(line.substring(0, tab), c);
  }
  return new BrainModel(labels, prior, total, vocab, counts);
 }

 /** Same grams as the Python trainer: 2, 3 and 4 character pieces of the padded lower-case text, plus whole words longer than one character. */
 static List<String> grams(String text) {
  int[] cp = (" " + text.toLowerCase(Locale.ROOT) + " ").codePoints().toArray(); List<String> out = new ArrayList<>();
  for (int n = 2; n <= 4; n++) for (int i = 0; i + n <= cp.length; i++) out.add(new String(cp, i, n));
  for (String w : new String(cp, 0, cp.length).trim().split("\\s+")) if (w.codePointCount(0, w.length()) > 1) out.add("w:" + w);
  return out;
 }

 Result predict(String text) {
  List<String> gs = grams(text); double[] score = new double[labels.length]; int[][] hit = new int[gs.size()][];
  for (int g = 0; g < hit.length; g++) hit[g] = counts.get(gs.get(g));
  for (int l = 0; l < labels.length; l++) {
   double s = Math.log(prior[l] / rows), denom = total[l] + vocab;
   for (int[] h : hit) s += Math.log(((h == null ? 0 : h[l]) + 1) / denom);
   score[l] = s;
  }
  int best = 0; for (int l = 1; l < score.length; l++) if (score[l] > score[best]) best = l;
  double z = 0; for (double v : score) z += Math.exp(v - score[best]);
  return new Result(labels[best], 1 / z);
 }
}
