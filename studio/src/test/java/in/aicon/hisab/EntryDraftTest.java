/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.os.Bundle;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLooper;
import static org.junit.Assert.*;

/** H-20: an entry sheet he had half typed comes back after the PIN, and it is never saved on its own. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class EntryDraftTest {
 MainActivity a;

 @Before public void start() {
  a = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics(); a.db.setPref("sample", "0");
  Lock.clear(a.db); Lock.unlocked = true;
 }

 private static MainActivity again(Bundle b) {
  MainActivity r = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("noLaunch", true)).setup(b).get();
  ShadowLooper.idleMainLooper();
  return r;
 }

 private static MainActivity.Layer draftSheet(MainActivity x) {
  for (int i = x.layers.size() - 1; i >= 0; i--) if (x.layers.get(i).draft != null) return x.layers.get(i);
  return null;
 }

 private static int entries(MainActivity x) { return x.db.txs("0000-01-01", "9999-12-31").size(); }

 /** What the keypad writes into the sheet's state, plus a note, with nothing saved. */
 private void typeHalfAnEntry() {
  EntrySheet.open(a, "expense", null);
  MainActivity.Layer l = draftSheet(a);
  assertNotNull("the sheet is open", l);
  l.draft.expr.append("250");
  l.draft.note = "tea";
 }

 @Test public void halfTypedEntryComesBackAfterThePinAndIsNotSaved() {
  typeHalfAnEntry();
  assertEquals("nothing is saved while he types", 0, entries(a));

  Lock.set(a.db, "4712"); Lock.unlocked = false;
  Bundle b = new Bundle(); a.onSaveInstanceState(b);
  assertNotNull("the half-typed entry is kept in the saved state", b.getString("uiEntryDraft"));

  MainActivity r = again(b);
  assertEquals("the system taking the activity away must not save anything", 0, entries(r));
  assertNotNull("the PIN gate comes first", r.lockLayer);
  assertNull("the sheet does not open over the gate", draftSheet(r));

  /* The pad tries the PIN itself once it has the whole length, so the gate can be gone before the last tap lands. */
  for (String k : new String[]{"4", "7", "1", "2"}) { if (r.lockLayer == null) break; r.lockLayer.findViewWithTag("pinKey" + k).performClick(); }
  if (r.lockLayer != null) r.lockLayer.findViewWithTag("pinKeyOk").performClick();
  ShotTest.settleUntil(() -> r.lockLayer == null);
  assertNull("the PIN is accepted", r.lockLayer);

  MainActivity.Layer back = draftSheet(r);
  assertNotNull("his half-typed entry is back on the sheet", back);
  assertEquals("with the amount he had typed", "250", back.draft.expr.toString());
  assertEquals("and the note", "tea", back.draft.note);
  assertEquals("and still nothing is saved", 0, entries(r));
  Lock.clear(r.db); Lock.unlocked = true;
 }

 @Test public void withoutAPinTheSheetComesBackStraightAway() {
  typeHalfAnEntry();
  Bundle b = new Bundle(); a.onSaveInstanceState(b);

  MainActivity r = again(b);
  assertNull("there is no gate to wait for", r.lockLayer);
  MainActivity.Layer back = draftSheet(r);
  assertNotNull("the sheet is back", back);
  assertEquals("250", back.draft.expr.toString());
  assertEquals("and nothing is saved", 0, entries(r));
 }

 @Test public void aSheetHeClosedDoesNotComeBack() {
  typeHalfAnEntry();
  a.close(draftSheet(a));
  Bundle b = new Bundle(); a.onSaveInstanceState(b);
  assertNull("a closed sheet leaves nothing to restore", b.getString("uiEntryDraft"));

  MainActivity r = again(b);
  assertNull("and nothing opens", draftSheet(r));
  assertEquals(0, entries(r));
 }

 @Test public void anEmptySheetLeavesNothingToRestore() {
  EntrySheet.open(a, "expense", null);
  assertNotNull(draftSheet(a));
  Bundle b = new Bundle(); a.onSaveInstanceState(b);
  assertNull("a sheet opened and left alone is not resurrected", b.getString("uiEntryDraft"));
 }
}
