package in.aicon.hisab;

import java.util.ArrayList;
import java.util.List;

/** Moves expense entries filed under Others to the category their words point to. Runs off the main thread with the 24 hour safety copy. */
final class Recheck {
 private Recheck() { }

 /** Entry id to new category id, for each Others entry that has a clear better match. */
 static List<long[]> plan(Store db) {
  List<long[]> out = new ArrayList<>(); long other = 0; java.util.Map<String, Long> byName = new java.util.HashMap<>();
  for (Store.Cat c : db.categories("expense")) { String n = c.name.toLowerCase(java.util.Locale.ROOT); byName.put(n, c.id); if (n.equals("other") || n.equals("others")) other = c.id; }
  for (Store.Tx t : db.recent(1000000)) {
   if (!"expense".equals(t.kind) || (t.cat != other && t.cat != 0) || t.note == null) continue;
   String name = CategoryIcons.existingCategory(CategoryIcons.suggest(t.note));
   Long id = name == null ? null : byName.get(name.toLowerCase(java.util.Locale.ROOT));
   if (id != null && id != other && id != 0) out.add(new long[]{t.id, id});
  }
  return out;
 }

 static void ask(MainActivity a) {
  Sheets.confirm(a, "Re-check Others?", "Entries filed under Others whose words clearly mean Food or another category are moved there. Nothing is deleted. You can Undo for 24 hours.", "Re-check", () -> Undo.runOff(a, "recheck", "Re-checking Others", h -> {
   List<long[]> p = plan(a.db); if (p.isEmpty()) return "Nothing to move. No Others entry matched a category.";
   a.db.applyCategories(p); return "Moved " + p.size() + " entries out of Others";
  }));
 }
}
