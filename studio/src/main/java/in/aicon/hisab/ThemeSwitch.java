/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * Theme Switch: a smoked-glass toggle with an eclipse knob. The knob and its
 * trailing wake merge through the gooey SDF while it travels, and a crescent
 * shows on the dark side. Used for the dark-mode switches in Settings.
 */
final class ThemeSwitch extends View {
 interface OnChange { void changed(boolean on); }

 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private boolean on;
 private OnChange listener;
 private float travel; // 0 off, 1 on (animated)
 private float wake; // lagging knob position while travelling
 private ValueAnimator anim;
 private final Motion.Spring knobSpring = new Motion.Spring(150, 13);

 ThemeSwitch(MainActivity a, boolean start, OnChange listener) {
  super(a); this.on = start; this.listener = listener;
  travel = start ? 1f : 0f; wake = travel;
  setMinimumWidth(Ui.dp(64)); setMinimumHeight(Ui.dp(48));
  setContentDescription(L.t("Switch"));
  setClickable(true);
  setAccessibilityDelegate(Ui.SPEAK);
  setTag("themeSwitch");
 }

 boolean isOn() { return on; }
 void setOn(boolean v) { set(v, false); }

 @Override public boolean performClick() {
  super.performClick();
  set(!on, true);
  return true;
 }

 /** Flips the switch. Fires the listener only for user taps. */
 void set(boolean v, boolean fire) {
  if (v == on && travel == (v ? 1f : 0f)) return;
  on = v;
  Ui.buzzTick(this);
  if (fire && listener != null) listener.changed(v);
  if (!Ui.motion(this)) { travel = v ? 1f : 0f; wake = travel; invalidate(); return; }
  Motion.stop(anim);
  knobSpring.snap(travel * 100);
  final float target = v ? 100f : 0f;
  anim = Motion.loop(this, (f, dt) -> {
   travel = knobSpring.step(target, dt) / 100f;
   wake += (travel - wake) * Math.min(1f, dt * 14f);
   invalidate();
   if (knobSpring.settled(target)) { travel = v ? 1f : 0f; wake = travel; invalidate(); Motion.stop(anim); }
  });
 }

 @Override protected void onDraw(Canvas c) {
  int w = getWidth(), h = getHeight();
  float tw = Ui.dp(56), th = Ui.dp(32);
  float l = (w - tw) / 2f, t = (h - th) / 2f, r = l + tw, b = t + th;
  float cy = (t + b) / 2f;
  // glass track
  Ui.shadeRect(c, l, t, r, b, th / 2f);
  // knob with its trailing wake merged like liquid
  float kr = th / 2f - Ui.dp(3.5f);
  float kx = l + th / 2f + travel * (tw - th);
  float wx = l + th / 2f + wake * (tw - th);
  paint.setColor(Ui.dark ? Ui.accent : Ui.ink);
  c.drawCircle(wx, cy, kr * 0.82f, paint);
  c.drawCircle(kx, cy, kr, paint);
  // crescent on the knob: a surface-coloured bite taken out of the disc
  paint.setColor(Ui.dark ? Ui.surface : Ui.bg);
  float bite = kr * (0.25f + 0.55f * (1f - travel));
  c.drawCircle(kx + kr * 0.45f, cy - kr * 0.18f, bite, paint);
  // rim
  paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(1, Ui.dp(1))); paint.setColor(Ui.edge());
  c.drawCircle(kx, cy, kr, paint);
  paint.setStyle(Paint.Style.FILL);
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }
}
