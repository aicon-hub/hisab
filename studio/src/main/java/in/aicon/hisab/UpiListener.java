/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Receives alerts only after the user gives Notification access and switches UPI alerts on.
 * An alert from an app that is not allowed is dropped on the first line, before its title or text is read.
 */
public final class UpiListener extends NotificationListenerService {
 @Override public void onNotificationPosted(StatusBarNotification sbn) {
  if (sbn == null) return;
  final String pkg = sbn.getPackageName();
  if (pkg == null || pkg.equals(getPackageName()) || !UpiNotif.gateOpen(this, pkg)) return;
  Notification n = sbn.getNotification();
  if (n == null || (n.flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_ONGOING_EVENT)) != 0) return;
  Bundle x = n.extras; if (x == null) return;
  final String title = str(x.getCharSequence(Notification.EXTRA_TITLE));
  CharSequence big = x.getCharSequence(Notification.EXTRA_BIG_TEXT);
  final String text = str(big != null ? big : x.getCharSequence(Notification.EXTRA_TEXT));
  final long when = sbn.getPostTime();
  final android.content.Context c = getApplicationContext();
  new Thread(() -> {
   Store db = new Store(c);
   try { UpiNotif.notifyOut(c, db, UpiNotif.handle(db, pkg, title, text, when)); }
   catch (Throwable t) { CrashLog.note(c, "UpiListener", t); }
   finally { db.close(); }
  }, "hisab-upi").start();
 }
 private static String str(CharSequence s) { return s == null ? "" : s.toString(); }
}
