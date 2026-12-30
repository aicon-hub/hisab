/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** Which entry a delete or a change means: one name, or a list to pick from, or nothing at all. */
public class EntryFinderTest {
 static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

 static Store.Tx tx(long id, String day, String note, long amount) {
  Store.Tx t = new Store.Tx(); t.id = id; t.day = day; t.note = note; t.amount = amount; t.kind = "expense"; return t;
 }

 static List<Store.Tx> pool() {
  List<Store.Tx> l = new ArrayList<>();
  l.add(tx(1, "2026-12-30", "petrol", 50000));
  l.add(tx(2, "2026-12-29", "tea", 4000));
  l.add(tx(3, "2026-12-29", "tea", 4000));
  l.add(tx(4, "2026-12-28", "groceries", 120000));
  l.add(tx(5, "2026-12-27", "auto fare", 8800));
  return l;
 }

 @Test public void aNoteWordOnlyOneEntryCarriesNamesIt() {
  List<Store.Tx> hits = EntryFinder.find(pool(), "delete the petrol entry", TODAY);
  assertEquals(1, hits.size());
  assertEquals(1, hits.get(0).id);
 }

 @Test public void anAmountOnlyOneEntryHasNamesIt() {
  List<Store.Tx> hits = EntryFinder.find(pool(), "delete the 1200 one", TODAY);
  assertEquals(1, hits.size());
  assertEquals(4, hits.get(0).id);
 }

 @Test public void twoEntriesThatCouldBothBeItAreBothReturned() {
  List<Store.Tx> hits = EntryFinder.find(pool(), "delete the tea entry", TODAY);
  assertEquals("a shared word is not an identification", 2, hits.size());
  assertEquals(2, hits.get(0).id);
  assertEquals(3, hits.get(1).id);
 }

 @Test public void nothingThatClearsTheBarMeansAskRatherThanGuess() {
  assertTrue(EntryFinder.find(pool(), "delete something from last week", TODAY).isEmpty());
  assertTrue(EntryFinder.find(pool(), "remove it", TODAY).isEmpty());
  assertTrue(EntryFinder.find(pool(), "", TODAY).isEmpty());
 }

 @Test public void theLastOneIsAnInstructionNotAGuess() {
  List<Store.Tx> hits = EntryFinder.find(pool(), "delete the last entry", TODAY);
  assertEquals(1, hits.size());
  assertEquals("the newest row", 1, hits.get(0).id);
 }

 @Test public void aDayTheMessageNamesCounts() {
  List<Store.Tx> hits = EntryFinder.find(pool(), "the groceries one from 28 Dec", TODAY);
  assertEquals(1, hits.size());
  assertEquals(4, hits.get(0).id);
  List<Store.Tx> y = EntryFinder.find(pool(), "delete the petrol from yesterday", TODAY);
  assertTrue("petrol was today, not yesterday, so this is not it", y.isEmpty() || y.get(0).id != 1);
 }

 @Test public void theChangeAmountIsTheOneThatIsNotTheEntry() {
  Store.Tx target = pool().get(1);
  assertEquals(6000, EntryFinder.newAmount("change the tea 40 to 60", target));
  assertEquals("one amount and it is the entry's own: no new amount", 0, EntryFinder.newAmount("change the tea 40", target));
 }

 @Test public void theNoiseWordsNeverMatchANote() {
  Store.Tx t = tx(9, "2026-12-30", "entry", 1000);
  List<Store.Tx> l = new ArrayList<>(); l.add(t);
  assertTrue("a note that is only a command word is not a match", EntryFinder.find(l, "delete the entry", TODAY).isEmpty());
 }
}
