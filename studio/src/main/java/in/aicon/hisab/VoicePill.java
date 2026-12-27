/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Voice Note: a smoked-glass pill shown while the phone listens. A red dot,
 * live sound bars and a timer, all inside one glass capsule that grows out of
 * the mic button. Stop ends the timer and hides the pill.
 */
final class VoicePill extends FrameLayout {
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final TextView timer;
 private final float[] bars = new float[5];
 private ValueAnimator anim;
 private long startedAt;
 private boolean live;
 private float phase;

 VoicePill(MainActivity a) {
  super(a);
  setWillNotDraw(false);
  setVisibility(GONE);
  setClipChildren(false); setClipToPadding(false);
  timer = Ui.text(a, "0:00", 14, Ui.ink, true);
  FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.CENTER_VERTICAL);
  tp.rightMargin = Ui.dp(18);
  addView(timer, tp);
  setContentDescription(L.t("Listening"));
  setTag("voicePill");
 }

 boolean live() { return live; }

 /** Starts the listening state: pill appears, bars and timer run. */
 void start() {
  if (live) return;
  live = true;
  startedAt = System.currentTimeMillis();
  setVisibility(VISIBLE);
  if (!Ui.motion(this)) { timer.setText("0:00"); invalidate(); return; }
  setAlpha(0f); setScaleX(0.6f); setPivotX(getWidth()); setPivotY(getHeight() / 2f);
  animate().alpha(1f).scaleX(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(1.8f)).start();
  Motion.stop(anim);
  anim = Motion.loop(this, (f, dt) -> {
   phase += dt;
   for (int i = 0; i < bars.length; i++) {
    float k = (float) Math.sin(phase * 5.2f + i * 1.7f) * 0.5f + (float) Math.sin(phase * 9.1f + i * 0.9f) * 0.5f;
    bars[i] = 0.3f + 0.7f * Math.abs(k);
   }
   long s = (System.currentTimeMillis() - startedAt) / 1000;
   timer.setText((s / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", s % 60));
   invalidate();
  });
 }

 /** Ends the listening state. */
 void stop() {
  if (!live) return;
  live = false;
  Motion.stop(anim);
  if (!Ui.motion(this)) { setVisibility(GONE); return; }
  animate().alpha(0f).scaleX(0.6f).setDuration(180).withEndAction(() -> { setVisibility(GONE); setAlpha(1f); setScaleX(1f); }).start();
 }

 @Override protected void onDraw(Canvas c) {
  if (!live) return;
  int w = getWidth(), h = getHeight();
  float l = Ui.dp(2), t = Ui.dp(2), r = w - Ui.dp(2), b = h - Ui.dp(2);
  Ui.shadeRect(c, l, t, r, b, (b - t) / 2f);
  float cy = (t + b) / 2f;
  // recording dot
  paint.setColor(0xFFFF4D5E);
  float pulse = Ui.motion(this) ? 1f + 0.18f * (float) Math.sin(phase * 4f) : 1f;
  c.drawCircle(l + Ui.dp(16), cy, Ui.dp(4.5f) * pulse, paint);
  // sound bars
  paint.setColor(Ui.accent);
  paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeWidth(Ui.dp(3.5f));
  float bx = l + Ui.dp(30);
  for (int i = 0; i < bars.length; i++) {
   float bh = Ui.dp(6) + bars[i] * Ui.dp(16);
   c.drawLine(bx, cy - bh / 2f, bx, cy + bh / 2f, paint);
   bx += Ui.dp(7);
  }
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); live = false; }
}
