/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.content.pm.PackageManager;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/** H1: Hisab never sends a reminder itself. It opens the messaging app and he presses send. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ReminderComposerTest {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); ChatPage.LOG.clear(); }

 @Test public void theAppNoLongerAsksToSendSms() throws Exception {
  android.content.Context c = RuntimeEnvironment.getApplication();
  String[] asked = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_PERMISSIONS).requestedPermissions;
  if (asked != null) for (String p : asked) assertFalse("SEND_SMS is still declared", "android.permission.SEND_SMS".equals(p));
 }

 @Test public void aDueReminderArrivesAsANotification() throws Exception {
  a.db.setPref("autoRemind", "1"); a.db.setPref("autoRemindChannel", "SMS");
  long p = a.db.addPerson("Ravi", "+919000000001");
  Store.Tx t = new Store.Tx(); t.kind = "lent"; t.amount = 50000; t.day = java.time.LocalDate.now().toString(); t.account = a.db.accounts().get(0).id; t.person = p; t.note = "invented"; a.db.save(t);
  assertTrue(AutoRemind.due(a.db, System.currentTimeMillis()).size() > 0);
  AutoRemind.run(a, a.db);
  ShadowNotificationManager nm = org.robolectric.Shadows.shadowOf((android.app.NotificationManager) a.getSystemService(android.content.Context.NOTIFICATION_SERVICE));
  assertEquals(1, nm.size());
 }

 @Test public void settingsSayWhenThereIsNoNumberToSendTo() throws Exception {
  a.db.setPref("autoRemind", "1");
  long p = a.db.addPerson("No Number", "");
  Store.Tx t = new Store.Tx(); t.kind = "lent"; t.amount = 50000; t.day = java.time.LocalDate.now().toString(); t.account = a.db.accounts().get(0).id; t.person = p; t.note = "invented"; a.db.save(t);
  AutoRemind.open(a); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertTrue("the screen must say a number is missing", has(a.getWindow().getDecorView(), "no number saved"));
 }

 static boolean has(android.view.View v, String text) {
  if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().contains(text)) return true;
  if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) if (has(g.getChildAt(i), text)) return true; }
  return false;
 }
}
