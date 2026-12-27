/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.ScrollView;

/**
 * A scroll view that also reports a clear sideways swipe anywhere on it, even when the swipe starts on a tappable row.
 * It watches every touch before the children see it, so a child that asks its parent not to intercept cannot block the swipe.
 * Up and down scrolling and taps on rows work as before.
 */
final class SwipeScroll extends ScrollView {
 /** Called with +1 for a swipe right to left (next), -1 for left to right (previous). Null means no sideways swipe. */
 java.util.function.IntConsumer onSwipe;
 /** A view inside the page that gets its own swipe meaning, such as a tab strip. A swipe that starts on it goes to zoneSwipe instead. */
 android.view.View zone; java.util.function.IntConsumer zoneSwipe;
 private float x0, y0; private boolean tracking, sideways, inZone;
 private final int slop;

 SwipeScroll(Context c) { super(c); slop = ViewConfiguration.get(c).getScaledTouchSlop(); }

 @Override public boolean dispatchTouchEvent(MotionEvent e) {
  if (onSwipe == null) return super.dispatchTouchEvent(e);
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN: x0 = e.getX(); y0 = e.getY(); tracking = true; sideways = false; inZone = startsInZone(e); break;
   case MotionEvent.ACTION_MOVE: if (tracking && !sideways && isSideways(e)) { sideways = true; cancelChildren(e); } break;
   case MotionEvent.ACTION_UP: if (sideways) { finish(e.getX() - x0); sideways = tracking = false; return true; } tracking = false; break;
   case MotionEvent.ACTION_CANCEL: tracking = sideways = false; break;
   default: break;
  }
  return sideways || super.dispatchTouchEvent(e);
 }

 private boolean isSideways(MotionEvent e) {
  float dx = e.getX() - x0, dy = e.getY() - y0;
  return Math.abs(dx) > slop * 2 && Math.abs(dx) > Math.abs(dy) * 1.5f;
 }

 /** Tells the row under the finger that the touch is over, so it does not also count as a tap or a scroll. */
 private void cancelChildren(MotionEvent e) {
  MotionEvent c = MotionEvent.obtain(e); c.setAction(MotionEvent.ACTION_CANCEL);
  super.dispatchTouchEvent(c); c.recycle();
  if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
 }

 private boolean startsInZone(MotionEvent e) {
  if (zone == null || zoneSwipe == null || zone.getWidth() == 0) return false;
  android.graphics.Rect r = new android.graphics.Rect(); zone.getDrawingRect(r); offsetDescendantRectToMyCoords(zone, r);
  return r.contains((int) e.getX(), (int) e.getY() + getScrollY());
 }

 private void finish(float dx) {
  java.util.function.IntConsumer to = inZone ? zoneSwipe : onSwipe;
  if (dx < -Ui.dp(64)) to.accept(1); else if (dx > Ui.dp(64)) to.accept(-1);
 }
}
