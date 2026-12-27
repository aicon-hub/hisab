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
import android.widget.TextView;

/**
 * Slide to Confirm: a smoked-glass track with a puck. Dragging the puck right
 * fills the track with the accent colour and bends the label away; releasing
 * past the edge confirms. Released early, the puck springs home. The puck and
 * its wake merge with the track fill through the gooey SDF, like the
 * reference slide-to-pay. performClick confirms, for TalkBack and tests.
 */
final class SlideConfirm extends FrameLayout {
 interface Action { void run(); }

 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final TextView label; private final ImageView arrow;
 private final Action action;
 private float puckX = -1; // px from the left edge of the track
 private float fill;
 private boolean dragging, confirmed;
 private ValueAnimator anim;
 private String text = "Slide to confirm";

 SlideConfirm(MainActivity a, String text, Action action) {
  super(a); this.action = action; this.text = text;
  setWillNotDraw(false);
  label = Ui.text(a, text, 14, Ui.ink, true);
  addView(label, new LayoutParams(-2, -2, Gravity.CENTER));
  arrow = Ui.icon(a, "right", 22, Ui.onAccent);
  addView(arrow, new LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
  setClipChildren(false); setClipToPadding(false);
  setContentDescription(L.t("Confirm") + ". " + L.t(text));
  setTag("slideConfirm");
  setClickable(true);
  setAccessibilityDelegate(Ui.SPEAK);
 }

 /** TalkBack and tests: a plain click confirms, no drag needed. */
 @Override public boolean performClick() {
  super.performClick();
  confirm();
  return true;
 }

 private float trackW() { return getWidth() - getPaddingLeft() - getPaddingRight(); }
 private float puckR() { return (getHeight() - Ui.dp(8)) / 2f; }
 private float minX() { return getPaddingLeft() + Ui.dp(4) + puckR(); }
 private float maxX() { return getPaddingLeft() + trackW() - Ui.dp(4) - puckR(); }

 @Override public boolean onTouchEvent(MotionEvent e) {
  if (confirmed) return true;
  float x = e.getX();
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN:
    if (puckX < 0) puckX = minX();
    if (Math.abs(x - puckX) < puckR() * 2.2f) { dragging = true; Motion.stop(anim); Ui.buzzTick(this); return true; }
    return super.onTouchEvent(e);
   case MotionEvent.ACTION_MOVE:
    if (!dragging) return true;
    puckX = Math.max(minX(), Math.min(maxX(), x));
    fill = (puckX - minX()) / Math.max(1f, maxX() - minX());
    label.setAlpha(1f - fill * 1.2f);
    if (fill > 0.85f) label.setText(L.t("Release to confirm")); else label.setText(L.t(text));
    positionArrow(); invalidate();
    return true;
   case MotionEvent.ACTION_UP:
   case MotionEvent.ACTION_CANCEL:
    if (!dragging) return super.onTouchEvent(e);
    dragging = false;
    if (fill >= 0.85f) { confirm(); return true; }
    springBack();
    return true;
  }
  return super.onTouchEvent(e);
 }

 private void springBack() {
  if (!Ui.motion(this)) { puckX = minX(); fill = 0; label.setAlpha(1f); label.setText(L.t(text)); positionArrow(); invalidate(); return; }
  final Motion.Spring s = new Motion.Spring(170, 13); s.snap(puckX);
  anim = Motion.loop(this, (f, dt) -> {
   puckX = s.step(minX(), dt);
   fill = Math.max(0f, (puckX - minX()) / Math.max(1f, maxX() - minX()));
   label.setAlpha(1f - fill * 1.2f); label.setText(L.t(text));
   positionArrow(); invalidate();
   if (s.settled(minX())) { puckX = minX(); fill = 0; label.setAlpha(1f); positionArrow(); invalidate(); Motion.stop(anim); }
  });
 }

 /** Runs the confirm, from a full drag or a click. */
 void confirm() {
  if (confirmed) return;
  confirmed = true;
  arrow.setImageDrawable(new Icons.Draw("check", Ui.onAccent));
  Ui.buzzOk(this);
  Motion.stop(anim);
  fill = 1f; label.setAlpha(0f);
  if (!Ui.motion(this)) { invalidate(); action.run(); return; }
  final Motion.Spring s = new Motion.Spring(150, 12); s.snap(puckX < 0 ? minX() : puckX);
  anim = Motion.loop(this, (f, dt) -> {
   puckX = s.step(maxX(), dt);
   positionArrow(); invalidate();
   if (s.settled(maxX())) { Motion.stop(anim); action.run(); }
  });
 }

 private void positionArrow() {
  float px = puckX < 0 ? minX() : puckX;
  arrow.setTranslationX(px - getWidth() / 2f);
  arrow.setTranslationY(0);
 }

 @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); puckX = minX(); positionArrow(); }

 @Override protected void onDraw(Canvas c) {
  int w = getWidth(), h = getHeight();
  float l = getPaddingLeft(), t = getPaddingTop(), r = l + trackW(), b = h - getPaddingBottom();
  // glass track
  Ui.shadeRect(c, l, t, r, b, (b - t) / 2f);
  float px = puckX < 0 ? minX() : puckX;
  float cy = (t + b) / 2f, pr = puckR();
  // accent fill up to the puck, merged with the puck circle through smin
  if (fill > 0.01f) {
   paint.setColor(Ui.accent);
   float fr = Math.max(px, l + (b - t) / 2f);
   c.save();
   c.clipRect(l, t, r, b);
   c.drawRoundRect(new RectF(l, t, fr, b), (b - t) / 2f, (b - t) / 2f, paint);
   // liquid bulge: the fill swells toward the puck as it nears the end
   float swell = (float) Math.sin(fill * Math.PI) * Ui.dp(3);
   c.drawCircle(px, cy, pr + swell, paint);
   c.restore();
  }
  // puck
  paint.setColor(confirmed ? Ui.pos : (Ui.dark ? Ui.accent : Ui.ink));
  c.drawCircle(px, cy, pr, paint);
  paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(1, Ui.dp(1))); paint.setColor(Ui.edge());
  c.drawCircle(px, cy, pr, paint);
  paint.setStyle(Paint.Style.FILL);
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }
}
