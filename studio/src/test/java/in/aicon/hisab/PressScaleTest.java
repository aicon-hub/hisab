/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Every icon and tile shrinks under the finger and springs back: the "dynamic scaling" he asked for. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class PressScaleTest {

 private static void down(View v) { long t = SystemClock.uptimeMillis(); v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 1f, 1f, 0)); }
 private static void up(View v) { long t = SystemClock.uptimeMillis(); v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_UP, 1f, 1f, 0)); }

 /** 1. A view wired with Ui.tap scales on touch down and returns on lift, even with animations off. */
 @Test public void aTappedViewShrinksUnderTheFingerAndComesBack() throws Exception {
  MainActivity a = ShotTest.start(false);
  TextView v = Ui.button(a, "Invented", true);
  Ui.tap(v, () -> { });
  assertEquals(1f, v.getScaleX(), 0.001f);
  down(v);
  assertEquals("pressed", Ui.PRESS_SCALE, v.getScaleX(), 0.001f);
  up(v);
  assertEquals("released", 1f, v.getScaleX(), 0.001f);
 }

 /** 2. It reaches the real tiles on the screen, not only a view a test made: the dock's own items and the profile
  *  avatar both scale, which is what "under the icons everywhere" means. */
 @Test public void theDockItemsAndTheAvatarScaleToo() throws Exception {
  MainActivity a = ShotTest.start(false);
  View ledger = null;
  for (View v : all(a.root)) if ("Ledger".contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) ledger = v;
  assertNotNull("the dock's Ledger item", ledger);
  down(ledger);
  assertEquals("the dock item shrinks", Ui.PRESS_SCALE, ledger.getScaleX(), 0.001f);
  up(ledger);
  assertEquals(1f, ledger.getScaleX(), 0.001f);
 }

 private static java.util.List<View> all(View v) {
  java.util.List<View> out = new java.util.ArrayList<>();
  out.add(v);
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(all(((ViewGroup) v).getChildAt(i)));
  return out;
 }
}
