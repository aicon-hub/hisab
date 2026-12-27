/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Screens with 100,000 live entries (invented rows). Prints how long each page takes to build. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Perf1049Test {
 static void seedLive(Store db, int n) {
  java.util.List<Store.Acc> accs = db.accounts(); java.util.List<Store.Cat> cats = db.categories("expense");
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < n; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',?,?,?,0,?,?,0,0,'')", new Object[]{1000L + i, String.format("2026-%02d-%02d", 1 + i % 11, 1 + i % 28), accs.get(i % accs.size()).id, cats.get(i % cats.size()).id, "fake " + i});
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }
 @Test public void totalsComeFromTheDatabaseAndMatchTheRows() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  long acc = db.accounts().get(0).id, cat = db.categories("expense").get(0).id;
  Db d = db.getWritableDatabase();
  String[][] rows = {{"expense","100","2026-03-02","tea"},{"expense","250","2026-03-02","tea"},{"income","900","2026-03-05",""},{"expense","40","2026-04-01","bus"},{"expense","70","2026-05-09","bus"}};
  for (String[] r : rows) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,0,'')", new Object[]{r[0], Long.parseLong(r[1]), r[2], acc, cat, r[3]});
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',5000,'2026-03-03',?,0,?,'gone',0,1,'')", new Object[]{acc, cat});
  long[] t = db.kindTotals("2026-03-01", "2026-03-31"); assertEquals(900, t[0]); assertEquals(350, t[1]);
  assertEquals(2, db.entryDays("2026-03-01", "2026-03-31").size());
  assertEquals(Long.valueOf(350), db.expenseByDay("2026-03-01", "2026-03-31").get("2026-03-02")); assertNull(db.expenseByDay("2026-03-01", "2026-03-31").get("2026-03-03"));
  java.util.Map<String, Long> notes = db.topNotes("2026-03-01", "2026-05-31", 2); assertEquals("tea", notes.keySet().iterator().next()); assertEquals(2, notes.size());
  long[][] m = db.monthlyTotals(java.time.YearMonth.of(2026, 3), 3); assertEquals(350, m[1][0]); assertEquals(40, m[1][1]); assertEquals(70, m[1][2]); assertEquals(900, m[0][0]);
 }

 @Test public void streakAndForecastDoNotLoadEveryRow() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics(); seedLive(db, 100000);
  java.time.LocalDate today = java.time.LocalDate.now();
  long t = System.currentTimeMillis(); Habits.streak(db, today); Forecast.monthEnd(db, today); long ms = System.currentTimeMillis() - t;
  assertTrue("streak and forecast took " + ms + " ms", ms < 600);
 }

 @Test public void lookChangeRebuildsOnceAndSwitchesTheTheme() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.setPref("appearance", "Dark"); a.restyle(); assertTrue(Ui.dark);
  a.db.setPref("appearance", "Light"); a.restyle(); assertFalse(Ui.dark);
 }

 @Test public void aboutShowsTheInstalledVersion() throws Exception {
  MainActivity a = ShotTest.start(false); assertFalse(Settings.versionName(a).contains("1.0.43"));
 }

 @Test public void pageBuildTimesWithOneLakhEntries() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics(); seedLive(db, 100000);
  StringBuilder sb = new StringBuilder();
  for (int r = 0; r < 2; r++) {
   long t = System.currentTimeMillis(); HomePage.build(a); long home = System.currentTimeMillis() - t;
   t = System.currentTimeMillis(); LedgerPage.build(a); long led = System.currentTimeMillis() - t;
   t = System.currentTimeMillis(); InsightsPage.build(a); long ins = System.currentTimeMillis() - t;
   t = System.currentTimeMillis(); PeoplePage.build(a); long ppl = System.currentTimeMillis() - t;
   sb.append("run").append(r).append(" home=").append(home).append(" ledger=").append(led).append(" insights=").append(ins).append(" people=").append(ppl).append("; ");
  }
  java.time.LocalDate today = java.time.LocalDate.now(); java.time.YearMonth ym = java.time.YearMonth.from(today);
  long t = System.currentTimeMillis(); db.txs(Fmt.from(ym), Fmt.to(ym)); sb.append("txsMonth=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); Forecast.monthEnd(db, today); sb.append(" forecast=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); Habits.streak(db, today); sb.append(" streak=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); Habits.goalLine(db, today); sb.append(" goalLine=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); for (Store.Acc x : db.accounts()) db.balance(x); sb.append(" balances=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); db.recent(6); sb.append(" recent=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); db.expenseSum(Fmt.from(ym), today.toString()); sb.append(" expSum=").append(System.currentTimeMillis() - t);
  t = System.currentTimeMillis(); db.hasData(); sb.append(" hasData=").append(System.currentTimeMillis() - t);
  System.out.println("PERF1049 " + sb);
 }
}
