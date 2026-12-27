/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.nio.file.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Imports a CSV of 100,000 invented rows in the export shape. Writes the time to /tmp/timing-import-100k.txt. JVM number, not a phone. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class CsvScaleTest {
 @Test public void importHundredThousandRows() throws Exception {
  Path p = Paths.get(System.getProperty("csv100k", "/tmp/ds/hisab-synthetic-100k.csv"));
  org.junit.Assume.assumeTrue(Files.exists(p));
  String text = new String(Files.readAllBytes(p), "UTF-8");
  MainActivity a = Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics();
  long t0 = System.currentTimeMillis(); int[] r = CsvIo.importEntries(a.db, text); long ms = System.currentTimeMillis() - t0;
  Files.write(Paths.get("/tmp/timing-import-100k.txt"), ("added " + r[0] + " skipped " + r[1] + " in " + ms + " ms\n").getBytes());
  assertEquals(100000, r[0] + r[1]); assertTrue(r[0] > 99000);
  long t1 = System.currentTimeMillis(); int[] again = CsvIo.importEntries(a.db, text);
  Files.write(Paths.get("/tmp/timing-import-100k.txt"), ("added " + r[0] + " skipped " + r[1] + " in " + ms + " ms; second import added " + again[0] + " in " + (System.currentTimeMillis() - t1) + " ms\n").getBytes());
  assertEquals(0, again[0]);
 }
}
