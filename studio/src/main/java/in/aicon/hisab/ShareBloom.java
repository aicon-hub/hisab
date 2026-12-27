/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Share Bloom: a smoked-glass share pill. On tap a bloom of dots and rings
 * springs out of the centre, then the share action runs. Reduce motion runs
 * the action with a plain pressed flash.
 */
final class ShareBloom extends FrameLayout {
 interface Action { void run(); }

 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Action action;
 private ValueAnimator anim;
 private float bloom = -1f; // 0..1 while blooming
 private boolean busy;

 ShareBloom(MainActivity a, String text, Action action) {
  super(a); this.action = action;
  setWillNotDraw(false);
  setBackground(Ui.capsule(24));
  LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER);
  ImageView glyph = Ui.icon(a, "share", 18, Ui.ink); row.addView(glyph);
  TextView label = Ui.text(a, text, 13.5f, Ui.ink, true); label.setPadding(Ui.dp(7), 0, 0, 0); row.addView(label);
  addView(row, new LayoutParams(-2, -2, Gravity.CENTER));
  setClipChildren(false); setClipToPadding(false);
  setContentDescription(L.t(text));
  setTag("shareBloom");
  Ui.tap(this, this::go);
 }

 void go() {
  Ui.buzzOk(this);
  if (!Ui.motion(this)) { action.run(); return; }
  if (busy) return;
  busy = true;
  Motion.stop(anim);
  final long[] t0 = {System.nanoTime()};
  anim = Motion.loop(this, (f, dt) -> {
   bloom = (System.nanoTime() - t0[0]) / 7.0e8f;
   invalidate();
   if (bloom >= 1f) { Motion.stop(anim); bloom = -1f; busy = false; invalidate(); action.run(); }
  });
 }

 @Override protected void onDraw(Canvas c) {
  super.onDraw(c);
  if (bloom < 0f) return;
  int w = getWidth(), h = getHeight();
  float cx = w / 2f, cy = h / 2f;
  // expanding ring
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(Ui.dp(2));
  paint.setColor(Ui.withAlpha(Ui.accent, (int) (0xB0 * (1f - bloom))));
  c.drawCircle(cx, cy, Ui.dp(10) + bloom * Ui.dp(46), paint);
  // eight dots flying out with a slight spring lag each
  paint.setStyle(Paint.Style.FILL);
  for (int i = 0; i < 8; i++) {
   float lag = Math.max(0f, Math.min(1f, bloom * 1.25f - i * 0.03f));
   float ease = 1f - (1f - lag) * (1f - lag);
   double ang = i * Math.PI / 4 + 0.35;
   float d = ease * Ui.dp(40);
   paint.setColor(Ui.withAlpha(Ui.accent, (int) (0xE0 * (1f - lag))));
   c.drawCircle(cx + (float) Math.cos(ang) * d, cy + (float) Math.sin(ang) * d, Ui.dp(3.2f) * (1f - lag * 0.5f), paint);
  }
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }
}
