/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Liquid Copy: a smoked-glass pill that melts into a "Copied" state when
 * tapped. A small blob detaches from the pill and floats away, then the pill
 * springs back to its first label. The copy action runs on the tap itself.
 */
final class LiquidCopy extends FrameLayout {
 private final MainActivity a;
 private final FrameLayout pill; private final ImageView glyph; private final TextView label;
 private final String icon, text, doneText;
 private final Runnable action;
 private final GooView goo;
 private ValueAnimator anim;
 private boolean done;
 private float progress; // 0 idle, 1 done state

 LiquidCopy(MainActivity a, String icon, String text, String doneText, Runnable action) {
  super(a); this.a = a; this.icon = icon; this.text = text; this.doneText = doneText; this.action = action;
  goo = new GooView(a); addView(goo, new LayoutParams(-1, -1));
  pill = new FrameLayout(a);
  pill.setBackground(Ui.capsule(26));
  android.widget.LinearLayout row = new android.widget.LinearLayout(a); row.setOrientation(android.widget.LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER);
  glyph = Ui.icon(a, icon, 20, Ui.ink); row.addView(glyph);
  label = Ui.text(a, text, 14, Ui.ink, true); label.setPadding(Ui.dp(8), 0, 0, 0); row.addView(label);
  pill.addView(row, new LayoutParams(-2, -2, Gravity.CENTER));
  addView(pill, new LayoutParams(-2, -2, Gravity.CENTER));
  setClipChildren(false); setClipToPadding(false);
  setContentDescription(L.t(text));
  setTag("liquidCopy");
  Ui.tap(this, this::go);
 }

 /** The tap: run the copy and play the morph. */
 void go() {
  action.run();
  Ui.buzzOk(this);
  if (!Ui.motion(this)) { flash(); return; }
  if (done) return;
  done = true;
  glyph.setImageDrawable(new Icons.Draw("check", Ui.ink));
  label.setText(L.t(doneText));
  setContentDescription(L.t(doneText));
  Motion.stop(anim);
  final Motion.Spring s = new Motion.Spring(180, 14); s.snap(0);
  anim = Motion.loop(this, (f, dt) -> {
   progress = s.step(1f, dt);
   pill.setScaleX(1f + 0.06f * (float) Math.sin(progress * Math.PI));
   pill.setScaleY(1f - 0.05f * (float) Math.sin(progress * Math.PI));
   goo.blob(f, progress);
   if (s.settled(1f)) { Motion.stop(anim); postDelayed(this::reset, 1400); }
  });
 }

 /** Reduce motion: swap the words without animation. */
 private void flash() {
  glyph.setImageDrawable(new Icons.Draw("check", Ui.ink));
  label.setText(L.t(doneText)); setContentDescription(L.t(doneText));
  postDelayed(this::reset, 1400);
 }

 private void reset() {
  done = false; progress = 0;
  glyph.setImageDrawable(new Icons.Draw(icon, Ui.ink));
  label.setText(L.t(text)); setContentDescription(L.t(text));
  pill.setScaleX(1f); pill.setScaleY(1f); goo.clear();
 }

 @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); Motion.stop(anim); }

 /** Draws the blob that detaches from the pill and floats up. */
 private static final class GooView extends FrameLayout {
  private final Ui.Blobs g = new Ui.Blobs();
  private float p = -1f; private int seed;
  GooView(MainActivity a) { super(a); setWillNotDraw(false); setClipChildren(false); setClipToPadding(false); }
  void blob(int f, float progress) { seed = f; p = progress; invalidate(); }
  void clear() { p = -1f; invalidate(); }
  @Override protected void onDraw(Canvas c) {
   if (p < 0f) return;
   int w = getWidth(), h = getHeight(); if (w == 0 || h == 0) return;
   float rise = (float) Math.sin(Math.min(1f, p) * Math.PI);
   g.n = 2; g.k = Ui.dp(14);
   g.x[0] = w / 2f; g.y[0] = h / 2f; g.r[0] = Ui.dp(20);
   g.x[1] = w / 2f + (float) Math.sin(seed * 0.09f) * Ui.dp(6); g.y[1] = h / 2f - rise * Ui.dp(30); g.r[1] = Ui.dp(9) * (1f - 0.6f * p);
   g.draw(c, w, h);
  }
 }
}
