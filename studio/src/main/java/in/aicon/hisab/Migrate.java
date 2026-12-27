/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.database.Cursor;
import java.io.*;
import net.zetetic.database.sqlcipher.SQLiteDatabase;

/** One-time move of an old plain ledger file into an encrypted one. The plain copy is kept until the encrypted file has opened once, then wiped. */
final class Migrate {
 private static final String[] TABLES = {"prefs", "account", "category", "person", "tx", "budget", "goal", "recur", "attach"};

 static boolean isPlain(File f) {
  if (!f.exists() || f.length() < 16) return false;
  try (FileInputStream in = new FileInputStream(f)) { byte[] h = new byte[16]; if (in.read(h) < 16) return false; return new String(h, "ISO-8859-1").startsWith("SQLite format 3"); } catch (IOException e) { return false; }
 }

 static File enc(File f) { return new File(f.getPath() + ".enc"); }
 static File keep(File f) { return new File(f.getPath() + ".plain"); }

 /** A crash between the two renames leaves no ledger file but the old plain copy. Put the old copy back and migrate again. */
 static void recover(File f) {
  if (f.exists() || !keep(f).exists()) return;
  if (keep(f).renameTo(f)) wipe(enc(f));
 }

 static void ifPlain(File f, String key, int version) throws Exception {
  recover(f);
  if (!isPlain(f)) return;
  exportCopy(f, key, version);
  verifyCopy(f, key);
  swapIn(f);
 }

 /** Writes the encrypted copy next to the old file. The old file is not touched. */
 static void exportCopy(File f, String key, int version) throws Exception {
  File enc = enc(f);
  wipe(enc);
  SQLiteDatabase p = SQLiteDatabase.openDatabase(f.getPath(), "", null, SQLiteDatabase.OPEN_READWRITE, null);
  try {
   p.rawExecSQL("ATTACH DATABASE '" + enc.getPath().replace("'", "''") + "' AS enc KEY \"" + key + "\"");
   p.rawExecSQL("SELECT sqlcipher_export('enc')");
   p.rawExecSQL("PRAGMA enc.user_version = " + version);
   p.rawExecSQL("DETACH DATABASE enc");
  } finally { p.close(); }
 }

 /** The encrypted copy must open with the key and hold the same number of rows in every table. */
 static void verifyCopy(File f, String key) throws Exception {
  SQLiteDatabase e = SQLiteDatabase.openDatabase(enc(f).getPath(), key.getBytes("UTF-8"), null, SQLiteDatabase.OPEN_READONLY, null);
  SQLiteDatabase q = SQLiteDatabase.openDatabase(f.getPath(), "", null, SQLiteDatabase.OPEN_READONLY, null);
  try {
   for (String t : TABLES) {
    if (!sameCounts(count(q, t), count(e, t))) throw new IOException("Encrypted copy does not match on " + t);
   }
  } finally { e.close(); q.close(); }
 }

 /** Sets the old file aside, then moves the new one in. The old copy stays as .plain until the new file has opened. */
 static void swapIn(File f) throws IOException {
  File enc = enc(f), keep = keep(f);
  wipe(keep);
  if (!f.renameTo(keep)) throw new IOException("Could not set the old file aside");
  /* Every side file, on both names: a leftover journal or WAL beside a plain ledger holds pages of it in the clear. */
  sideFiles(f); sideFiles(keep);
  if (!enc.renameTo(f)) { keep.renameTo(f); throw new IOException("Could not move the encrypted file in place"); }
 }

 /** count() returns -1 when the query itself failed. Two failures used to compare equal, which declared a broken copy
  *  good and then wiped the only plaintext ledger: a failed count is a failed copy. */
 static boolean sameCounts(long plain, long encrypted) { return plain >= 0 && encrypted >= 0 && plain == encrypted; }

 private static long count(SQLiteDatabase d, String t) {
  try (Cursor c = d.rawQuery("SELECT COUNT(*) FROM " + t, new String[0])) { c.moveToFirst(); return c.getLong(0); }
  catch (RuntimeException x) { return -1; }
 }

 /** Called after the encrypted file opened and answered a query. Wipes the old plain copy. */
 static void finishCleanup(Context c, File f) { File keep = new File(f.getPath() + ".plain"); if (keep.exists()) { sideFiles(keep); wipe(keep); } }

 /** Deletes the journal, WAL and shared-memory files that sit beside a database file. */
 static void sideFiles(File f) { for (String s : new String[]{"-journal", "-wal", "-shm"}) { File x = new File(f.getPath() + s); if (x.exists()) x.delete(); } }

 /** Best effort, and described as such: the overwrite goes through the file system, so on flash storage the original
  *  blocks may still hold the old pages. What this guarantees is that the file is gone from the app's directory, and
  *  the privacy page says that in the user's words rather than claiming a secure erase. */
 static void wipe(File f) {
  if (!f.exists()) return;
  try (RandomAccessFile r = new RandomAccessFile(f, "rw")) { byte[] z = new byte[8192]; for (long n = r.length(), i = 0; i < n; i += z.length) r.write(z, 0, (int) Math.min(z.length, n - i)); } catch (IOException ignored) { }
  f.delete();
}
}
