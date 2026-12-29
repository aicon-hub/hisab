/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.graphics.*;
import android.view.View;
import java.time.YearMonth;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The states a phone gets into that a tidy walk-through never does: an empty ledger, no accounts at all, a group
 * deleted while its page is open, a rebuild while sheets are open, a profile switch with a sheet up, everything
 * in the Trash, and absurd amounts. Each one lays out and draws, and fails on the first thing that throws.
 */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class EdgeStateSweepTest {

 private MainActivity a;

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
  try { r.run(); render(); }
  catch (Throwable t) { throw new AssertionError("crash on: " + name + " -> " + t, t); }
 }

 /** 1. Nothing at all: no accounts, no categories, no entries. Every screen and sheet still opens. */
 @Test public void anEmptyLedgerOpensEveryScreen() throws Exception {
  a = ShotTest.start(false);
  a.db.wipe();
  a.db.getWritableDatabase().delete("account", null, null);
  a.db.getWritableDatabase().delete("category", null, null);
  org.robolectric.shadows.ShadowLooper.idleMainLooper();

  step("home with nothing", () -> { a.showTab(0, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); });
  step("ledger with nothing", () -> { a.showTab(1, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); });
  step("insights with nothing", () -> { a.showTab(3, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); });
  step("people with nothing", () -> { a.showTab(4, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); });
  step("entry sheet with no account", () -> { a.openEntry("expense", null); a.closeAll(); });
  step("quick ring with no account", () -> { QuickActions.open(a); QuickActions.close(a); });
  step("budgets with nothing", () -> { Pages.budgets(a); a.closeAll(); });
  step("goals with nothing", () -> { Pages.goals(a); a.closeAll(); });
  step("groups page with nothing", () -> { Groups.open(a, 999); a.closeAll(); });
  step("statement with nothing", () -> { Statement.optionsSheet(a, YearMonth.now()); a.closeAll(); });
  step("trash with nothing", () -> { Trash.open(a); a.closeAll(); });
 }

 /** 2. The page under a sheet goes away: a group deleted while its page is open, and a full rebuild with sheets up. */
 @Test public void thePageUnderASheetCanGoAway() throws Exception {
  a = ShotTest.start(false);
  a.db.wipe(); a.db.seedBasics();
  Db d = a.db.getWritableDatabase();
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',5000,'2026-12-20',1,0,0,'invented row',0,0,'')");
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  List<Store.Tx> txs = a.db.recent(5);
  long g = a.db.addGroup("Invented trip", "Teal");
  a.db.setGroup(txs.get(0).id, g);

  step("group page then ungroup behind it", () -> {
   Groups.open(a, g);
   a.db.ungroup(g);
   a.refresh();
  });
  a.closeAll();
  step("group page then delete its entry behind it", () -> {
   Groups.open(a, g);
   a.db.deleteTx(txs.get(0).id);
   a.refresh();
  });
  a.closeAll();
  step("rebuild with sheets open", () -> {
   Settings.open(a);
   Pages.budgets(a);
   a.build();
  });
  a.closeAll();
  step("rebuild with the ring open", () -> {
   QuickActions.open(a);
   a.build();
   QuickActions.close(a);
  });
  a.closeAll();
  step("profile switch with a sheet open", () -> {
   Settings.open(a);
   a.closeAll();
   a.build();
  });
 }

 /** 3. Everything in the Trash, and the odd rows: a zero amount, a huge amount, a very long note, a person who is
  *  no longer there, and a group whose entries are all gone. */
 @Test public void theOddRowsAndAnEmptiedLedgerStillDraw() throws Exception {
  a = ShotTest.start(false);
  a.db.wipe(); a.db.seedBasics();
  Db d = a.db.getWritableDatabase();
  StringBuilder note = new StringBuilder();
  for (int i = 0; i < 400; i++) note.append("invented words ");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',0,'2026-12-20',1,0,0,'zero amount',0,0,'')");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',999999999999,'2026-12-21',1,0,0,'huge amount',0,0,'')");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',100,'2026-12-22',1,0,0,?,0,0,'')", new Object[]{note.toString()});
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('lent',700,'2026-12-23',1,0,0,'person gone',42,0,'')");
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  long g = a.db.addGroup("Empty group", "");
  List<Store.Tx> txs = a.db.recent(10);

  step("ledger with the odd rows", () -> { a.showTab(1, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); });
  step("insights with the odd rows", () -> { a.showTab(3, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); });
  step("entry detail with a person who is gone", () -> { a.openTx(txs.get(0)); a.closeAll(); });
  step("empty group page", () -> { Groups.open(a, g); a.closeAll(); });
  step("groups assign with nothing free", () -> { Set<Long> ids = new LinkedHashSet<>(); ids.add(txs.get(0).id); Groups.assign(a, ids); a.closeAll(); });
  step("everything to the trash", () -> {
   List<Long> ids = new ArrayList<>();
   for (Store.Tx t : a.db.recent(50)) ids.add(t.id);
   a.db.trashMany(ids, n -> { });
   a.refresh(); a.showTab(1, false); a.showTab(3, false);
  });
  step("trash with everything in it", () -> { Trash.open(a); a.closeAll(); });
 }
}
