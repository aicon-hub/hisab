/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.ArrayList;
import java.util.List;

/** Moves expense entries filed under Others to the category their words point to. Runs off the main thread with the 24 hour safety copy. */
final class Recheck {
 private Recheck() { }

 /** Entry id to new category id, for each Others entry that has a clear better match. */
 static List<long[]> plan(Store db) {
  List<long[]> out = new ArrayList<>(); java.util.Set<Long> others = new java.util.HashSet<>(); java.util.Map<String, Long> byName = new java.util.HashMap<>();
  for (Store.Cat c : db.categories("expense")) { String n = c.name.toLowerCase(java.util.Locale.ROOT).trim(); byName.put(n, c.id); if (isOther(n)) others.add(c.id); }
  for (Store.Tx t : db.recent(1000000)) {
   if (!"expense".equals(t.kind) || (t.cat != 0 && !others.contains(t.cat)) || t.note == null) continue;
   String name = CategoryIcons.existingCategory(CategoryIcons.suggest(t.note));
   Long id = name == null ? null : find(byName, name.toLowerCase(java.util.Locale.ROOT));
   if (id != null && id != 0 && !others.contains(id)) out.add(new long[]{t.id, id});
  }
  return out;
 }

 /** Other, Others, Misc, or the Malayalam word for other. */
 private static boolean isOther(String n) { return n.startsWith("other") || n.startsWith("misc") || n.startsWith("\u0d2e\u0d31\u0d4d\u0d31"); }

 /** A category by exact name, or the one whose name starts with the wanted word or has it as a whole word ("Food & drinks" for Food). */
 private static Long find(java.util.Map<String, Long> byName, String want) {
  Long id = byName.get(want); if (id != null) return id;
  for (java.util.Map.Entry<String, Long> e : byName.entrySet()) for (String w : e.getKey().split("[^\\p{L}\\p{M}0-9]+")) if (w.equals(want)) return e.getValue();
  for (java.util.Map.Entry<String, Long> e : byName.entrySet()) if (e.getKey().startsWith(want)) return e.getValue();
  return null;
 }

 static void ask(MainActivity a) {
  Sheets.confirm(a, "Re-check Others?", "Entries filed under Others whose words clearly mean Food or another category are moved there. Nothing is deleted. You can Undo for 24 hours.", "Re-check", () -> Undo.runOff(a, "recheck", "Re-checking Others", h -> {
   List<long[]> p = plan(a.db); if (p.isEmpty()) return "Nothing to move. No Others entry matched a category.";
   a.db.applyCategories(p); return "Moved " + p.size() + " entries out of Others";
  }));
 }
}
