/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The path his own phone takes across the update. The fixture is not hand-written: it is the plain snapshot that
 * the 1.0.77 build itself wrote (commit 797f2eb) from a ledger holding three invented entries, so this test
 * restores exactly what that build produces, not what this build guesses it produces.
 */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class CrossVersionBackupTest {

 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }

 private static byte[] fixture() throws IOException {
  try (InputStream in = CrossVersionBackupTest.class.getClassLoader().getResourceAsStream("backup-1077-format2.json")) {
   assertNotNull("the 1.0.77 fixture is on the test path", in);
   ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
   while ((n = in.read(b)) >= 0) out.write(b, 0, n);
   return out.toByteArray();
  }
 }

 /** 1. A backup made by 1.0.77 restores into this build with every entry and amount untouched, and no groups. */
 @Test public void aBackupFromTheOldBuildRestoresWithEveryEntry() throws Exception {
  byte[] snap = fixture();
  assertTrue("the fixture is a format-2 file, as 1.0.77 writes", new String(snap, 0, 20, StandardCharsets.UTF_8).contains("\"format\":2"));

  Store db = fresh();
  Backup.restore(db, snap);
  Map<String, Long> byNote = new HashMap<>();
  for (Store.Tx t : db.recent(50)) byNote.put(t.note, t.amount);
  assertEquals("all three entries came back", 3, byNote.size());
  assertEquals(Long.valueOf(12345), byNote.get("invented one"));
  assertEquals(Long.valueOf(90000), byNote.get("invented salary"));
  assertEquals(Long.valueOf(4200), byNote.get("invented two"));
  assertEquals("an old backup carries no groups", 0, db.groups().size());
  for (Store.Tx t : db.recent(50)) assertEquals("and every entry is in none", 0, t.grp);
 }

 /** 2. After restoring that old file, this build writes a format-3 backup that carries the entries forward, so the
  *  next restore is a new file, not a re-written old one. */
 @Test public void theRestoredOldBackupIsWrittenAgainAsFormatThree() throws Exception {
  Store db = fresh();
  Backup.restore(db, fixture());
  long g = db.addGroup("Kerala trip", "Teal");
  for (Store.Tx t : db.recent(50)) db.setGroup(t.id, g);
  byte[] next = Backup.snapshot(db);
  String text = new String(next, StandardCharsets.UTF_8);
  assertTrue("the new file says format 3", text.contains("\"format\":3"));
  assertTrue("and carries the group table", text.contains("\"grp\":[{\"id\":"));

  Store other = fresh();
  Backup.restore(other, next);
  assertEquals("the entries survive the round trip", 3, other.recent(50).size());
  assertEquals("with the group", 1, other.groups().size());
  assertEquals(3, other.groupCount(other.groups().get(0).id));
 }
}
