/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** 1.0.44: piece-by-piece encryption, streamed backup and restore, restore preview, 24 hour safety copy. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Stage6SafetyTest {
 private static final char[] PW = "correct horse 7".toCharArray();
 private static android.content.Context ctx() { return RuntimeEnvironment.getApplication(); }
 private static Store fresh() { Store db = new Store(ctx()); db.wipe(); db.seedBasics(); return db; }

 static void seed(Store db, int n) {
  java.util.List<Store.Acc> accs = db.accounts(); java.util.List<Store.Cat> cats = db.categories("expense");
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < n; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,?,'')",
    new Object[]{i % 7 == 0 ? "income" : "expense", 5000L + i % 900, String.format("2026-%02d-%02d", 1 + i % 12, 1 + i % 28), accs.get(0).id, cats.get(0).id, "invented row " + i, i % 50 == 49 ? 1 : 0});
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }
 private static long count(Store db) { try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx", null)) { c.moveToFirst(); return c.getLong(0); } }

 private static byte[] enc(byte[] plain) throws Exception {
  byte[] header = "HEADER-BYTES".getBytes(); byte[] key = new byte[32]; Arrays.fill(key, (byte) 7);
  ByteArrayOutputStream o = new ByteArrayOutputStream(); try (OutputStream e = Chunks.encrypting(o, key, header)) { e.write(plain); } return o.toByteArray();
 }
 private static byte[] dec(byte[] data, byte[] header, byte fill) throws Exception {
  byte[] key = new byte[32]; Arrays.fill(key, fill);
  ByteArrayOutputStream o = new ByteArrayOutputStream(); try (InputStream in = Chunks.decrypting(new ByteArrayInputStream(data), key, header)) { byte[] b = new byte[5000]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); } return o.toByteArray();
 }
 private static byte[] sample(int n) { byte[] b = new byte[n]; for (int i = 0; i < n; i++) b[i] = (byte) (i * 31 + i / 7); return b; }

 @Test public void piecesRoundTripAtEveryEdgeSize() throws Exception {
  for (int n : new int[]{0, 1, 100, 65535, 65536, 65537, 131072, 200003}) assertArrayEquals("size " + n, sample(n), dec(enc(sample(n)), "HEADER-BYTES".getBytes(), (byte) 7));
 }
 @Test public void aChangedByteIsRefused() throws Exception {
  byte[] e = enc(sample(150000)); e[e.length / 2] ^= 1;
  try { dec(e, "HEADER-BYTES".getBytes(), (byte) 7); fail(); } catch (IOException expected) { }
 }
 @Test public void aWrongKeyOrHeaderIsRefused() throws Exception {
  byte[] e = enc(sample(1000));
  try { dec(e, "HEADER-BYTES".getBytes(), (byte) 8); fail(); } catch (IOException expected) { }
  try { dec(e, "HEADER-BYTEZ".getBytes(), (byte) 7); fail(); } catch (IOException expected) { }
 }
 @Test public void aCutOffFileIsRefusedEvenAtAPieceBoundary() throws Exception {
  byte[] e = enc(sample(200000));
  int firstPiece = 4 + 4 + Chunks.SIZE + Chunks.TAG;
  try { dec(Arrays.copyOf(e, firstPiece), "HEADER-BYTES".getBytes(), (byte) 7); fail("dropping later pieces must fail"); } catch (IOException expected) { }
  try { dec(Arrays.copyOf(e, e.length - 5), "HEADER-BYTES".getBytes(), (byte) 7); fail(); } catch (IOException expected) { }
 }
 @Test public void swappedPiecesAreRefused() throws Exception {
  byte[] e = enc(sample(Chunks.SIZE * 2 + 10)); int p = 4 + Chunks.SIZE + Chunks.TAG + 4, start = 4;
  byte[] x = e.clone(); System.arraycopy(e, start, x, start + p, 0);
  byte[] swapped = new byte[e.length]; System.arraycopy(e, 0, swapped, 0, 4);
  System.arraycopy(e, 4 + p, swapped, 4, p); System.arraycopy(e, 4, swapped, 4 + p, p); System.arraycopy(e, 4 + 2 * p, swapped, 4 + 2 * p, e.length - 4 - 2 * p);
  try { dec(swapped, "HEADER-BYTES".getBytes(), (byte) 7); fail(); } catch (IOException expected) { }
 }

 @Test public void localBackupStreamsAndRestoresWithPreview() throws Exception {
  Store db = fresh(); seed(db, 3000); long live = 3000 - 3000 / 50;
  ByteArrayOutputStream o = new ByteArrayOutputStream(); Backup.exportEncrypted(db, PW, o);
  Backup.CountIn raw = new Backup.CountIn(new ByteArrayInputStream(o.toByteArray()));
  Backup.Preview p = Backup.preview(Backup.openEncrypted(raw, PW));
  assertEquals(live, p.entries); assertEquals("2026-01-01", p.first); assertEquals("2026-12-28", p.last); assertTrue(p.accounts >= 2); assertEquals(o.size(), raw.n);
  Store other = fresh(); assertEquals(0, count(other));
  Backup.restore(other, Backup.openEncrypted(new ByteArrayInputStream(o.toByteArray()), PW), true);
  assertEquals(3000, count(other));
  assertEquals(db.balance(db.accounts().get(0)), other.balance(other.accounts().get(0)));
 }
 @Test public void wrongPasswordAndDamageChangeNothing() throws Exception {
  Store db = fresh(); seed(db, 500); ByteArrayOutputStream o = new ByteArrayOutputStream(); Backup.exportEncrypted(db, PW, o);
  Store other = fresh(); seed(other, 10);
  try { Backup.restore(other, Backup.openEncrypted(new ByteArrayInputStream(o.toByteArray()), "wrong password".toCharArray()), true); fail(); } catch (IOException expected) { }
  byte[] bad = o.toByteArray(); bad[bad.length - 30] ^= 1;
  try { Backup.restore(other, Backup.openEncrypted(new ByteArrayInputStream(bad), PW), true); fail(); } catch (IOException expected) { }
  assertEquals("old data untouched", 10, count(other));
 }
 @Test public void aBackupFromTheOlderLayoutStillOpens() throws Exception {
  Store db = fresh(); seed(db, 200);
  byte[] old = Backup.crypt(Backup.snapshot(db), PW, true);
  assertEquals(196, Backup.preview(Backup.openEncrypted(new ByteArrayInputStream(old), PW)).entries);
  Store other = fresh(); Backup.restore(other, Backup.openEncrypted(new ByteArrayInputStream(old), PW), true); assertEquals(200, count(other));
 }

 @Test public void undoBringsBackTheDataAndExpiresAfterADay() throws Exception {
  Store db = fresh(); seed(db, 400); Undo.discard(ctx());
  assertFalse(Undo.available(ctx(), 5000));
  Undo.take(db, "clear", 1_000_000L);
  db.getWritableDatabase().delete("tx", null, null); assertEquals(0, count(db));
  assertTrue(Undo.available(ctx(), 1_000_000L + Undo.KEEP_MS - 1));
  Undo.apply(db, 2_000_000L); assertEquals(400, count(db)); assertFalse("used once", Undo.available(ctx(), 2_000_000L));
 }
 @Test public void anExpiredSafetyCopyIsDeletedAndCannotBeUsed() throws Exception {
  Store db = fresh(); seed(db, 50); Undo.take(db, "import", 1_000_000L);
  long late = 1_000_000L + Undo.KEEP_MS + 1;
  assertFalse(Undo.available(ctx(), late)); assertTrue(Undo.file(ctx()).exists());
  Undo.purgeExpired(ctx(), late); assertFalse(Undo.file(ctx()).exists());
  try { Undo.apply(db, late); fail(); } catch (IOException expected) { }
 }
 @Test public void theSafetyCopyIsEncryptedOnDisk() throws Exception {
  Store db = fresh(); seed(db, 30); Undo.take(db, "import", 1L);
  String raw = new String(java.nio.file.Files.readAllBytes(Undo.file(ctx()).toPath()), "ISO-8859-1");
  assertFalse(raw.contains("invented row")); assertFalse(raw.contains("\"format\""));
 }
 @Test public void aNewCopyReplacesTheOldOne() throws Exception {
  Store db = fresh(); seed(db, 20); Undo.take(db, "import", 1L); db.getWritableDatabase().delete("tx", null, null); seed(db, 5);
  Undo.take(db, "clear", 2L); assertEquals("clear", Undo.why(ctx()));
  db.getWritableDatabase().delete("tx", null, null); Undo.apply(db, 3L); assertEquals(5, count(db));
 }
 @Test public void undoKeepsSmsAndReminderSwitchesAsTheyWere() throws Exception {
  Store db = fresh(); db.setPref("smsEnabled", "1"); db.setPref("remind", "1"); Undo.take(db, "restore", 1L);
  db.setPref("smsEnabled", "0"); db.setPref("remind", "0"); Undo.apply(db, 2L);
  assertEquals("1", db.pref("smsEnabled", "x")); assertEquals("1", db.pref("remind", "x"));
 }

 @Test public void driveFileIsEncryptedInPiecesAndOpensOnlyWithThePassword() throws Exception {
  Store db = fresh(); seed(db, 800); DriveBackup.setPassword(db, "drive pass 99"); db.setPref("driveHint", "my usual one");
  File f = DriveStream.payloadFile(db);
  try {
   assertEquals(DriveStream.STREAM_ENCRYPTED, DriveStream.kind(f)); assertEquals("my usual one", DriveStream.hint(f));
   DriveStream.Preview p = DriveStream.preview(DriveStream.encrypted(f, "drive pass 99".toCharArray()));
   assertEquals(784, p.data.entries);
   try { DriveStream.encrypted(f, "nope nope nope".toCharArray()); fail(); } catch (IOException expected) { }
   byte[] raw = java.nio.file.Files.readAllBytes(f.toPath()); raw[raw.length - 20] ^= 1; java.nio.file.Files.write(f.toPath(), raw);
   try { DriveStream.preview(DriveStream.encrypted(f, "drive pass 99".toCharArray())); fail(); } catch (IOException expected) { }
  } finally { f.delete(); DriveBackup.setPassword(db, ""); }
 }
 @Test public void driveFileWithoutAPasswordIsAPlainZip() throws Exception {
  Store db = fresh(); seed(db, 100); DriveBackup.setPassword(db, "");
  File f = DriveStream.payloadFile(db);
  try { assertEquals(DriveStream.PLAIN, DriveStream.kind(f)); assertEquals(98, DriveStream.preview(DriveStream.plain(f)).data.entries); } finally { f.delete(); }
 }
 @Test public void driveFileInTheOlderLayoutIsStillRecognised() throws Exception {
  Store db = fresh(); seed(db, 60); File f = File.createTempFile("old-test", ".bin");
  try {
   java.nio.file.Files.write(f.toPath(), DriveBackup.encrypt(DriveBackup.buildZip(db, false), PW, "hint"));
   assertEquals(DriveStream.OLD_ENCRYPTED, DriveStream.kind(f));
   assertEquals(59, DriveStream.preview(DriveStream.inMemory(DriveBackup.decrypt(java.nio.file.Files.readAllBytes(f.toPath()), PW))).data.entries);
  } finally { f.delete(); }
 }
 @Test public void driveRestoreFromAStreamRebuildsEntriesAndPhotos() throws Exception {
  MainActivity a = Robolectric.buildActivity(MainActivity.class).create().get();
  Store db = a.db; db.wipe(); db.seedBasics(); seed(db, 120);
  File dir = a.getExternalFilesDir("attachments"); dir.mkdirs(); File photo = new File(dir, "att-1-test.jpg"); byte[] bytes = sample(5000); PhotoVault.write(a, photo, bytes);
  long txId; try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx LIMIT 1", null)) { c.moveToFirst(); txId = c.getLong(0); }
  db.addAttach(txId, photo.getAbsolutePath());
  File zip = File.createTempFile("zip-test", ".zip");
  try {
   try (OutputStream o = new FileOutputStream(zip)) { DriveStream.writeZip(db, true, o); }
   DriveStream.Preview p = DriveStream.preview(DriveStream.plain(zip)); assertEquals(1, p.photos); assertEquals(118, p.data.entries);
   db.wipe(); db.seedBasics(); photo.delete(); db.removeAttachAll();
   DriveStream.apply(a, DriveStream.plain(zip));
   assertEquals(120, count(db));
   try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT path FROM attach", null)) { assertTrue(c.moveToFirst()); assertArrayEquals(bytes, PhotoVault.read(a, new File(c.getString(0)))); }
  } finally { zip.delete(); }
 }
}
