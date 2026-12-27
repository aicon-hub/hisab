/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/**
 * Elastic Slider: a glass slider whose puck stretches with drag speed and
 * snaps back with a spring, like the reference elastic volume. Ends rubber
 * band. Values are 0..max. Used for the custom accent colour sliders.
 */
final class ElasticSlider extends View {
 interface OnValue { void changed(int value); }

 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private int max = 255, value;
 private int tint = 0xFFFFFFFF;
 private OnValue listener;
 private boolean dragging;
 private float lastX, stretch; // signed px stretch of the puck
 private ValueAnimator anim;
 private final Motion.Spring stretchSpring = new Motion.Spring(240, 15);

 ElasticSlider(MainActivity a) {
  super(a);
  setMinimumHeight(Ui.dp(48));
  setContentDescription(L.t("Slider"));
 }

 void setMax(int m) { max = Math.max(1, m); }
 void setValue(int v) { value = Math.max(0, Math.min(max, v)); invalidate(); }
 int getValue() { return value; }
 void setTint(int c) { tint = c; invalidate(); }
 void setOnValue(OnValue l) { listener = l; }

 private float cy() { return getHeight() / 2f; }
 private float trackL() { return Ui.dp(14); }
 private float trackR() { return getWidth() - Ui.dp(14); }
 private float puckX() { return trackL() + (trackR() - trackL()) * (value / (float) max); }

 @Override public boolean onTouchEvent(MotionEvent e) {
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN:
    dragging = true; lastX = e.getX(); Motion.stop(anim); Ui.buzzTick(this);
    moveTo(e.getX());
    return true;
   case MotionEvent.ACTION_MOVE:
    if (!dragging) return true;
    float dx = e.getX() - lastX; lastX = e.getX();
    stretch = Math.max(-Ui.dp(16), Math.min(Ui.dp(16), stretch + dx * 0.9f));
    moveTo(e.getX());
    return true;
   case MotionEvent.ACTION_UP:
   case MotionEvent.ACTION_CANCEL:
    dragging = false;
    relax();
    return true;
  }
  return super.onTouchEvent(e);
 }

 private void moveTo(float x) {
  float frac = (x - trackL()) / Math.max(1f, trackR() - trackL());
  int v = Math.round(Math.max(0f, Math.min(1f, frac)) * max);
  if (v != value) { value = v; if (listener != null) listener.changed(v); }
  invalidate();
 }

 /** The puck's stretch springs back to zero. */
 private void relax() {
  if (!Ui.motion(this)) { stretch = 0; invalidate(); return; }
  stretchSpring.snap(stretch);
  Motion.stop(anim);
  anim = Motion.loop(this, (f, dt) -> {
   stretch = stretchSpring.step(0, dt);
   invalidate();
   if (stretchSpring.settled(0)) { stretch = 0; invalidate(); Motion.stop(anim); }
  });
 }

 @Override protected void onDraw(Canvas c) {
  float l = trackL(), r = trackR(), cy = cy();
  float th = Ui.dp(10);
  // glass track
  Ui.shadeRect(c, l, cy - th / 2f, r, cy + th / 2f, th / 2f);
  // filled part in the tint colour
  float px = puckX();
  paint.setColor(Ui.withAlpha(tint == 0xFFFFFFFF ? Ui.accent : tint, 0xCC));
  c.drawRoundRect(new RectF(l, cy - th / 2f, Math.max(px, l + th), cy + th / 2f), th / 2f, th / 2f, paint);
  // puck: a circle stretched along the drag direction, drawn as a capsule
  float pr = Ui.dp(11);
  float sx = Math.abs(stretch);
  float dir = stretch >= 0 ? 1 : -1;
  paint.setColor(tint == 0xFFFFFFFF ? Ui.accent : tint);
  RectF puck = new RectF(px - pr - (dir < 0 ? sx : 0), cy - pr, px + pr + (dir > 0 ? sx : 0), cy + pr);
  c.drawRoundRect(puck, pr, pr, paint);
  paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(1, Ui.dp(1))); paint.setColor(Ui.edge());
  c.drawRoundRect(puck, pr, pr, paint);
  paint.setStyle(Paint.Style.FILL);
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }
}
