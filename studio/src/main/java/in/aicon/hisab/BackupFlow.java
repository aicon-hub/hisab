/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.net.Uri;
import java.io.*;
import java.util.Arrays;

/** The screens' side of an encrypted local backup: write it, or check it, show what it holds and restore it. Heavy work runs on a worker thread. */
final class BackupFlow {
 private BackupFlow() {}

 static void run(MainActivity a, boolean exporting, Uri uri, char[] secret) {
  a.toast(exporting ? "Encrypting backup..." : "Checking backup...", null);
  new Thread(() -> {
   try { if (exporting) export(a, uri, secret); else verify(a, uri, secret); }
   catch (Exception e) { CrashLog.note(a, exporting ? "Backup.export" : "Backup.verify", e); a.runOnUiThread(() -> a.alert(exporting ? "Backup could not be saved" : why(e, "Wrong password or damaged backup. Nothing changed"))); wipe(secret); }
   finally { if (exporting) wipe(secret); }
  }, "hisab-backup").start();
 }

 private static void wipe(char[] s) { Arrays.fill(s, '\0'); }

 /** The backup's own explanation when it has one for the user, otherwise the screen's general text. */
 private static String why(Exception e, String fallback) {
  String m = e.getMessage();
  return m != null && m.startsWith("This backup was made by an older version") ? m : fallback;
 }

 private static void export(MainActivity a, Uri uri, char[] secret) throws Exception {
  try (OutputStream out = a.getContentResolver().openOutputStream(uri, "wt")) {
   if (out == null) throw new IOException("No file");
   Backup.exportEncrypted(a.db, secret, out);
  }
  a.db.setPref("lastBackupAt", "" + System.currentTimeMillis());
  a.runOnUiThread(() -> a.toast("Encrypted backup saved", null));
 }

 private static void verify(MainActivity a, Uri uri, char[] secret) throws Exception {
  Backup.CountIn raw = new Backup.CountIn(a.getContentResolver().openInputStream(uri));
  Backup.Preview p;
  try (InputStream in = raw) { p = Backup.preview(Backup.openEncrypted(in, secret)); }
  p.fileBytes = raw.n;
  final String body = L.t("Password and file verified. Your current entries, people and settings will be replaced. SMS and reminders will be turned off.") + "\n\n" + describe(p) + "\n\n" + L.t("A safety copy is kept for 24 hours, so you can undo this.");
  a.runOnUiThread(() -> Sheets.confirm(a, "Replace local data?", body, "Restore", () -> Undo.run(a, "restore", () -> restore(a, uri, secret))));
 }

 /** Lines for the preview: entries, date range, people, accounts and file size. */
 static String describe(Backup.Preview p) {
  StringBuilder b = new StringBuilder(L.t("Entries") + ": " + p.entries);
  if (!p.first.isEmpty()) b.append("\n").append(L.t("From")).append(": ").append(Fmt.shortDate(p.first)).append("\n").append(L.t("To")).append(": ").append(Fmt.shortDate(p.last));
  b.append("\n").append(L.t("People")).append(": ").append(p.people).append("\n").append(L.t("Accounts")).append(": ").append(p.accounts);
  return b.append("\n").append(L.t("Size")).append(": ").append(size(p.fileBytes)).toString();
 }

 static String size(long bytes) { return bytes >= 1048576 ? String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0) : Math.max(1, bytes / 1024) + " KB"; }

 private static void restore(MainActivity a, Uri uri, char[] secret) {
  new Thread(() -> {
   try (InputStream in = a.getContentResolver().openInputStream(uri)) {
    Backup.restore(a.db, Backup.openEncrypted(in, secret), true);
    a.runOnUiThread(() -> { a.closeAll(); a.applyTheme(); a.build(); Reminders.schedule(a, a.db); Undo.offer(a, "Backup restored"); });
   } catch (Exception e) { CrashLog.note(a, "Backup.restore", e); a.runOnUiThread(() -> a.alert(why(e, "Invalid backup. Your data was not changed"))); }
   finally { wipe(secret); }
  }, "hisab-restore").start();
 }
}
