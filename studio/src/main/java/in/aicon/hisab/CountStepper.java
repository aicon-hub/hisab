/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Count Stepper: one smoked-glass capsule holding minus, the count and plus.
 * On a tap a blob swells out of the tapped side and merges back, and the
 * count ticks. Like the reference cart stepper.
 */
final class CountStepper extends FrameLayout {
 interface OnCount { void changed(int count); }

 private final Ui.Blobs goo = new Ui.Blobs();
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final TextView minus, plus, countView;
 private int count, min = 2, max = 50;
 private OnCount listener;
 private float bump; // 0..1 while the bump blob is out
 private int bumpSide; // -1 minus, +1 plus
 private ValueAnimator anim;

 CountStepper(MainActivity a, int start, OnCount listener) {
  super(a); this.listener = listener; this.count = start;
  setWillNotDraw(false);
  setClipChildren(false); setClipToPadding(false);
  FrameLayout row = new FrameLayout(a);
  minus = Ui.text(a, "\u2212", 20, Ui.ink, true); minus.setGravity(Gravity.CENTER);
  minus.setContentDescription(L.t("Fewer")); minus.setMinWidth(Ui.dp(48)); minus.setMinHeight(Ui.dp(44));
  plus = Ui.text(a, "+", 20, Ui.ink, true); plus.setGravity(Gravity.CENTER);
  plus.setContentDescription(L.t("More")); plus.setMinWidth(Ui.dp(48)); plus.setMinHeight(Ui.dp(44));
  countView = Ui.big(a, String.valueOf(count), 18, Ui.ink); countView.setGravity(Gravity.CENTER); countView.setMinWidth(Ui.dp(40));
  LinearLayout inner = new LinearLayout(a); inner.setOrientation(LinearLayout.HORIZONTAL); inner.setGravity(Gravity.CENTER);
  inner.addView(minus); inner.addView(countView); inner.addView(plus);
  row.addView(inner, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
  addView(row, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
  Ui.tap(minus, () -> step(-1));
  Ui.tap(plus, () -> step(1));
  setContentDescription(L.t("How many people"));
  setTag("countStepper");
 }

 void setRange(int min, int max) { this.min = min; this.max = max; }
 int count() { return count; }
 void setCount(int n) { count = Math.max(min, Math.min(max, n)); countView.setText(String.valueOf(count)); invalidate(); }

 /** Moves the count, clamps to the range, plays the bump. */
 void step(int dir) {
  int next = Math.max(min, Math.min(max, count + dir));
  if (next == count) { Ui.buzzNo(this); return; }
  count = next;
  countView.setText(String.valueOf(count));
  Ui.buzzTick(this);
  if (listener != null) listener.changed(count);
  if (!Ui.motion(this)) return;
  bumpSide = dir; bump = 0f;
  Motion.stop(anim);
  final Motion.Spring s = new Motion.Spring(200, 11); s.snap(0);
  anim = Motion.loop(this, (f, dt) -> {
   bump = s.step(100, dt) / 100f;
   float wave = (float) Math.sin(Math.min(1f, bump) * Math.PI);
   countView.setScaleX(1f + 0.18f * wave); countView.setScaleY(1f + 0.18f * wave);
   invalidate();
   if (s.settled(100)) { bump = 0; countView.setScaleX(1f); countView.setScaleY(1f); invalidate(); Motion.stop(anim); }
  });
 }

 @Override protected void onDraw(Canvas c) {
  int w = getWidth(), h = getHeight();
  float cy = h / 2f, pad = Ui.dp(3);
  // capsule approximated by three merged circles; a fourth swells on the tapped side
  goo.n = bump > 0f ? 4 : 3;
  goo.k = Ui.dp(20);
  float cr = (h - pad * 2) / 2f;
  goo.x[0] = pad + cr; goo.y[0] = cy; goo.r[0] = cr;
  goo.x[1] = w - pad - cr; goo.y[1] = cy; goo.r[1] = cr;
  goo.x[2] = w / 2f; goo.y[2] = cy; goo.r[2] = cr;
  if (bump > 0f) {
   float wave = (float) Math.sin(Math.min(1f, bump) * Math.PI);
   goo.x[3] = bumpSide > 0 ? w - pad - cr + wave * Ui.dp(7) : pad + cr - wave * Ui.dp(7);
   goo.y[3] = cy; goo.r[3] = cr * (0.6f + 0.4f * wave);
  }
  goo.draw(c, w, h);
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }
}
