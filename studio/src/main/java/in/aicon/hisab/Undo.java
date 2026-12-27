/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import java.io.*;
import java.security.MessageDigest;

/** A safety copy taken just before an import, a clear or a restore. Encrypted with the phone-held key, kept 24 hours, then deleted. One copy at a time: the newest. */
final class Undo {
 private Undo() {}
 static final long KEEP_MS = 24L * 60 * 60 * 1000;
 private static final byte[] HEADER = {'H','I','S','U','N','1',0,1};

 static File file(Context c) { return new File(new File(c.getFilesDir(), "undo"), "before" + Profiles.suffix(c) + ".snap"); }
 private static android.content.SharedPreferences meta(Context c) { return c.getSharedPreferences("hisab_undo" + Profiles.suffix(c), Context.MODE_PRIVATE); }
 static String why(Context c) { return meta(c).getString("why", ""); }

 private static byte[] key(Context c) throws Exception {
  return MessageDigest.getInstance("SHA-256").digest(("hisab-undo|" + SafeStore.rawKey(c)).getBytes("UTF-8"));
 }

 /** Writes the encrypted copy to a temporary file, then moves it in place, so a failed attempt never destroys the previous copy. Throws if it cannot be saved. */
 static void take(Store db, String why, long now) throws Exception {
  Context c = db.ctx; File f = file(c), tmp = new File(f.getPath() + ".tmp");
  f.getParentFile().mkdirs();
  try (OutputStream raw = new FileOutputStream(tmp)) {
   raw.write(HEADER);
   try (OutputStream enc = Chunks.encrypting(raw, key(c), HEADER)) { Backup.snapshotTo(db, enc); }
  } catch (Exception e) { tmp.delete(); throw e; }
  if (!tmp.renameTo(f)) { f.delete(); if (!tmp.renameTo(f)) { tmp.delete(); throw new IOException("Could not keep the safety copy"); } }
  meta(c).edit().putLong("at", now).putString("why", why).apply();
 }

 /** True while a copy exists and is less than 24 hours old. */
 static boolean available(Context c, long now) { return file(c).exists() && now - meta(c).getLong("at", 0) < KEEP_MS; }

 /** Deletes the copy when it is older than 24 hours. Called at start-up and before it is offered. */
 static void purgeExpired(Context c, long now) { if (file(c).exists() && !available(c, now)) discard(c); }

 static void discard(Context c) { file(c).delete(); new File(file(c).getPath() + ".tmp").delete(); meta(c).edit().clear().apply(); }

 /** Puts the data back as it was before the last change. The copy is deleted only after the restore succeeded. */
 static void apply(Store db, long now) throws Exception {
  Context c = db.ctx; if (!available(c, now)) throw new IOException("No safety copy");
  try (InputStream in = new FileInputStream(file(c))) {
   byte[] head = new byte[HEADER.length]; for (int n = 0; n < head.length; ) { int k = in.read(head, n, head.length - n); if (k < 0) throw new IOException("Damaged safety copy"); n += k; }
   if (!java.util.Arrays.equals(head, HEADER)) throw new IOException("Damaged safety copy");
   Backup.restore(db, Chunks.decrypting(in, key(c), HEADER), false);
  }
  discard(c);
 }

 /** Takes the copy on a worker thread, then runs the change on the main thread. If the copy fails, nothing is changed. */
 static void run(MainActivity a, String why, Runnable change) {
  new Thread(() -> {
   try { take(a.db, why, System.currentTimeMillis()); }
   catch (Exception e) { CrashLog.note(a, "Undo.take", e); a.runOnUiThread(() -> a.alert("Could not save a safety copy, so nothing was changed.")); return; }
   a.runOnUiThread(change);
  }, "hisab-undo-copy").start();
 }

 /** Job result: the toast text, or null when it ended without a change. */
 interface Job { String run(Busy.Handle progress) throws Exception; }

 /** Safety copy and the whole job run on a worker thread behind a plain progress card, so the screen never freezes. Writes run in one transaction and roll back on any error. */
 static void runOff(MainActivity a, String why, String title, Job job) { runOff(a, why, title, job, null); }

 /** Same, and runs after on the main thread once the screen is refreshed and the Undo is offered. */
 static void runOff(MainActivity a, String why, String title, Job job, Runnable after) {
  final Busy.Handle h = Busy.show(a, title, "Saving a safety copy first...");
  new Thread(() -> {
   String msg = null; String failed = null;
   try { take(a.db, why, System.currentTimeMillis()); }
   catch (Exception e) { CrashLog.note(a, "Undo.take", e); failed = "Could not save a safety copy, so nothing was changed."; }
   if (failed == null) {
    try { h.set("Working..."); final String[] out = new String[1]; Exception[] err = new Exception[1];
     a.db.batch(() -> { try { out[0] = job.run(h); } catch (Exception e) { err[0] = e; throw new IllegalStateException(e); } });
     msg = out[0]; }
    catch (Throwable e) { CrashLog.note(a, "Undo.runOff", e); failed = "That did not finish. Nothing was changed."; }
   }
   final String ok = msg, bad = failed;
   a.runOnUiThread(() -> { h.close(); if (bad != null) { a.alert(bad); return; } a.closeAll(); a.refresh(); if (ok != null) offer(a, ok); if (after != null) after.run(); });
  }, "hisab-job").start();
 }

 /** Offers the undo right after a change (toast) and keeps it in Settings for 24 hours. */
 static void offer(MainActivity a, String message) { a.toast(message, () -> undoNow(a)); }

 static void undoNow(MainActivity a) {
  a.toast("Putting your data back...", null);
  new Thread(() -> {
   try { apply(a.db, System.currentTimeMillis()); a.runOnUiThread(() -> { a.closeAll(); a.applyTheme(); a.build(); Reminders.schedule(a, a.db); a.toast("Undone. Your data is back as it was.", null); }); }
   catch (Exception e) { CrashLog.note(a, "Undo.apply", e); a.runOnUiThread(() -> a.alert("Could not undo. Your current data was not changed.")); }
  }, "hisab-undo").start();
 }
}
