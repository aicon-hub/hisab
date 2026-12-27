/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Hold to Delete: a smoked-glass pill that fills with the danger colour while
 * it is held. Reaching the full hold fires the action; letting go early
 * springs the fill back to zero. A tap alone never deletes.
 */
final class HoldDelete extends FrameLayout {
 static final long HOLD_MS = 900;

 interface Action { void run(); }

 private final LinearLayout pill; private final ImageView glyph; private final TextView label;
 private final FillView fill;
 private final Action action;
 private ValueAnimator anim;
 private float progress; // 0..1 of the hold
 private boolean fired;
 private final Runnable holdTimer = this::complete;

 HoldDelete(MainActivity a, String text, Action action) {
  super(a); this.action = action;
  fill = new FillView(a); addView(fill, new LayoutParams(-1, -1));
  pill = new LinearLayout(a); pill.setOrientation(LinearLayout.HORIZONTAL); pill.setGravity(Gravity.CENTER);
  glyph = Ui.icon(a, "trash", 18, Ui.neg); pill.addView(glyph);
  label = Ui.text(a, text, 13.5f, Ui.neg, true); label.setPadding(Ui.dp(7), 0, 0, 0); pill.addView(label);
  addView(pill, new LayoutParams(-2, -2, Gravity.CENTER));
  setBackground(Ui.capsule(24));
  setClipChildren(false); setClipToPadding(false);
  setContentDescription(L.t(text) + ". " + L.t("Hold to confirm"));
  setTag("holdDelete");
  setClickable(true);
  setAccessibilityDelegate(Ui.SPEAK);
  setOnTouchListener((v, e) -> {
   switch (e.getActionMasked()) {
    case MotionEvent.ACTION_DOWN: Ui.buzzTick(this); startHold(); return true;
    case MotionEvent.ACTION_UP:
    case MotionEvent.ACTION_CANCEL: cancelHold(); return true;
   }
   return false;
  });
 }

 private void startHold() {
  if (fired) return;
  Motion.stop(anim);
  if (!Ui.motion(this)) { postDelayed(holdTimer, HOLD_MS); return; }
  final long[] t0 = {System.nanoTime()};
  anim = Motion.loop(this, (f, dt) -> {
   progress = Math.min(1f, (System.nanoTime() - t0[0]) / (HOLD_MS * 1e6f));
   float swell = 1f + 0.05f * progress;
   pill.setScaleX(swell); pill.setScaleY(swell);
   fill.set(progress);
   if (progress >= 1f) complete();
  });
 }

 private void cancelHold() {
  if (fired) return;
  removeCallbacks(holdTimer);
  Motion.stop(anim);
  if (progress <= 0f) return;
  if (!Ui.motion(this)) { progress = 0; fill.set(0); return; }
  final Motion.Spring s = new Motion.Spring(220, 18); s.snap(progress * 100);
  anim = Motion.loop(this, (f, dt) -> {
   progress = Math.max(0f, s.step(0, dt) / 100f);
   fill.set(progress);
   float swell = 1f + 0.05f * progress;
   pill.setScaleX(swell); pill.setScaleY(swell);
   if (progress <= 0.001f || s.settled(0)) { progress = 0; fill.set(0); Motion.stop(anim); }
  });
 }

 /** Fires the delete. Called by the hold timer, or directly by tests. */
 void complete() {
  if (fired) return;
  fired = true;
  Motion.stop(anim);
  progress = 1f; fill.set(1f);
  glyph.setImageDrawable(new Icons.Draw("check", 0xFFFFFFFF));
  label.setText(L.t("Deleted")); label.setTextColor(0xFFFFFFFF);
  setContentDescription(L.t("Deleted"));
  Ui.buzzOk(this);
  postDelayed(() -> action.run(), 250);
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }

 /** The red sweep that fills the pill from the left. */
 private static final class FillView extends FrameLayout {
  private float p; private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  FillView(MainActivity a) { super(a); setWillNotDraw(false); }
  void set(float p) { this.p = p; invalidate(); }
  @Override protected void onDraw(Canvas c) {
   if (p <= 0f) return;
   int w = getWidth(), h = getHeight();
   paint.setColor(Ui.neg);
   float rw = Math.max(h, w * p);
   c.drawRoundRect(new RectF(0, 0, rw, h), h / 2f, h / 2f, paint);
  }
 }
}
