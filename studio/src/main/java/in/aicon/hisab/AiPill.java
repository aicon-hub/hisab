/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Home entry to Ask Hisab. A slow shimmer and a pulsing spark show that it is there. Stops when off screen. */
final class AiPill extends View {
 private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final String label, sub;
 private android.graphics.drawable.Drawable glass;
 AiPill(Context c, String label, String sub) {
  super(c); this.label = label; this.sub = sub; setContentDescription(L.t(label + ". " + sub)); setClickable(true);
  tp.setTypeface(Ui.bodyBold); tp.setTextSize(Ui.dp(15));
 }
 @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(64)); }
 @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (!android.os.Build.FINGERPRINT.contains("robolectric")) postInvalidateOnAnimation(); }
 @Override protected void onDraw(Canvas c) {
  int W = getWidth(), H = getHeight(); RectF r = new RectF(0, 0, W, H); long t = android.os.SystemClock.uptimeMillis();
  if (glass == null) glass = Ui.card(24);
  glass.setBounds(0, 0, W, H); glass.draw(c);
  int sheen = Ui.dark ? 0x14 : 0x30;
  p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Ui.dp(1.1f)); p.setColor(Ui.accent); p.setAlpha(Ui.dark ? 60 : 110); c.drawRoundRect(r, Ui.dp(24), Ui.dp(24), p); p.setAlpha(255);
  float ph = (t % 5200) / 5200f; float x = -W * 0.35f + ph * W * 1.7f;
  c.save(); Path clip = new Path(); clip.addRoundRect(r, Ui.dp(24), Ui.dp(24), Path.Direction.CW); c.clipPath(clip);
  p.setStyle(Paint.Style.FILL); p.setShader(new LinearGradient(x, 0, x + W * 0.26f, 0, new int[]{0x00FFFFFF & Ui.accent, (sheen << 24) | (0x00FFFFFF & Ui.accent), 0x00FFFFFF & Ui.accent}, null, Shader.TileMode.CLAMP));
  c.drawRect(r, p); p.setShader(null); c.restore();
  // the spark, in its own lime tile: the section's mark, the same one the answers carry
  float pulse = 0.82f + 0.18f * (float) Math.sin(t / 520.0);
  float tile = Ui.dp(36), tx = Ui.dp(14), ty = (H - tile) / 2f;
  p.setColor(Ui.accent); c.drawRoundRect(new RectF(tx, ty, tx + tile, ty + tile), Ui.dp(12), Ui.dp(12), p);
  float cx = tx + tile / 2f, cy = H / 2f, rr = Ui.dp(7.5f) * pulse;
  p.setColor(Ui.onAccent); Path star = new Path();
  star.moveTo(cx, cy - rr); star.quadTo(cx, cy, cx + rr, cy); star.quadTo(cx, cy, cx, cy + rr); star.quadTo(cx, cy, cx - rr, cy); star.quadTo(cx, cy, cx, cy - rr);
  c.drawPath(star, p); c.drawCircle(cx + rr * 1.25f, cy - rr * 1.25f, Ui.dp(1.6f) * pulse, p);
  // the tag and the chevron on the right, measured so they never crowd the text
  tp.setTypeface(Ui.bodyBold); tp.setTextSize(Ui.dp(11.5f));
  float tagW = tp.measureText("Tiny") + Ui.dp(20), tagH = Ui.dp(24);
  float chevW = Ui.dp(9);
  float tagX = W - Ui.dp(14) - chevW - Ui.dp(10) - tagW;
  p.setColor(Ui.dark ? Ui.surface2 : Ui.accent); p.setAlpha(Ui.dark ? 255 : 255);
  c.drawRoundRect(new RectF(tagX, (H - tagH) / 2f, tagX + tagW, (H + tagH) / 2f), tagH / 2f, tagH / 2f, p);
  tp.setColor(Ui.onAccent); tp.setTextSize(Ui.dp(11.5f)); c.drawText("Tiny", tagX + Ui.dp(10), H / 2f + Ui.dp(4), tp);
  p.setColor(Ui.ink); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Ui.dp(1.8f)); p.setStrokeCap(Paint.Cap.ROUND);
  float ax = W - Ui.dp(14) - chevW, ay = H / 2f;
  c.drawLine(ax, ay - Ui.dp(5), ax + chevW, ay, p); c.drawLine(ax + chevW, ay, ax, ay + Ui.dp(5), p); p.setStyle(Paint.Style.FILL);
  // the words
  tp.setTypeface(Ui.bodyBold); tp.setColor(Ui.ink); tp.setTextSize(Ui.dp(15.5f));
  c.drawText(label, tx + tile + Ui.dp(12), H / 2f - Ui.dp(2), tp);
  tp.setTypeface(Ui.body); tp.setColor(Ui.muted); tp.setTextSize(Ui.dp(11.5f));
  c.drawText(sub, tx + tile + Ui.dp(12), H / 2f + Ui.dp(15), tp);
  if (isAttachedToWindow() && isShown() && !android.os.Build.FINGERPRINT.contains("robolectric")) postInvalidateOnAnimation();
 }
}
