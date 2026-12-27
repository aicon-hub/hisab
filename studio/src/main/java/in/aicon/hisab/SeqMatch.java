/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.*;

/** Same similarity score as Python's difflib.SequenceMatcher(None, a, b).ratio() (no junk). Used by the offline brain so its answers match the tested Python version. */
final class SeqMatch {
 private SeqMatch() { }

 static double ratio(String a, String b) {
  int total = a.length() + b.length(); if (total == 0) return 1.0;
  return 2.0 * matches(a, b) / total;
 }

 private static int matches(String a, String b) {
  Map<Character, List<Integer>> b2j = new HashMap<>();
  for (int j = 0; j < b.length(); j++) b2j.computeIfAbsent(b.charAt(j), k -> new ArrayList<>()).add(j);
  int sum = 0; Deque<int[]> queue = new ArrayDeque<>(); queue.push(new int[]{0, a.length(), 0, b.length()});
  while (!queue.isEmpty()) {
   int[] q = queue.pop(); int alo = q[0], ahi = q[1], blo = q[2], bhi = q[3];
   int[] best = longest(a, b2j, alo, ahi, blo, bhi); int i = best[0], j = best[1], k = best[2];
   if (k == 0) continue;
   sum += k;
   if (alo < i && blo < j) queue.push(new int[]{alo, i, blo, j});
   if (i + k < ahi && j + k < bhi) queue.push(new int[]{i + k, ahi, j + k, bhi});
  }
  return sum;
 }

 private static int[] longest(String a, Map<Character, List<Integer>> b2j, int alo, int ahi, int blo, int bhi) {
  int besti = alo, bestj = blo, bestsize = 0; Map<Integer, Integer> j2len = new HashMap<>();
  for (int i = alo; i < ahi; i++) {
   Map<Integer, Integer> newj2len = new HashMap<>(); List<Integer> js = b2j.get(a.charAt(i));
   if (js != null) for (int j : js) {
    if (j < blo) continue; if (j >= bhi) break;
    int k = (j2len.containsKey(j - 1) ? j2len.get(j - 1) : 0) + 1; newj2len.put(j, k);
    if (k > bestsize) { besti = i - k + 1; bestj = j - k + 1; bestsize = k; }
   }
   j2len = newj2len;
  }
  return new int[]{besti, bestj, bestsize};
 }
}
