/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Launch screen, About logo and the support page (QR is a bundled picture). */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Brand1049Test {
 private static View tagged(View v, String tag) { if (tag.equals(v.getTag())) return v; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; } return null; }
 private static boolean hasText(View v, String s) { if (v instanceof TextView && ((TextView) v).getText().toString().contains(s)) return true; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (hasText(((ViewGroup) v).getChildAt(i), s)) return true; return false; }

 @Test public void launchScreenShowsAiconAndNoColourName() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.setPref("accent", "Lime");
  View f = a.launchView();
  assertNotNull(tagged(f, "byAicon")); assertNotNull(tagged(f, "aiconLogo")); assertTrue(hasText(f, "by AiCoN"));
  assertFalse(hasText(f, "Lime")); assertFalse(hasText(f, "●"));
 }

 @Test public void supportPageShowsTheBundledQrWithoutAnyPaymentCode() throws Exception {
  MainActivity a = ShotTest.start(false); Brand.supportPage(a);
  assertNotNull(tagged(a.root, "upiQr")); assertTrue(hasText(a.root, "hisabaicon@nyes")); assertTrue(hasText(a.root, "does not handle payments"));
  assertNotNull(a.getResources().getDrawable(R.drawable.upi_qr, null));
 }

 @Test public void settingsListHasTheCoffeeItemThatOpensTheQrPage() throws Exception {
  MainActivity a = ShotTest.start(false); a.settingsSection = ""; Settings.open(a);
  View item = tagged(a.root, "coffeeItem"); assertNotNull(item); item.performClick();
  assertNotNull(tagged(a.root, "upiQr"));
 }

 @Test public void aiconLogoResolvesAndTheSupportStringsHaveMalayalam() throws Exception {
  MainActivity a = ShotTest.start(false);
  assertNotNull(tagged(Brand.byLine(a, 0xFF000000), "aiconLogo"));
  for (String s : new String[]{"by AiCoN", "Buy the developer a coffee", "Support the developer", "Scan it with any UPI app", "Hisab does not handle payments. Your UPI app does."}) assertTrue(s, L.ML.containsKey(s));
 }
}
