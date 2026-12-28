/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.view.WindowManager;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** His decision, 28 Dec: screenshots are allowed by default and the block is a switch he controls, not the PIN. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ScreenshotPrefTest {
 MainActivity a;

 @Before public void start() {
  a = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics(); a.db.setPref("sample", "0");
  Lock.clear(a.db); Lock.unlocked = true;
 }

 private boolean blocked() { return (a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0; }

 @Test public void screenshotsAreAllowedByDefault() {
  Privacy.apply(a);
  assertFalse("a fresh install allows screenshots", blocked());
 }

 @Test public void aPinNoLongerBlocksScreenshotsOnItsOwn() {
  Lock.set(a.db, "4712"); Lock.unlocked = false;
  Privacy.apply(a);
  assertFalse("the PIN does not decide this any more", blocked());
 }

 @Test public void turningTheSwitchOffBlocksAndOnAllowsAgain() {
  a.db.setPref("shots", "0"); Privacy.apply(a);
  assertTrue("switched off blocks", blocked());
  a.db.setPref("shots", "1"); Privacy.apply(a);
  assertFalse("switched back on allows", blocked());
 }

 @Test public void aPhoneThatHadTheOlderBlockStaysBlocked() {
  a.db.setPref("secureScreen", "1");
  Privacy.apply(a);
  assertTrue("nothing becomes more exposed without his tap", blocked());
 }

 @Test public void theSwitchOnThePrivacyPageWritesTheSetting() {
  Privacy.open(a);
  android.view.View sw = a.getWindow().getDecorView().findViewWithTag("shots");
  assertNotNull("the switch is on the page", sw);
  assertTrue("it starts on", ((android.widget.Switch) sw).isChecked());
  ((android.widget.Switch) sw).performClick();
  assertEquals("tapping it writes the setting", "0", a.db.pref("shots", ""));
  assertTrue("and blocks at once", blocked());
 }

 @Test public void theSettingHasItsMalayalam() {
  assertNotNull(L.ML.get("Allow screenshots"));
  assertTrue(L.DUPLICATES.isEmpty());
 }
}
