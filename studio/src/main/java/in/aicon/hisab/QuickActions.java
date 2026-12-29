/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.Gravity;
import android.widget.*;

/**
 * What a long press on the plus offers: the four ways to start an entry that are not "type it".
 * A tap on the plus still opens the entry sheet, exactly as before.
 */
final class QuickActions {
 private QuickActions() {}

 static void open(MainActivity a) {
  Hints.dismissPlus(a);
  LinearLayout c = Sheets.sheetBody(a, "Start an entry");
  row(a, c, "mic", "Speak it", "Say it and check the amount", () -> {
   a.closeAll();
   Voice.tap(a, text -> a.runOnUiThread(() -> EntrySheet.openHeard(a, text)), null);
  });
  row(a, c, "bills", "Photo", "Read a bill photo", () -> { a.closeAll(); BillScan.open(a); });
  row(a, c, "coin", "Income", "Money that came in", () -> { a.closeAll(); a.openEntry("income", null); });
  row(a, c, "swap", "Transfer", "Move money between accounts", () -> { a.closeAll(); a.openEntry("transfer", null); });
  Sheets.show(a, c);
 }

 private static void row(MainActivity a, LinearLayout c, String icon, String title, String sub, Runnable go) {
  LinearLayout r = Ui.row(a); r.setGravity(Gravity.CENTER_VERTICAL);
  r.setPadding(Ui.dp(6), Ui.dp(13), Ui.dp(6), Ui.dp(13));
  r.addView(Ui.badge(a, icon, 42, Ui.surface2, Ui.ink), Ui.lpm(Ui.dp(42), Ui.dp(42), 0, 0, 14, 0));
  LinearLayout m = Ui.col(a);
  m.addView(Ui.text(a, L.t(title), 16, Ui.ink, true));
  m.addView(Ui.text(a, L.t(sub), 12.5f, Ui.muted, false));
  r.addView(m, Ui.weight(1));
  r.setTag("quick" + title);
  Ui.tap(r, go);
  c.addView(r);
 }
}
