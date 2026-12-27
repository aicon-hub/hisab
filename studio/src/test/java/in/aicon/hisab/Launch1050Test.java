/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/** 1.0.50: the launch screen is the only start screen, the coffee page opens with the QR, and rebuilt pages keep their scroll. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Launch1050Test {
 private static View tagged(View v, String tag) { if (tag.equals(v.getTag())) return v; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; } return null; }
 private static boolean hasText(View v, String s) { if (v instanceof TextView && ((TextView) v).getText().toString().contains(s)) return true; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (hasText(((ViewGroup) v).getChildAt(i), s)) return true; return false; }
 private static boolean has(View v, Class<?> k) { if (k.isInstance(v)) return true; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (has(((ViewGroup) v).getChildAt(i), k)) return true; return false; }

 @Test public void theStartScreenIsTheLogoScreenWithNoSpinnerAndNoPlainName() throws Exception {
  MainActivity a = ShotTest.start(false);
  FrameLayout f = a.launchSplash();
  assertNotNull(tagged(f, "launchLogo")); assertNotNull(tagged(f, "byAicon")); assertTrue(hasText(f, "by AiCoN"));
  assertFalse(has(f, ProgressBar.class)); assertFalse(hasText(f, "Hisab"));
 }

 @Test public void rememberedColoursReturnBeforeTheLedgerIsOpen() throws Exception {
  MainActivity a = ShotTest.start(false);
  Ui.bg = 0xFF123456; Ui.ink = 0xFFABCDEF; Ui.accent = 0xFF654321; Ui.onAccent = 0xFF010203; Ui.reduce = true;
  StoreStart.remember(a);
  Ui.bg = 0; Ui.ink = 0; Ui.accent = 0; Ui.onAccent = 0; Ui.reduce = false;
  StoreStart.restoreLook(a);
  assertEquals(0xFF123456, Ui.bg); assertEquals(0xFFABCDEF, Ui.ink); assertEquals(0xFF654321, Ui.accent); assertEquals(0xFF010203, Ui.onAccent); assertTrue(Ui.reduce);
  Ui.reduce = false;
 }

 @Test public void theLaunchScreenAlreadyOnShowIsKeptAndNotRestarted() throws Exception {
  MainActivity a = ShotTest.start(false);
  FrameLayout f = a.launchSplash(); a.splashView = f; a.splashAt = android.os.SystemClock.elapsedRealtime() - 5000;
  a.showLaunch();
  assertSame(a.root, f.getParent()); assertNull(a.splashView);
 }

 @Test public void coffeePageStartsWithTheQrAndShowsOnlyTheUpiId() throws Exception {
  MainActivity a = ShotTest.start(false); Brand.supportPage(a);
  View qr = tagged(a.root, "upiQr"); assertNotNull(qr);
  ViewGroup col = (ViewGroup) qr.getParent(); assertSame(qr, col.getChildAt(0));
  assertTrue(hasText(a.root, "hisabaicon@nyes")); assertFalse(hasText(a.root, "MUHAMMED")); assertFalse(hasText(a.root, "Name:"));
  assertNotNull(tagged(a.root, "copyUpi"));
 }

 @Test public void copyButtonPutsOnlyTheUpiIdOnTheClipboard() throws Exception {
  MainActivity a = ShotTest.start(false); Brand.supportPage(a);
  tagged(a.root, "copyUpi").performClick();
  ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
  assertEquals("hisabaicon@nyes", cm.getPrimaryClip().getItemAt(0).getText().toString());
 }

 @Test public void tappingTheQrOpensAUpiAppWithNoAmount() throws Exception {
  MainActivity a = ShotTest.start(false); Brand.supportPage(a);
  tagged(a.root, "upiQr").performClick();
  Intent chooser = Shadows.shadowOf(a).getNextStartedActivity(); assertNotNull(chooser);
  Intent real = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
  String uri = real.getData().toString();
  assertEquals(Intent.ACTION_VIEW, real.getAction());
  assertTrue(uri.startsWith("upi://pay?pa=hisabaicon@nyes")); assertFalse(uri.contains("am=")); assertFalse(uri.contains("tn="));
 }

 @Test public void aRebuiltPageIsPutBackAtItsScrollBeforeItsFirstFrame() throws Exception {
  MainActivity a = ShotTest.start(false);
  ScrollView sv = new ScrollView(a); android.widget.LinearLayout in = new android.widget.LinearLayout(a); in.setOrientation(android.widget.LinearLayout.VERTICAL);
  for (int i = 0; i < 60; i++) { TextView t = new TextView(a); t.setText("row " + i); t.setHeight(100); in.addView(t); }
  sv.addView(in); FrameLayout host = new FrameLayout(a); host.addView(sv, new FrameLayout.LayoutParams(-1, -1));
  a.setContentView(host);
  sv.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY)); sv.layout(0, 0, 400, 800);
  MainActivity.keepScroll(sv, 300);
  assertEquals(0, sv.getScrollY());
  sv.getViewTreeObserver().dispatchOnPreDraw();
  assertEquals(300, sv.getScrollY());
 }

 @Test public void newStringsHaveMalayalam() throws Exception {
  MainActivity a = ShotTest.start(false);
  for (String s : new String[]{"Copy UPI ID", "Open in a UPI app", "No UPI app found on this phone", "Tap the QR to open your UPI app", "UPI QR code. Tap to open your UPI app"}) assertTrue(s, L.ML.containsKey(s));
 }
}
