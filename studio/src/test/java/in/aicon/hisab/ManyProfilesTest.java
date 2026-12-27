/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.MotionEvent;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Any number of separate ledgers: names, files, data separation, Drive file names, undo copies and the avatar swipe. Invented rows only. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ManyProfilesTest {
 @Test public void fileNamesKeepTheOldOnesAndNumberTheRest() {
  assertEquals("hisab_studio.db", Profiles.dbName(0)); assertEquals("hisab_profile2.db", Profiles.dbName(1));
  assertEquals("hisab_profile3.db", Profiles.dbName(2)); assertEquals("hisab_profile10.db", Profiles.dbName(9));
  assertEquals("hisab-backup.zip", Profiles.driveFile(0)); assertEquals("hisab-backup-2.zip", Profiles.driveFile(1));
  assertEquals("hisab-backup-3.zip", Profiles.driveFile(2)); assertEquals("hisab-backup-10.zip", Profiles.driveFile(9));
  java.util.Set<String> seen = new java.util.HashSet<>();
  for (int i = 0; i < 200; i++) { assertTrue(seen.add(Profiles.dbName(i))); assertTrue(seen.add(Profiles.driveFile(i))); }
 }

 @Test public void olderBuildsWithTwoProfilesStillCountTwoAndKeepTheirActiveOne() throws Exception {
  MainActivity a = ShotTest.start(false);
  Profiles.prefs(a).edit().clear().putBoolean("has2", true).putInt("active", 1).commit();
  assertEquals(2, Profiles.count(a)); assertEquals(1, Profiles.active(a)); assertEquals("Work", Profiles.name(a, 1));
  Profiles.prefs(a).edit().clear().commit(); assertEquals(1, Profiles.count(a)); assertEquals(0, Profiles.active(a));
 }

 @Test public void fourProfilesStaySeparateAndTheFirstIsUntouched() throws Exception {
  MainActivity a = ShotTest.start(false); Profiles.prefs(a).edit().clear().commit(); a.db.wipe(); a.db.seedBasics(); a.db.addPerson("OneFriend", "");
  int first = new Store(a).people().size();
  assertEquals(1, Profiles.add(a, "Work")); new Store(a).addPerson("WorkFriend", "");
  assertEquals(2, Profiles.add(a, "  Organisation  ")); new Store(a).addPerson("OrgFriend", "");
  assertEquals(3, Profiles.add(a, null)); new Store(a).addPerson("ShopFriend", "");
  assertEquals(4, Profiles.count(a)); assertEquals(3, Profiles.active(a));
  assertEquals("Organisation", Profiles.name(a, 2)); assertEquals("Profile 4", Profiles.name(a, 3)); assertEquals("Personal", Profiles.name(a, 0));
  String[] want = {"OneFriend", "WorkFriend", "OrgFriend", "ShopFriend"};
  for (int i = 0; i < 4; i++) {
   Profiles.setActive(a, i); assertEquals(i, Profiles.active(a)); assertEquals(Profiles.dbName(i), Profiles.dbName(a));
   java.util.List<String> names = new java.util.ArrayList<>(); for (Store.Person p : new Store(a).people()) names.add(p.name);
   for (int j = 0; j < 4; j++) assertEquals("profile " + i + " sees " + want[j], i == j, names.contains(want[j]));
  }
  Profiles.setActive(a, 0); assertEquals(first, new Store(a).people().size());
  assertEquals("hisab-backup.zip", Profiles.driveFile()); Profiles.setActive(a, 3); assertEquals("hisab-backup-4.zip", Profiles.driveFile());
  Profiles.setActive(a, 7); assertEquals("a profile that does not exist is refused", 3, Profiles.active(a));
  Profiles.setActive(a, 0);
 }

 @Test public void backupOfOneProfileHasOnlyThatProfile() throws Exception {
  MainActivity a = ShotTest.start(false); Profiles.prefs(a).edit().clear().commit(); a.db.wipe(); a.db.seedBasics(); a.db.addPerson("PersonalOnly", "");
  Profiles.add(a, "Work"); new Store(a).addPerson("WorkOnly", "");
  java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(); Backup.snapshotTo(new Store(a), out);
  String work = new String(out.toByteArray(), "ISO-8859-1");
  assertTrue(work.contains("WorkOnly")); assertFalse(work.contains("PersonalOnly"));
  Profiles.setActive(a, 0); out.reset(); Backup.snapshotTo(new Store(a), out);
  String personal = new String(out.toByteArray(), "ISO-8859-1");
  assertTrue(personal.contains("PersonalOnly")); assertFalse(personal.contains("WorkOnly"));
 }

 @Test public void undoCopiesAreKeptPerProfile() throws Exception {
  MainActivity a = ShotTest.start(false); Profiles.prefs(a).edit().clear().commit();
  java.io.File zero = Undo.file(a); assertTrue(zero.getName().equals("before.snap"));
  Profiles.add(a, "Work"); java.io.File one = Undo.file(a); assertEquals("before-2.snap", one.getName());
  Profiles.add(a, "Org"); assertEquals("before-3.snap", Undo.file(a).getName());
  assertNotEquals(zero.getPath(), one.getPath());
  Profiles.setActive(a, 0);
 }

 @Test public void stepGoesRoundAtBothEnds() throws Exception {
  MainActivity a = ShotTest.start(false); Profiles.prefs(a).edit().clear().commit();
  assertEquals(0, Profiles.step(a, 1)); assertEquals(0, Profiles.step(a, -1));
  Profiles.add(a, null); Profiles.add(a, null); Profiles.setActive(a, 0);
  assertEquals(1, Profiles.step(a, 1)); assertEquals(2, Profiles.step(a, -1));
  Profiles.setActive(a, 2); assertEquals(0, Profiles.step(a, 1)); assertEquals(1, Profiles.step(a, -1));
  Profiles.setActive(a, 0);
 }

 private static void swipe(View v, float dy) {
  long t = android.os.SystemClock.uptimeMillis();
  v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 20, 100, 0));
  v.dispatchTouchEvent(MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_UP, 20, 100 + dy, 0));
 }

 @Test public void avatarOpensTheProfileListAndSwipesUpForNextAndDownForPrevious() throws Exception {
  MainActivity a = ShotTest.start(false); Profiles.prefs(a).edit().clear().commit();
  Profiles.add(a, "Work"); Profiles.add(a, "Org"); Profiles.setActive(a, 1);
  View av = HomePage.profileAvatar(a); assertEquals("profileAvatar", av.getTag());
  assertEquals("no gear badge on the picture any more", 1, ((android.widget.FrameLayout) av).getChildCount());
  assertTrue(av.getContentDescription().toString().contains("Switch profile"));
  int before = a.layers.size(); av.performClick(); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertTrue("tap opens the profile list", a.layers.size() > before);
  a.closeAll();
  swipe(av, -300); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertEquals("swipe up moves to the next profile", 2, Profiles.active(a));
  swipe(av, 300); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertEquals("swipe down moves to the previous profile", 1, Profiles.active(a));
  Profiles.setActive(a, 0);
 }

 @Test public void aSingleProfileIgnoresTheSwipeAndTapOpensTheList() throws Exception {
  MainActivity a = ShotTest.start(false); Profiles.prefs(a).edit().clear().commit();
  View av = HomePage.profileAvatar(a); swipe(av, -300); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertEquals(0, Profiles.active(a)); assertEquals(1, Profiles.count(a));
  swipe(av, 2); assertEquals("a tap is not a swipe", 0, Profiles.active(a));
  int before = a.layers.size(); av.performClick(); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertTrue("a click (accessibility) opens the profile list", a.layers.size() > before);
 }
}
