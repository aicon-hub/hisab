/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The app ID is in.aicon.hisab.pro. File sharing and shortcuts must use that same ID, or sharing a PDF would crash. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class AppIdTest {
 @Test public void packageFileProviderAndShortcutsAgree() throws Exception {
  android.content.Context c = RuntimeEnvironment.getApplication();
  assertEquals("in.aicon.hisab.pro", c.getPackageName());
  android.content.pm.ProviderInfo[] ps = c.getPackageManager().getPackageInfo(c.getPackageName(), android.content.pm.PackageManager.GET_PROVIDERS).providers;
  boolean found = false; if (ps != null) for (android.content.pm.ProviderInfo p : ps) if (p.authority != null && p.authority.equals("in.aicon.hisab.pro.fileprovider")) found = true;
  assertTrue("file provider authority follows the app ID", found);
  String xml = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/res/xml/shortcuts.xml")), "UTF-8");
  assertFalse(xml.contains("studio2")); assertTrue(xml.contains("in.aicon.hisab.pro"));
 }
}
