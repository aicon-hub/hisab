/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** H-23: the PIN check runs off the drawing thread, the pad says it is working, and the lock still behaves. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class PinOffThreadTest {
 MainActivity a;

 @Before public void start() {
  a = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics(); a.db.setPref("sample", "0");
  Lock.set(a.db, "4712"); Lock.unlocked = false;
 }

 private static String msg(MainActivity x) { return ((TextView) x.lockLayer.findViewWithTag("pinMsg")).getText().toString(); }
 private static int dots(MainActivity x) { return ((LinearLayout) x.lockLayer.findViewWithTag("pinDots")).getChildCount(); }
 private static boolean checking(MainActivity x) { return x.lockLayer != null && msg(x).equals(L.t("Checking…")); }

 /** The hash cost is what makes a 4-digit PIN slow to guess through the pad, so it must not be traded away. */
 @Test public void theHashCostIsUnchanged() { assertEquals(120000, Lock.ROUNDS); }

 @Test public void theCheckIsNotDoneOnTheDrawingThread() {
  a.showLock();
  for (String k : new String[]{"0", "0", "0", "0"}) a.lockLayer.findViewWithTag("pinKey" + k).performClick();
  /* The tap has returned and the gate is still up: the answer is not computed on the thread that draws the pad. */
  assertNotNull("the gate is still up right after the last tap", a.lockLayer);
  assertEquals("the pad says it is working", L.t("Checking…"), msg(a));

  int before = dots(a);
  a.lockLayer.findViewWithTag("pinKey5").performClick();
  assertEquals("a tap while the check runs is not taken", before, dots(a));

  ShotTest.settleUntil(() -> !checking(a));
  assertEquals("a wrong PIN still says so", L.t("Wrong PIN"), msg(a));
  assertNotNull("and the gate stays up", a.lockLayer);
  assertEquals("with the digits cleared", 4, dots(a));
 }

 @Test public void theAnswerComesBackOnTheDrawingThread() {
  final String[] thread = new String[1]; final boolean[] onMain = {false}; final boolean[] right = {false};
  Lock.verifyAsync(a.db, "4712", ok -> {
   thread[0] = Thread.currentThread().getName();
   onMain[0] = android.os.Looper.myLooper() == android.os.Looper.getMainLooper();
   right[0] = ok;
  });
  ShotTest.settleUntil(() -> thread[0] != null);
  assertTrue("the answer comes back on the drawing thread", onMain[0]);
  assertTrue("and not on the worker (" + thread[0] + ")", !thread[0].equals("pin-check"));
  assertTrue("and it is the right answer", right[0]);
 }

 @Test public void theRightPinStillOpensTheLedger() {
  a.showLock();
  for (String k : new String[]{"4", "7", "1", "2"}) { if (a.lockLayer == null) break; a.lockLayer.findViewWithTag("pinKey" + k).performClick(); }
  ShotTest.settleUntil(() -> a.lockLayer == null);
  assertNull("the gate is gone", a.lockLayer);
  assertTrue("and the ledger is open", Lock.unlocked);
 }
}
