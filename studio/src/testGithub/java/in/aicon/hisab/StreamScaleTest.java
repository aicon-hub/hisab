/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Encrypted backup to a file, preview and restore from the file, at 100,000 and 200,000 invented rows. Run with a small heap: -PtestHeap=192m. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class StreamScaleTest {
 static void roundTrip(int n) throws Exception {
  MainActivity a = Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics(); ScaleTest.seed(a.db, n);
  int before = a.db.recent(1000000).size();
  File f = File.createTempFile("scale-", ".hb");
  try {
   try (OutputStream o = new BufferedOutputStream(new FileOutputStream(f))) { Backup.exportEncrypted(a.db, "pw".toCharArray(), o); }
   Backup.Preview p;
   try (InputStream in = Backup.openEncrypted(new BufferedInputStream(new FileInputStream(f)), "pw".toCharArray())) { p = Backup.preview(in); }
   assertEquals(before, p.entries);
   a.db.wipe(); a.db.seedBasics();
   try (InputStream in = Backup.openEncrypted(new BufferedInputStream(new FileInputStream(f)), "pw".toCharArray())) { Backup.restore(a.db, in, false); }
   assertEquals(before, a.db.recent(1000000).size());
  } finally { f.delete(); }
 }
 @Test public void hundredThousandFromFile() throws Exception { roundTrip(100000); }
 @Test public void twoHundredThousandFromFile() throws Exception { roundTrip(200000); }
}
