/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A plain full-screen "working" card for jobs that run on a worker thread. It blocks taps, has no animation, and says what is happening. */
final class Busy {
 private Busy() { }

 /** Shown on the main thread; set and close may be called from any thread. */
 static final class Handle {
  private final MainActivity a; private final FrameLayout layer; private final TextView line;
  Handle(MainActivity a, FrameLayout layer, TextView line) { this.a = a; this.layer = layer; this.line = line; }
  void set(String text) { a.runOnUiThread(() -> line.setText(L.t(text))); }
  void close() { a.runOnUiThread(() -> { if (layer.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) layer.getParent()).removeView(layer); }); }
 }

 static Handle show(MainActivity a, String title, String detail) {
  FrameLayout layer = new FrameLayout(a); layer.setClickable(true); layer.setFocusable(true); layer.setBackgroundColor(Ui.scrim);
  LinearLayout card = Ui.col(a); card.setPadding(Ui.dp(24), Ui.dp(22), Ui.dp(24), Ui.dp(22)); card.setBackground(Ui.shape(Ui.surface, 24));
  card.addView(Ui.text(a, title, 17, Ui.ink, true));
  TextView line = Ui.text(a, detail, 14, Ui.muted, false); card.addView(line, Ui.lpm(-2, -2, 0, 8, 0, 0));
  card.addView(Ui.text(a, "Keep Hisab open. Your data is not changed if this stops.", 12.5f, Ui.muted, false), Ui.lpm(-2, -2, 0, 10, 0, 0));
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER); lp.leftMargin = lp.rightMargin = Ui.dp(32);
  layer.addView(card, lp);
  a.layerHostRoot().addView(layer, new FrameLayout.LayoutParams(-1, -1)); layer.setElevation(Ui.dp(40));
  return new Handle(a, layer, line);
 }
}
