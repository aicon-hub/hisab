/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import net.zetetic.database.sqlcipher.SQLiteDatabase;
import org.junit.Before;
import org.junit.Test;

/**
 * Runs on an emulator or a phone, not on the computer: SQLCipher cannot load in the unit test runner.
 * Covers the plain to encrypted move: success, a failure halfway, a crash before the swap and a crash between the two renames.
 * Not run in the 1.0.44 build environment (no emulator there). Listed in PHONE-TEST-1.0.44.md.
 */
public class MigrateTest {
 private static final String KEY = "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff";
 private static final String[] TABLES = {"prefs", "account", "category", "person", "tx", "budget", "goal", "recur", "attach"};
 private File f;

 @Before public void setUp() {
  Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
  System.loadLibrary("sqlcipher");
  f = new File(c.getCacheDir(), "migrate-test.db");
  for (String s : new String[]{"", ".enc", ".plain", "-journal"}) new File(f.getPath() + s).delete();
  deleteDir(Migrate.enc(f));
 }

 private static void deleteDir(File d) { File[] x = d.listFiles(); if (x != null) for (File y : x) y.delete(); d.delete(); }

 private void makePlain(int rows) {
  SQLiteDatabase d = SQLiteDatabase.openOrCreateDatabase(f.getPath(), "", null, null);
  for (String t : TABLES) d.execSQL("CREATE TABLE " + t + "(id INTEGER PRIMARY KEY, v TEXT)");
  for (int i = 0; i < rows; i++) d.execSQL("INSERT INTO tx(v) VALUES('row" + i + "')");
  d.execSQL("PRAGMA user_version = 4"); d.close();
 }

 private long encryptedRows() {
  SQLiteDatabase d = SQLiteDatabase.openDatabase(f.getPath(), KEY.getBytes(), null, SQLiteDatabase.OPEN_READONLY, null);
  try (android.database.Cursor c = d.rawQuery("SELECT COUNT(*) FROM tx", new String[0])) { c.moveToFirst(); return c.getLong(0); } finally { d.close(); }
 }

 @Test public void successKeepsEveryRowAndTheOldCopyUntilCleanup() throws Exception {
  makePlain(250); Migrate.ifPlain(f, KEY, 5);
  assertFalse("now encrypted", Migrate.isPlain(f)); assertEquals(250, encryptedRows());
  assertTrue("old plain copy stays until the new file has opened", Migrate.keep(f).exists());
  Migrate.finishCleanup(null, f); assertFalse(Migrate.keep(f).exists());
 }

 @Test public void failureHalfwayLeavesTheOldFileUntouched() throws Exception {
  makePlain(50);
  File block = Migrate.enc(f); assertTrue(block.mkdir()); assertTrue(new File(block, "x").createNewFile());
  try { Migrate.ifPlain(f, KEY, 5); fail("export into a blocked path must fail"); } catch (Exception expected) { }
  assertTrue("old file is still plain and in place", Migrate.isPlain(f));
  SQLiteDatabase d = SQLiteDatabase.openDatabase(f.getPath(), "", null, SQLiteDatabase.OPEN_READONLY, null);
  try (android.database.Cursor c = d.rawQuery("SELECT COUNT(*) FROM tx", new String[0])) { c.moveToFirst(); assertEquals(50, c.getLong(0)); } finally { d.close(); }
  deleteDir(block); Migrate.ifPlain(f, KEY, 5); assertEquals("a retry then works", 50, encryptedRows());
 }

 @Test public void crashAfterExportBeforeTheSwapRetriesCleanly() throws Exception {
  makePlain(30); Migrate.exportCopy(f, KEY, 5);
  assertTrue(Migrate.isPlain(f)); assertTrue(Migrate.enc(f).exists());
  Migrate.ifPlain(f, KEY, 5); assertEquals(30, encryptedRows());
 }

 @Test public void crashBetweenTheTwoRenamesPutsTheOldFileBack() throws Exception {
  makePlain(20); Migrate.exportCopy(f, KEY, 5);
  assertTrue(f.renameTo(Migrate.keep(f)));
  assertFalse("simulated crash: no ledger file at all", f.exists());
  Migrate.ifPlain(f, KEY, 5); assertEquals("old data came back and was migrated", 20, encryptedRows());
 }

 @Test public void aWrongRowCountIsRefusedAndNothingIsSwapped() throws Exception {
  makePlain(10); Migrate.exportCopy(f, KEY, 5);
  SQLiteDatabase d = SQLiteDatabase.openDatabase(Migrate.enc(f).getPath(), KEY.getBytes(), null, SQLiteDatabase.OPEN_READWRITE, null);
  d.execSQL("DELETE FROM tx WHERE id > 5"); d.close();
  try { Migrate.verifyCopy(f, KEY); fail("count mismatch must be refused"); } catch (java.io.IOException expected) { }
  assertTrue(Migrate.isPlain(f));
 }
}
