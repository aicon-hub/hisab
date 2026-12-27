/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The widget logo follows the chosen launcher icon colour (lime by default), not the old orange default icon. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class WidgetLogoTest {
 @Test public void logoFollowsTheChosenIcon() {
  Context c = org.robolectric.RuntimeEnvironment.getApplication();
  assertEquals(R.mipmap.icon_lime, HisabWidget.logoRes(c, "Lime"));
  assertEquals(R.mipmap.icon_sky, HisabWidget.logoRes(c, "Sky"));
  assertEquals(R.mipmap.icon_blackandwhite, HisabWidget.logoRes(c, "Black and White"));
  assertEquals(R.mipmap.ic_launcher, HisabWidget.logoRes(c, "Original"));
  assertEquals(R.mipmap.icon_lime, HisabWidget.logoRes(c, "Nonsense"));
 }
}
