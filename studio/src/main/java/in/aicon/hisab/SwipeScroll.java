package in.aicon.hisab;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.ScrollView;

/** A scroll view that also reports a clear sideways swipe anywhere on it. Up and down scrolling and taps on rows work as before. */
final class SwipeScroll extends ScrollView {
 /** Called with +1 for a swipe right to left (next), -1 for left to right (previous). Null means no sideways swipe. */
 java.util.function.IntConsumer onSwipe;
 private float x0, y0; private boolean sideways;
 private final int slop;

 SwipeScroll(Context c) { super(c); slop = ViewConfiguration.get(c).getScaledTouchSlop(); }

 @Override public boolean onInterceptTouchEvent(MotionEvent e) {
  if (onSwipe == null) return super.onInterceptTouchEvent(e);
  int ac = e.getActionMasked();
  if (ac == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); sideways = false; }
  else if (ac == MotionEvent.ACTION_MOVE && !sideways) {
   float dx = e.getX() - x0, dy = e.getY() - y0;
   if (Math.abs(dx) > slop * 2 && Math.abs(dx) > Math.abs(dy) * 1.5f) { sideways = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true); return true; }
  }
  return super.onInterceptTouchEvent(e) && !sideways;
 }

 @Override public boolean onTouchEvent(MotionEvent e) {
  if (onSwipe != null && !sideways) {
   int a0 = e.getActionMasked();
   if (a0 == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); }
   else if (a0 == MotionEvent.ACTION_MOVE) { float dx = e.getX() - x0, dy = e.getY() - y0; if (Math.abs(dx) > slop * 2 && Math.abs(dx) > Math.abs(dy) * 1.5f) sideways = true; }
  }
  if (onSwipe != null && sideways) {
   if (e.getActionMasked() == MotionEvent.ACTION_UP) {
    float dx = e.getX() - x0; sideways = false;
    if (dx < -Ui.dp(64)) onSwipe.accept(1); else if (dx > Ui.dp(64)) onSwipe.accept(-1);
   } else if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) sideways = false;
   return true;
  }
  return super.onTouchEvent(e);
 }
}
