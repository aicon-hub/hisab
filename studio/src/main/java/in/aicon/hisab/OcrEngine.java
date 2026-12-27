/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.Bitmap;
import java.util.List;

/** The reader that runs the scan. The github build also carries Google's ML Kit and uses it when it returns text; PP-OCRv6 is always the fallback. The foss build has no ML Kit at all. */
final class OcrEngine {
 private OcrEngine() { }
 interface Alt { String name(); List<OcrParse.El> read(Bitmap bmp) throws Exception; }
 /** Set by the github flavour at startup, null everywhere else. */
 static volatile Alt alt;
 /** Which reader produced the last scan, so the settings screen can say so. */
 static volatile String lastUsed = "";
}
