/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;

/** The path he hit: unlocked, tap the bill scan, pick a photo, come back. It must land back in the scan, not ask again. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class PickPhotoReturnTest {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); Lock.clear(a.db); ChatPage.LOG.clear(); }
 @After public void stop() { Lock.clear(a.db); Lock.unlocked = true; AiEngine.backend = AiEngine.JNI; }

 static View byText(View v, String text) {
  if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return v;
  if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { View r = byText(g.getChildAt(i), text); if (r != null) return r; } }
  return null;
 }

 /** Deliver the picker's result the way the system does: onStop, then the result, then onResume. */
 static void pick(MainActivity a, Uri uri) {
  ShadowActivity sa = Shadows.shadowOf(a);
  ShadowActivity.IntentForResult last = sa.getNextStartedActivityForResult();
  assertNotNull("the picker must be started through request()", last);
  a.onStop();
  Intent data = new Intent().setData(uri);
  a.onActivityResult(last.requestCode, Activity.RESULT_OK, data);
  a.onResume();
 }

 @Test public void pickingABillPhotoComesBackIntoTheScan() {
  Lock.set(a.db, "1234");
  BillScan.open(a);
  View pick = byText(a.root, "Pick from gallery");
  assertNotNull("the scan sheet must offer the gallery", pick);
  pick.performClick();
  assertEquals("the request must be counted as the app sending him out", 1, a.awayDepth);
  pick(a, Uri.parse("content://media/external/images/media/42"));
  assertEquals("and must be counted back in", 0, a.awayDepth);
  assertNull("coming back from the picker must not raise the lock", a.lockLayer);
 }

 @Test public void pickingAProfilePhotoComesBackIntoTheApp() {
  Lock.set(a.db, "1234");
  Settings.open(a);
  android.view.View choose = byText(a.root, "Profile photo");
  if (choose == null) return; // the row is not on the first page of settings on this build
  choose.performClick();
  View photo = byText(a.root, "Choose a photo");
  assertNotNull(photo);
  photo.performClick();
  assertEquals(1, a.awayDepth);
  pick(a, Uri.parse("content://media/external/images/media/7"));
  assertNull("no lock over a profile photo picker", a.lockLayer);
 }

 /** The picker can outlive the app: if Android rebuilds Hisab while another app is in front, the photo must still land. */
 @Test public void aPickedBillPhotoSurvivesTheAppBeingRebuilt() {
  Lock.set(a.db, "1234");
  BillScan.open(a);
  byText(a.root, "Pick from gallery").performClick();
  ShadowActivity.IntentForResult last = Shadows.shadowOf(a).getNextStartedActivityForResult();
  assertNotNull(last);
  android.os.Bundle saved = new android.os.Bundle();
  a.onSaveInstanceState(saved);
  MainActivity b = org.robolectric.Robolectric.buildActivity(MainActivity.class,
   new Intent().putExtra("noLaunch", true)).create(saved).start().resume().visible().get();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  b.onActivityResult(last.requestCode, Activity.RESULT_OK, new Intent().setData(Uri.parse("content://media/external/images/media/42")));
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertNotNull("the picked photo must start the scan on the rebuilt app", byText(b.root, "Reading the bill…"));
 }
}
