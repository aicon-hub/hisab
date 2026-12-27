/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.security.MessageDigest;
import java.security.SecureRandom;

/** Optional PIN lock. Only a salted SHA-256 hash is stored, never the PIN. The unlocked state lives in this process, so a fresh app start asks again. */
final class Lock {
 private Lock() {}
 /** True while this process has passed the PIN screen. Not persisted. */
 static boolean unlocked;

 static boolean enabled(Store db) { return !db.pref("pinHash", "").isEmpty(); }

 static String hash(String salt, String pin) {
  try {
   javax.crypto.SecretKeyFactory f = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
   byte[] d = f.generateSecret(new javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt.getBytes("UTF-8"), ROUNDS, 256)).getEncoded();
   StringBuilder b = new StringBuilder("p2:");
   for (byte x : d) b.append(String.format("%02x", x & 0xff));
   return b.toString();
  } catch (Exception e) { return ""; }
 }
 static final int ROUNDS = 120000;
 /** The old one-round check, kept only so a PIN set before 1.0.36 still opens once and is then upgraded. */
 static String legacyHash(String salt, String pin) {
  try {
   MessageDigest md = MessageDigest.getInstance("SHA-256");
   byte[] d = md.digest((salt + ":" + pin).getBytes("UTF-8"));
   StringBuilder b = new StringBuilder();
   for (byte x : d) b.append(String.format("%02x", x & 0xff));
   return b.toString();
  } catch (Exception e) { return ""; }
 }
 /** Milliseconds left in the wrong-PIN pause, set by the last verify. 0 when not paused. */
 static long lastWaitMs;
 /** After 5 wrong tries in a row: 30 s, then 1, 2, 4, 8 minutes, then 15 minutes each time. Resets on a right PIN. */
 static long waitMs(Store db) { return waitMs(db, System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime()); }
 /** Time left in the pause. It runs on the phone's elapsed timer, so moving the clock does not shorten it. A reboot or a clock change starts the full pause again. */
 static long waitMs(Store db, long wall, long elapsed) {
  String[] p = db.pref("pinPause", "").split("\\|");
  long pause, w0, e0;
  try { pause = Long.parseLong(p[0]); w0 = Long.parseLong(p[1]); e0 = Long.parseLong(p[2]); } catch (RuntimeException e) { return 0; }
  long ran = elapsed - e0;
  if (ran < 0 || Math.abs((wall - w0) - ran) > 60000) { startPause(db, pause, wall, elapsed); return pause; }
  return Math.max(0, pause - ran);
 }
 static void startPause(Store db, long pauseMs, long wall, long elapsed) { db.setPref("pinPause", pauseMs + "|" + wall + "|" + elapsed); }
 static long pauseFor(int fails) { if (fails < 5) return 0; long s = 30L << Math.min(5, fails - 5); return Math.min(s, 900) * 1000L; }

 static String newSalt() {
  byte[] s = new byte[16]; new SecureRandom().nextBytes(s);
  StringBuilder b = new StringBuilder(); for (byte x : s) b.append(String.format("%02x", x & 0xff));
  return b.toString();
 }

 /** 4 to 8 digits. */
 static boolean valid(String pin) { return pin != null && pin.matches("[0-9]{4,8}"); }

 /** Number of digits in the set PIN, or 0 when not known yet (a PIN set before 1.0.45 until its next unlock). */
 static int length(Store db) { try { int n = Integer.parseInt(db.pref("pinLen", "0")); return n >= 4 && n <= 8 ? n : 0; } catch (NumberFormatException e) { return 0; } }
 static void rememberLength(Store db, String pin) { if (length(db) == 0 && valid(pin)) db.setPref("pinLen", "" + pin.length()); }
 static String hint(Store db) { return db.pref("pinHint", ""); }
 /** The hint is plain text the user typed, kept in the encrypted database. It is refused when it contains the PIN. */
 static boolean setHint(Store db, String pin, String hint) {
  String h = hint == null ? "" : hint.trim();
  if (h.length() > 60 || (!h.isEmpty() && h.replace(" ", "").contains(pin))) return false;
  db.setPref("pinHint", h); return true;
 }
 static void set(Store db, String pin) {
  String salt = newSalt();
  db.setPref("pinSalt", salt); db.setPref("pinHash", hash(salt, pin)); db.setPref("pinLen", "" + pin.length());
  unlocked = true;
 }

 /** PIN checks run on this one worker: PBKDF2 is 120,000 rounds and must never sit on the thread that draws the pad.
  *  The cost itself is unchanged, so the PIN is no easier to guess. */
 private static final java.util.concurrent.ExecutorService WORK =
  java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "pin-check"); t.setDaemon(true); return t; });

 /** Checks the PIN off the drawing thread and hands the answer back on it. */
 static void verifyAsync(Store db, String pin, java.util.function.Consumer<Boolean> done) {
  final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
  WORK.execute(() -> { final boolean ok = verify(db, pin); main.post(() -> done.accept(ok)); });
 }

 static boolean verify(Store db, String pin) {
  lastWaitMs = 0;
  if (!enabled(db)) return false;
  long w = waitMs(db); if (w > 0) { lastWaitMs = w; return false; }
  String salt = db.pref("pinSalt", ""), stored = db.pref("pinHash", "");
  boolean ok = valid(pin) && same(stored.startsWith("p2:") ? hash(salt, pin) : legacyHash(salt, pin), stored);
  if (ok) { db.setPref("pinFails", "0"); db.setPref("pinPause", ""); if (!stored.startsWith("p2:")) db.setPref("pinHash", hash(salt, pin)); return true; }
  int f; try { f = Integer.parseInt(db.pref("pinFails", "0")) + 1; } catch (Exception e) { f = 1; }
  db.setPref("pinFails", "" + f); long p = pauseFor(f);
  if (p > 0) { startPause(db, p, System.currentTimeMillis(), android.os.SystemClock.elapsedRealtime()); lastWaitMs = p; }
  return false;
 }

 /** Compares two hash strings in constant time. */
 static boolean same(String a, String b) {
  try { return MessageDigest.isEqual(a.getBytes("UTF-8"), b.getBytes("UTF-8")); } catch (java.io.UnsupportedEncodingException e) { return false; }
 }

 static boolean bio(Store db) { return db.flag("bioUnlock", false); }

 static void setBio(Store db, boolean on) { db.setPref("bioUnlock", on ? "1" : "0"); }

 static void clear(Store db) {
  db.setPref("pinHash", ""); db.setPref("pinSalt", ""); db.setPref("pinLen", ""); db.setPref("pinHint", ""); db.setPref("pinFails", "0"); db.setPref("pinPause", "");
  unlocked = true;
 }
 /** True when the phone itself has a PIN, pattern, password or fingerprint screen lock. */
 static boolean phoneLockSet(android.content.Context c) {
  android.app.KeyguardManager km = (android.app.KeyguardManager) c.getSystemService(android.content.Context.KEYGUARD_SERVICE);
  return km != null && km.isDeviceSecure();
 }
 /** The phone's own "confirm your screen lock" screen. Hisab never sees the phone PIN. */
 static android.content.Intent phoneLockIntent(android.content.Context c) {
  android.app.KeyguardManager km = (android.app.KeyguardManager) c.getSystemService(android.content.Context.KEYGUARD_SERVICE);
  return km == null || !km.isDeviceSecure() ? null : km.createConfirmDeviceCredentialIntent("Hisab", "Confirm your phone lock to reset Hisab's app lock");
 }
}
