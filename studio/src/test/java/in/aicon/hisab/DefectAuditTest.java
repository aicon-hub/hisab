/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The defects the 26 December audit found, each held down by a test so it cannot come back. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class DefectAuditTest {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); ChatPage.LOG.clear(); Lock.clear(a.db); }
 @After public void stop() { AiEngine.backend = AiEngine.JNI; AiEngine.loadedId = ""; Lock.clear(a.db); Lock.unlocked = true; }

 /** A CSV amount the reader cannot parse is skipped, never imported as one paise. */
 @Test public void anUnreadableCsvAmountIsSkippedNotImportedAsAPaisa() {
  List<String[]> rows = new ArrayList<>();
  rows.add(new String[]{"Date", "Amount", "Title"});
  rows.add(new String[]{"2026-12-20", "12.345", "tea"});
  rows.add(new String[]{"2026-12-20", "40", "coffee"});
  OcrParse.Result r = AnyCsv.detect(rows, LocalDate.of(2026, 12, 26));
  int entries = 0; long total = 0;
  for (OcrParse.Day d : r.days) for (OcrParse.Entry e : d.entries) { entries++; total += e.amount; }
  assertEquals("only the readable row is imported", 1, entries);
  assertEquals("and it keeps its own amount", 4000L, total);
  assertEquals("the unreadable row is counted as ignored", 1, r.ignored);
 }

 /** Compact money keeps its sign. */
 @Test public void compactMoneyKeepsTheMinus() {
  assertTrue(Fmt.compact(-123400L).startsWith("-"));
  assertEquals(Fmt.compact(123400L), Fmt.compact(-123400L).substring(1));
 }

 /** A stored date that does not parse never throws; the caller gets its fallback. */
 @Test public void aBadStoredDateFallsBackInsteadOfThrowing() {
  LocalDate fallback = LocalDate.of(2026, 12, 26);
  assertEquals(fallback, Fmt.dateOr("not-a-date", fallback));
  assertEquals(fallback, Fmt.dateOr("", fallback));
  assertEquals(fallback, Fmt.dateOr(null, fallback));
  assertEquals(LocalDate.of(2026, 12, 20), Fmt.dateOr("2026-12-20", fallback));
  assertNotNull("a repeat with a bad next date still advances", Store.advance("garbage", "monthly", 31));
 }

 /** A repeat with a bad stored date does not take the home screen down. */
 @Test public void aBadRepeatDateDoesNotBreakTheHomeScreen() {
  Store.Rec r = new Store.Rec(); r.title = "Rent"; r.kind = "expense"; r.amount = 100000; r.period = "monthly"; r.next = "garbage"; r.active = true;
  r.account = a.db.accounts().isEmpty() ? 0 : a.db.accounts().get(0).id;
  a.db.saveRec(r);
  a.refresh();
  assertTrue(true);
 }

 /** A reminder time that is not a number falls back to the default instead of crashing at launch. */
 @Test public void aBadReminderTimeDoesNotCrashTheLaunch() {
  a.db.setPref("remindAt", "");
  Reminders.schedule(a, a.db);
  a.db.setPref("remindAt", "banana");
  Reminders.schedule(a, a.db);
 }

 /** Leaving the app puts the PIN back up, and a picker the app itself opened does not. */
 @Test public void leavingTheAppLocksItAgain() {
  Lock.set(a.db, "1234");
  assertTrue(Lock.unlocked);
  a.onStop();
  assertFalse("leaving must re-lock", Lock.unlocked);
  a.onResume();
  assertNotNull("and coming back must show the gate", a.lockLayer);
 }

 @Test public void aPickerTheAppOpenedDoesNotRelock() {
  Lock.set(a.db, "1234");
  a.awayDepth = 1;
  a.onStop();
  assertTrue("the app sent him out, so this is not walking away", Lock.unlocked);
  a.awayDepth = 0;
  a.onActivityResult(1, 0, null);
  a.onResume();
  assertNull("no gate over a picker", a.lockLayer);
 }
}
