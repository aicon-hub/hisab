/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * The bar that stands over the dock while entries are ticked: how many, and what can be done with them.
 * It is the only place a group of entries is acted on at once, so every action here takes the whole ticked set.
 */
final class Selection {
 private Selection() {}

 static View bar(MainActivity a, java.util.Set<Long> ids) {
  LinearLayout card = Ui.col(a);
  card.setBackground(Ui.shape(Ui.surface, 26));
  card.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(14), Ui.dp(12));
  card.setTag("selBarCard");

  LinearLayout top = Ui.row(a); top.setGravity(Gravity.CENTER_VERTICAL);
  TextView count = Ui.text(a, ids.size() + " " + L.t("selected"), 14, Ui.ink, true);
  count.setTag("selCount"); top.addView(count, Ui.weight(1));
  TextView cancel = Ui.text(a, L.t("Cancel"), 14, Ui.accent, true);
  cancel.setPadding(Ui.dp(18), Ui.dp(12), Ui.dp(4), Ui.dp(12));
  cancel.setTag("selCancel"); cancel.setContentDescription(L.t("Cancel selection"));
  Ui.tap(cancel, a::clearSelect); top.addView(cancel);
  card.addView(top);

  LinearLayout acts = Ui.row(a); acts.setGravity(Gravity.CENTER_VERTICAL);
  TextView group = Ui.button(a, L.t("Group"), false);
  group.setTag("selGroup"); acts.addView(group, Ui.weight(1));
  Ui.tap(group, () -> Groups.assign(a, ids));
  TextView move = Ui.button(a, L.t("Move"), false);
  LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f); mlp.leftMargin = Ui.dp(8);
  move.setTag("selMove"); acts.addView(move, mlp);
  Ui.tap(move, a::moveSelected);
  /* Deleting several entries is the one action here that cannot be shrugged off, so it keeps the hold. */
  HoldDelete del = new HoldDelete(a, L.t("Delete"), a::deleteSelected);
  del.setTag("selDelete");
  LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, Ui.dp(48), 1f); dlp.leftMargin = Ui.dp(8);
  acts.addView(del, dlp);
  card.addView(acts);
  return card;
 }
}
