/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import java.time.YearMonth;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;


/** Walks every screen and every sheet the app can open, laying out and drawing each one, and fails on the first
 *  thing that throws. Everything on the ledger is invented. */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class CrashSweepTest {

 private MainActivity a;
 private final List<String> walked = new ArrayList<>();

 /** Lays the screen out at phone size and draws it, which is where a bad measure, a null colour or an empty
  *  adapter shows up as a crash rather than as a wrong pixel. */
 private void render() {
  View v = a.getWindow().getDecorView();
  int w = 1080, h = 2340;
  v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
  v.layout(0, 0, w, h);
  Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
  v.draw(new Canvas(b));
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
 }

 private void step(String name, Runnable r) {
  try { r.run(); render(); walked.add(name); }
  catch (Throwable t) { throw new AssertionError("crash on: " + name + " -> " + t, t); }
 }

 private static void idle() { org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

 @Test public void everyScreenOpensWithoutACrash() throws Exception {
  a = ShotTest.start(false);
  a.db.wipe(); a.db.seedBasics();
  Db d = a.db.getWritableDatabase();
  String today = java.time.LocalDate.now().toString();
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',16715,'" + today + "',1,0,0,'invented row',0,0,'')");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('income',90000,'" + today + "',1,0,0,'invented salary',0,0,'')");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('transfer',5000,'" + today + "',1,2,0,'invented move',0,0,'')");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('lent',2500,'" + today + "',1,0,0,'invented loan',1,0,'')");
  idle();
  List<Store.Tx> txs = a.db.recent(10);
  long group = a.db.addGroup("Invented trip", "Teal");
  a.db.setGroup(txs.get(0).id, group);

  step("home", () -> { a.showTab(0, false); idle(); });
  step("ledger", () -> { a.showTab(1, false); idle(); });
  step("insights", () -> { a.showTab(3, false); idle(); });
  step("people", () -> { a.showTab(4, false); idle(); });

  for (String kind : Store.KINDS) step("entry sheet " + kind, () -> { a.openEntry(kind, null); idle(); a.closeAll(); });
  step("entry detail expense", () -> { a.openTx(txs.get(0)); idle(); a.closeAll(); });
  step("entry detail transfer", () -> { a.openTx(txs.get(2)); idle(); a.closeAll(); });
  step("entry sheet editing", () -> { a.openEntry("expense", txs.get(0)); idle(); a.closeAll(); });

  step("quick ring", () -> { QuickActions.open(a); idle(); QuickActions.close(a); });
  step("ledger filter sheet", () -> { a.showTab(1, false); LedgerPage.filterSheet(a); idle(); a.closeAll(); });
  step("ledger search", () -> { a.ledgerQuery = "invented"; a.refresh(); idle(); a.ledgerQuery = ""; a.refresh(); });
  step("ledger selection", () -> { a.showTab(1, false); a.select(txs.get(0).id); idle(); a.clearSelect(); idle(); });

  step("groups page", () -> { Groups.open(a, group); idle(); a.closeAll(); });
  step("groups assign", () -> { Set<Long> ids = new LinkedHashSet<>(); ids.add(txs.get(1).id); Groups.assign(a, ids); idle(); a.closeAll(); });
  step("groups create", () -> { Set<Long> ids = new LinkedHashSet<>(); ids.add(txs.get(1).id); Groups.create(a, ids); idle(); a.closeAll(); });
  step("groups menu", () -> { Groups.menu(a, group); idle(); a.closeAll(); });
  step("groups add entries", () -> { Groups.addEntries(a, group); idle(); a.closeAll(); });
  step("groups remove menu", () -> { Groups.removeMenu(a, group, txs.get(0)); idle(); a.closeAll(); });
  step("groups ungroup confirm", () -> { Groups.ungroupConfirm(a, group); idle(); a.closeAll(); });
  step("groups delete confirm", () -> { Groups.deleteEntries(a, group); idle(); a.closeAll(); });

  step("settings", () -> { Settings.open(a); idle(); });
  for (String sec : new String[]{"look", "money", "privacy", "data", "about", "ai", "sms", "reminders", "language", "backup"})
   step("settings " + sec, () -> { a.settingsSection = sec; a.closeAll(); Settings.open(a); idle(); });
  a.settingsSection = ""; a.closeAll();

  step("accounts", () -> { Pages.accounts(a); idle(); a.closeAll(); });
  step("budgets", () -> { Pages.budgets(a); idle(); a.closeAll(); });
  step("goals", () -> { Pages.goals(a); idle(); a.closeAll(); });
  step("add goal", () -> { Pages.addGoal(a); idle(); a.closeAll(); });
  step("recurring", () -> { Pages.recurring(a); idle(); a.closeAll(); });
  step("categories", () -> { Pages.categories(a); idle(); a.closeAll(); });
  step("split a bill", () -> { Pages.split(a); idle(); a.closeAll(); });
  step("icon picker", () -> { Pages.iconPicker(a, "food", s -> { }); idle(); a.closeAll(); });

  step("trash", () -> { Trash.open(a); idle(); a.closeAll(); });
  step("chat", () -> { ChatPage.open(a); idle(); a.closeAll(); });
  step("models page", () -> { ModelsPage.open(a); idle(); a.closeAll(); });
  step("backup export", () -> { Backup.password(a, true); idle(); a.closeAll(); });
  step("backup restore", () -> { Backup.password(a, false); idle(); a.closeAll(); });
  step("statement", () -> { Statement.optionsSheet(a, YearMonth.now()); idle(); a.closeAll(); });
  step("bill scan", () -> { BillScan.open(a); idle(); a.closeAll(); });
  step("income sources", () -> { IncomeSources.open(a); idle(); a.closeAll(); });
  step("profiles", () -> { Profiles.open(a); idle(); a.closeAll(); });
  step("lock screen", () -> { a.showLock(); idle(); a.closeAll(); });

  assertTrue("walked " + walked.size() + " screens", walked.size() > 35);
 }
}
