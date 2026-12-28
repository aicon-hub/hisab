/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** His ask, 28 Dec: a new lock screen, with the lock still behaving the way it did. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class LockScreenTest {
 MainActivity a;

 @Before public void start() {
  a = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics(); a.db.setPref("sample", "0");
  Lock.set(a.db, "4712"); Lock.unlocked = false;
 }

 private View on(String tag) { return a.lockLayer == null ? null : a.lockLayer.findViewWithTag(tag); }

 @Test public void theScreenHasItsNewShape() {
  a.showLock();
  assertNotNull("the wordmark is there", on("lockBrand"));
  assertEquals("Hisab", ((TextView) on("lockBrand")).getText().toString());
  assertEquals("the title says what is happening", L.t("Hisab is locked"), ((TextView) on("lockTitle")).getText().toString());
  assertEquals("one instruction under it", L.t("Enter your PIN to open your ledger"), ((TextView) on("lockSub")).getText().toString());
  assertNotNull("and the pad", on("pinPad"));
  assertNull("no keyboard field to tap", on("pinField"));
 }

 @Test public void theKeysAreBigEnoughAndTheDotsToo() {
  a.showLock();
  View key = on("pinKey5");
  assertNotNull(key);
  assertEquals("a 72dp key", Ui.dp(72), key.getLayoutParams().height);
  LinearLayout dots = (LinearLayout) on("pinDots");
  assertEquals("one dot per digit of the set PIN", 4, dots.getChildCount());
  assertEquals("an 18dp dot", Ui.dp(18), dots.getChildAt(0).getLayoutParams().width);
 }

 @Test public void aWrongPinStaysOnTheScreenWithItsMessage() {
  a.showLock();
  for (String k : new String[]{"0", "0", "0", "0"}) { if (a.lockLayer == null) break; a.lockLayer.findViewWithTag("pinKey" + k).performClick(); }
  ShotTest.settleUntil(() -> !L.t("Checking…").equals(((TextView) on("pinMsg")).getText().toString()));
  assertNotNull("the gate is still up", a.lockLayer);
  assertEquals("and says why", L.t("Wrong PIN"), ((TextView) on("pinMsg")).getText().toString());
 }

 @Test public void theRightPinStillOpensTheLedger() {
  a.showLock();
  for (String k : new String[]{"4", "7", "1", "2"}) { if (a.lockLayer == null) break; a.lockLayer.findViewWithTag("pinKey" + k).performClick(); }
  ShotTest.settleUntil(() -> a.lockLayer == null);
  assertNull("the gate is gone", a.lockLayer);
  assertTrue(Lock.unlocked);
 }

 @Test public void theHintIsOnlyShownWhenHeAsksForIt() {
  Lock.setHint(a.db, "4712", "my old shop number");
  a.showLock();
  TextView hint = (TextView) on("pinHint");
  assertNotNull(hint);
  assertEquals("it does not show the hint by itself", L.t("Show my PIN hint"), hint.getText().toString());
  hint.performClick();
  assertTrue("it shows it after a tap", hint.getText().toString().contains("my old shop number"));
 }

 @Test public void theNewScreenNeedsNoNewStrings() {
  /* Everything on it is already in the table, so nothing is left untranslated. */
  for (String s : new String[]{"Hisab is locked", "Enter your PIN to open your ledger", "Show my PIN hint", "Unlock with fingerprint"})
   assertNotNull("missing Malayalam for " + s, L.ML.get(s));
 }

 @Test public void theScreenStillFitsWithLargeText() {
  Ui.scale = 1.14f;
  try {
   a.showLock();
   View layer = a.lockLayer;
   layer.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
   layer.layout(0, 0, 1080, 2340);
   View pad = on("pinPad");
   View title = on("lockTitle");
   int padBottom = pad.getTop() + pad.getHeight();
   assertTrue("the pad ends on the screen (" + padBottom + ")", padBottom <= 2340);
   assertTrue("the title sits above the pad", title.getTop() < pad.getTop());
   assertTrue("and the pad keeps a usable width", pad.getWidth() <= PinPad.width(a));
  } finally { Ui.scale = 1f; }
 }
}
