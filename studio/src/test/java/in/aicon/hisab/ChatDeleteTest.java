/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A spoken delete or change lands on the entry he meant, asks before it touches anything, and puts a delete in the
 * Trash. When two entries could be it, both are offered and nothing is chosen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ChatDeleteTest {
 MainActivity a;

 @Before public void start() throws Exception {
  a = ShotTest.start(false);
  ChatPage.LOG.clear(); ChatPage.choices = null; ChatPage.choiceAct = ""; ChatPage.pending = null;
 }

 /** A fixture entry with a note no sample data shares, so the match can only come from this test. */
 static long add(MainActivity a, String note, long amount) {
  Store.Tx t = new Store.Tx();
  t.kind = "expense"; t.day = LocalDate.now().toString(); t.note = note; t.amount = amount;
  return a.db.save(t);
 }

 static long idOf(MainActivity a, String note) {
  for (Store.Tx t : a.db.recent(200)) if (note.equals(t.note)) return t.id;
  return -1;
 }

 static int count(MainActivity a, String note) {
  int n = 0;
  for (Store.Tx t : a.db.recent(200)) if (note.equals(t.note)) n++;
  return n;
 }

 @Test public void aNamedEntryGetsAConfirmCardAndADeleteGoesToTheTrash() throws Exception {
  long petrol = add(a, "zzpetrol", 50000);
  long other = add(a, "zzgroceries", 120000);
  ChatPage.open(a);
  assertTrue(ChatPage.resolveCommand(a, "delete the zzpetrol entry", false));
  assertNotNull("the confirm card is up", ChatPage.pending);
  assertEquals("delete", ChatPage.pending.act);
  assertEquals(petrol, ChatPage.pending.tx.id);
  assertTrue("the card says which entry: " + ChatPage.pending.text, ChatPage.pending.text.contains("zzpetrol"));

  ChatPage.confirm(a);
  assertEquals("the row is out of the ledger", -1, idOf(a, "zzpetrol"));
  assertTrue("it is in the trash, not gone", a.db.trashCount() >= 1);
  assertEquals("the other entry is untouched", other, idOf(a, "zzgroceries"));
 }

 @Test public void twoEntriesThatCouldBothBeItAreOfferedAndNothingIsChosen() throws Exception {
  add(a, "zztea", 4000);
  add(a, "zztea", 4000);
  ChatPage.open(a);
  ChatPage.resolveCommand(a, "delete the zztea entry", false);
  assertNull("no card is raised on a guess", ChatPage.pending);
  assertNotNull(ChatPage.choices);
  assertEquals(2, ChatPage.choices.size());
 }

 @Test public void aChangeWithoutAnAmountAsksForOne() throws Exception {
  add(a, "zzpetrol", 50000);
  ChatPage.open(a);
  ChatPage.resolveCommand(a, "change the zzpetrol entry", true);
  assertNull(ChatPage.pending);
  assertTrue("something was said back", !ChatPage.LOG.isEmpty());
  String last = ChatPage.LOG.get(ChatPage.LOG.size() - 1)[1];
  assertTrue("it asks for the amount: " + last, last.equals(L.t("Change it to what amount?")));
 }

 @Test public void aChangeWithAnAmountEditsTheSameRow() throws Exception {
  long id = add(a, "zzpetrol", 50000);
  ChatPage.open(a);
  ChatPage.resolveCommand(a, "change the zzpetrol 500 to 550", true);
  assertNotNull(ChatPage.pending);
  assertEquals("edit", ChatPage.pending.act);
  assertEquals("the row is the same row", id, ChatPage.pending.tx.id);
  assertEquals(55000, ChatPage.pending.tx.amount);

  ChatPage.confirm(a);
  Store.Tx after = a.db.txById(id);
  assertNotNull(after);
  assertEquals(55000, after.amount);
  assertEquals("no second entry was made", 1, count(a, "zzpetrol"));
 }

 @Test public void nothingToNameOffersTheNewestFew() throws Exception {
  add(a, "zzpetrol", 50000);
  add(a, "zztea", 4000);
  ChatPage.open(a);
  ChatPage.resolveCommand(a, "delete something", false);
  assertNull(ChatPage.pending);
  assertNotNull(ChatPage.choices);
  assertTrue(ChatPage.choices.size() >= 1);
 }
}
