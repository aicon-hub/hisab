/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;

import static org.junit.Assert.*;

/** Backgrounds: slot names, the shipped set, and the out-of-the-box choice. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class BgTest {

 @Test public void slotsRoundTrip() {
  assertEquals("bg01", Bg.slot(0));
  assertEquals("bg22", Bg.slot(21));
  assertEquals(0, Bg.index("bg01"));
  assertEquals(21, Bg.index("bg22"));
  assertEquals(-1, Bg.index("bg00"));
  assertEquals(-1, Bg.index("bg23"));
  assertEquals(-1, Bg.index("nope"));
  assertEquals(-1, Bg.index(null));
  assertEquals("", Bg.name("nope"));
 }

 @Test public void everySlotHasAName() {
  for (int i = 0; i < Bg.COUNT; i++) {
   String n = Bg.name(Bg.slot(i));
   assertFalse("slot " + i + " has no name", n.isEmpty());
  }
  assertEquals("Dune Horizon", Bg.name("bg20"));
  assertEquals("Sand Ripple", Bg.name("bg22"));
 }

 /** All 22 images ship in the APK as assets, 720x1560 WebP, and none of them is missing. */
 @Test public void allTwentyTwoImagesShip() {
  int total = 0;
  for (int i = 0; i < Bg.COUNT; i++) {
   File f = new File("src/main/assets/bg/" + Bg.slot(i) + ".webp");
   assertTrue("missing " + f, f.isFile());
   assertTrue("suspiciously small " + f, f.length() > 1024);
   total += f.length();
  }
  assertTrue("the whole set stays under 2 MB, was " + total, total < 2 * 1024 * 1024);
 }

 /** The default is plain: no wallpaper at all on a fresh install. Images are opt-in. */
 @Test public void defaultBackgroundIsPlain() {
  Store db = new Store(org.robolectric.RuntimeEnvironment.getApplication());
  db.setPref("bg", "");
  assertEquals("a fresh install must be plain", Bg.DEFAULT, Bg.current(db));
  assertTrue(Bg.isDefault(db));
  db.setPref("bg", "bg03");
  assertEquals("picking a slot is what puts an image up", "bg03", Bg.current(db));
 }

 @Test public void defaultAndPhotoAreNotSlots() {
  assertEquals(-1, Bg.index(Bg.DEFAULT));
  assertEquals(-1, Bg.index(Bg.PHOTO));
  assertEquals("bg01", Bg.slot(0));
 }
}
