/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The lock screen shows one dot per digit of the set PIN, and a PIN hint never holds the PIN. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class PinLengthTest {
 @Test public void sixDigitPinShowsSixDotsAndOpensOnlyOnTheSixth() throws Exception {
  MainActivity a = ShotTest.start(false); Lock.set(a.db, "483920"); assertEquals(6, Lock.length(a.db));
  int[] tries = {0}; PinPad p = new PinPad(a, (pin, done) -> { tries[0]++; done.accept(pin.equals("483920")); }, true); p.fixed = Lock.length(a.db); p.refreshDots();
  assertEquals(6, ((LinearLayout) p.view.findViewWithTag("pinDots")).getChildCount());
  for (String k : "48392".split("")) p.press(k);
  assertEquals("no attempt before the 6th digit", 0, tries[0]);
  assertEquals(6, ((LinearLayout) p.view.findViewWithTag("pinDots")).getChildCount());
  p.press("0"); assertEquals(1, tries[0]);
 }
 @Test public void aPinSetBeforeThisBuildLearnsItsLengthOnFirstUnlock() throws Exception {
  MainActivity a = ShotTest.start(false); Lock.set(a.db, "123456"); a.db.setPref("pinLen", "");
  assertEquals(0, Lock.length(a.db)); Lock.rememberLength(a.db, "123456"); assertEquals(6, Lock.length(a.db));
 }
 @Test public void hintIsRefusedWhenItContainsThePinOrIsTooLong() throws Exception {
  MainActivity a = ShotTest.start(false); Lock.set(a.db, "483920");
  assertFalse(Lock.setHint(a.db, "483920", "it is 483920")); assertFalse(Lock.setHint(a.db, "483920", "48 39 20"));
  assertFalse(Lock.setHint(a.db, "483920", new String(new char[61]).replace('\0', 'x')));
  assertTrue(Lock.setHint(a.db, "483920", "my old shop number")); assertEquals("my old shop number", Lock.hint(a.db));
  Lock.clear(a.db); assertEquals("", Lock.hint(a.db)); assertEquals(0, Lock.length(a.db));
 }
}
