/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

/** Limits for automatic Google Drive uploads: a minimum gap, an optional Wi-Fi only rule and a daily cap. Manual "Back up now" is never limited. */
final class DrivePolicy {
 private DrivePolicy() {}
 static final String GO = "go", WAIT = "wait", CAP = "cap", NO_WIFI = "nowifi";
 static final int DEFAULT_GAP_MIN = 5, DEFAULT_CAP = 24;

 /** Pure decision so it can be tested without a phone. */
 static String decide(long now, long lastAt, int gapMin, int countToday, int cap, boolean wifiOnly, boolean onWifi) {
  if (countToday >= cap) return CAP;
  if (wifiOnly && !onWifi) return NO_WIFI;
  if (now - lastAt < gapMin * 60_000L) return WAIT;
  return GO;
 }

 static long waitMs(long now, long lastAt, int gapMin) { return Math.max(4000, gapMin * 60_000L - (now - lastAt)); }

 static boolean wifiOnly(Store db) { return db.flag("driveWifiOnly", false); }
 static int gapMin(Store db) { return intPref(db, "driveGapMin", DEFAULT_GAP_MIN, 1, 120); }
 static int cap(Store db) { return intPref(db, "driveDailyCap", DEFAULT_CAP, 1, 200); }
 private static int intPref(Store db, String k, int def, int lo, int hi) {
  try { return Math.max(lo, Math.min(hi, Integer.parseInt(db.pref(k, "" + def)))); } catch (NumberFormatException e) { return def; }
 }

 static String today(long now) { return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date(now)); }
 static int countToday(Store db, long now) { return db.pref("driveCountDay", "").equals(today(now)) ? intPref(db, "driveCount", 0, 0, 100000) : 0; }
 static void recordUpload(Store db, long now) {
  db.setPref("driveCount", "" + (countToday(db, now) + 1)); db.setPref("driveCountDay", today(now));
 }

 static boolean onWifi(Context c) {
  try {
   ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
   NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
   return nc != null && (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
  } catch (Exception e) { return false; }
 }

 /** The decision for an automatic upload right now. */
 static String now(Store db, long lastAt) {
  long t = System.currentTimeMillis();
  return decide(t, lastAt, gapMin(db), countToday(db, t), cap(db), wifiOnly(db), onWifi(db.ctx));
 }
}
