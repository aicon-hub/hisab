/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** A backup opens as a stream, so restoring a big one never needs the whole file in memory. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class RestoreStreamTest {
 static final char[] PASS = "test-only-password".toCharArray();

 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }

 private static void seed(Store db, int n) {
  java.util.List<Store.Acc> accs = db.accounts(); java.util.List<Store.Cat> cats = db.categories("expense");
  StringBuilder note = new StringBuilder(); for (int i = 0; i < 60; i++) note.append("invented note ");
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < n; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,0,'')", new Object[]{"expense", 1000L + i, String.format("2025-%02d-%02d", 1 + (i % 12), 1 + (i % 28)), accs.get(i % accs.size()).id, cats.get(i % cats.size()).id, note + " " + i});
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }

 private static long count(Store db) { try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx", null)) { c.moveToFirst(); return c.getLong(0); } }

 /** Counts the bytes actually pulled from the file, so a test can see whether the whole thing was read at once. */
 static final class Count extends FilterInputStream {
  long n; Count(InputStream in) { super(in); }
  @Override public int read() throws IOException { int b = super.read(); if (b >= 0) n++; return b; }
  @Override public int read(byte[] b, int off, int len) throws IOException { int k = super.read(b, off, len); if (k > 0) n += k; return k; }
 }

 private static byte[] readAll(InputStream in) throws IOException {
  ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
  while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
  return out.toByteArray();
 }

 /** Reads a little plaintext and checks the file itself has not been swallowed whole. */
 private static void assertStreams(byte[] encrypted) throws Exception {
  Count counter = new Count(new ByteArrayInputStream(encrypted));
  InputStream plain = Backup.openEncrypted(counter, PASS);
  byte[] head = new byte[4096]; int got = 0;
  while (got < head.length) { int k = plain.read(head, got, head.length - got); if (k < 0) break; got += k; }
  assertTrue("some plaintext must arrive", got > 0);
  assertTrue("file of " + encrypted.length + " bytes was read up to " + counter.n + " before 4 KB of plaintext", counter.n < encrypted.length / 2);
  plain.close();
 }

 /** H-02: a backup carries entries, not photos, and a restored entry keeps its id. A photo row whose entry changed
  *  under it belongs to another ledger, so it must not survive, or the restored entry opens the wrong photo. */
 @Test public void restoreDropsPhotoRowsFromAnotherLedger() throws Exception {
  Store db = fresh();
  Db d = db.getWritableDatabase();
  d.execSQL("INSERT INTO tx(id,kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(5,'expense',12345,'2026-05-04',1,0,0,'invented row',0,0,'')");
  byte[] snap = Backup.snapshot(db);

  db.wipe(); db.seedBasics();
  d.execSQL("INSERT INTO tx(id,kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(5,'expense',99999,'2026-05-04',1,0,0,'another ledger row',0,0,'')");
  File photo = photo(db, "other-ledger.att");
  db.addAttach(5, photo.getAbsolutePath());
  assertEquals("the photo row exists before the restore", 1, db.attachments(5).size());

  Backup.restore(db, snap);

  assertEquals("the other ledger's photo row must not survive", 0, db.attachments(5).size());
  assertTrue("the photo file itself is never deleted", photo.exists());
 }

 /** H-02, the case he asked for: restoring his own backup on the same phone brings back the same entry at the same
  *  id, so the receipt photo stays attached to it and the file stays on disk. */
 @Test public void restoringHisOwnBackupKeepsTheReceiptPhoto() throws Exception {
  Store db = fresh();
  Db d = db.getWritableDatabase();
  d.execSQL("INSERT INTO tx(id,kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(5,'expense',12345,'2026-05-04',1,0,0,'invented row',0,0,'')");
  File photo = photo(db, "my-receipt.att");
  db.addAttach(5, photo.getAbsolutePath());
  byte[] snap = Backup.snapshot(db);

  Backup.restore(db, snap);

  assertEquals("his own receipt photo is still attached to his entry", 1, db.attachments(5).size());
  assertEquals("and it is the same file", photo.getAbsolutePath(), db.attachments(5).get(0).path);
  assertTrue("the photo file is still on disk", photo.exists());
  assertTrue("the photo still has its bytes", photo.length() > 0);
  assertEquals("the entry came back once", 1, count(db));
 }

 private static File photo(Store db, String name) throws Exception {
  File f = new File(RuntimeEnvironment.getApplication().getCacheDir(), name);
  try (FileOutputStream out = new FileOutputStream(f)) { out.write(new byte[]{1, 2, 3, 4, 5}); }
  return f;
 }

 /** Advice only: the eight-character minimum and old backups do not change. */
 @Test public void passwordStrengthSaysWhatToAdd() {
  assertEquals("", Backup.strength(""));
  assertTrue(Backup.strength("short12").startsWith("Weak"));
  assertTrue(Backup.strength("elevenchars").startsWith("Weak"));
  assertTrue(Backup.strength("twelvecharsx").startsWith("Fair"));
  assertEquals("Strong password", Backup.strength("twelvechars1"));
  assertEquals("Strong password", Backup.strength("twelvechars!"));
 }
 @Test public void newBackupOpensAsAStream() throws Exception {
  Store db = fresh(); seed(db, 400);
  ByteArrayOutputStream file = new ByteArrayOutputStream();
  Backup.exportEncrypted(db, PASS, file);
  byte[] encrypted = file.toByteArray();
  assertTrue("backup should span several pieces: " + encrypted.length, encrypted.length > 3 * 64 * 1024);
  assertStreams(encrypted);

  Store other = fresh(); seed(other, 5);
  Backup.restore(other, Backup.openEncrypted(new ByteArrayInputStream(encrypted), PASS), true);
  assertEquals(400, count(other));
 }

 /** The older single-tag layout still restores; it is read whole, which is why new backups no longer use it. */
 @Test public void olderBackupStillOpens() throws Exception {
  Store db = fresh(); seed(db, 50);
  byte[] snap = Backup.snapshot(db);
  byte[] encrypted = Backup.crypt(snap, PASS, true);
  assertArrayEquals(snap, readAll(Backup.openEncrypted(new ByteArrayInputStream(encrypted), PASS)));
  Store other = fresh(); seed(other, 5);
  Backup.restore(other, Backup.openEncrypted(new ByteArrayInputStream(encrypted), PASS), true);
  assertEquals(50, count(other));
 }

 @Test public void wrongPasswordStopsTheOlderBackup() throws Exception {
  Store db = fresh(); seed(db, 3);
  byte[] encrypted = Backup.crypt(Backup.snapshot(db), PASS, true);
  try { readAll(Backup.openEncrypted(new ByteArrayInputStream(encrypted), "different-password".toCharArray())); fail("wrong password must fail"); }
  catch (IOException e) { assertTrue(e.getMessage().contains("Wrong password") || e.getMessage().contains("Damaged")); }
 }

 @Test public void damagedNewBackupStops() throws Exception {
  Store db = fresh(); seed(db, 20);
  ByteArrayOutputStream file = new ByteArrayOutputStream();
  Backup.exportEncrypted(db, PASS, file);
  byte[] encrypted = file.toByteArray();
  encrypted[encrypted.length / 2] ^= 0x5A;
  try { readAll(Backup.openEncrypted(new ByteArrayInputStream(encrypted), PASS)); fail("damaged piece must fail"); }
  catch (IOException e) { }
 }
}
