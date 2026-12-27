/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.TouchDelegate;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.List;

/** Makes small tap targets reach 48dp by widening the touch area, without moving anything. */
final class TouchPad extends TouchDelegate {
 static final int MIN_DP = 48;
 private final List<TouchDelegate> parts = new ArrayList<>();

 private TouchPad(View host) { super(new Rect(), host); }

 /** Extra pixels needed on one axis to reach the minimum, split on both sides. */
 static int pad(int sizePx, int minPx) { return sizePx >= minPx ? 0 : (minPx - sizePx + 1) / 2; }

 static void ensure(View v) { v.post(() -> widen(v)); }

 static void widen(View v) {
  if (!(v.getParent() instanceof ViewGroup) || v.getWidth() == 0 || v.getHeight() == 0) return;
  ViewGroup p = (ViewGroup) v.getParent();
  int min = Ui.dp(MIN_DP), px = pad(v.getWidth(), min), py = pad(v.getHeight(), min);
  if (px == 0 && py == 0) return;
  Rect r = new Rect(); v.getHitRect(r); r.inset(-px, -py);
  TouchPad pad = p.getTouchDelegate() instanceof TouchPad ? (TouchPad) p.getTouchDelegate() : new TouchPad(p);
  pad.parts.add(new TouchDelegate(r, v));
  p.setTouchDelegate(pad);
 }

 int count() { return parts.size(); }

 @Override public boolean onTouchEvent(MotionEvent e) {
  for (TouchDelegate d : parts) if (d.onTouchEvent(e)) return true;
  return false;
 }
}
