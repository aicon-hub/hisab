/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The AiCoN logo and the optional "support the developer" page. Pictures are bundled with the app. No payment is made or read by Hisab. */
final class Brand {
 private Brand() {}

 static final String UPI_ID = "hisabaicon@nyes", PAYEE = "MUHAMMED SALMAN C C";

 /** The AiCoN logo mark at a given size in dp. */
 static ImageView logo(MainActivity a, int dp) {
  ImageView v = new ImageView(a); v.setImageResource(R.drawable.aicon_logo); v.setTag("aiconLogo"); v.setContentDescription("AiCoN");
  v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(dp), Ui.dp(dp)));
  return v;
 }

 /** Small logo with "by AiCoN" beside it, for the launch screen. */
 static LinearLayout byLine(MainActivity a, int ink) {
  LinearLayout row = Ui.row(a); row.setGravity(Gravity.CENTER_VERTICAL); row.setTag("byAicon");
  row.addView(logo(a, 22));
  TextView t = Ui.text(a, L.t("by AiCoN"), 13.5f, ink, true); t.setPadding(Ui.dp(8), 0, 0, 0); row.addView(t);
  return row;
 }

 /** The same link the QR holds. No amount is set, so the user types it in their own UPI app. */
 static String upiLink() { return "upi://pay?pa=" + UPI_ID + "&pn=" + android.net.Uri.encode(PAYEE) + "&cu=INR"; }

 /** The hand-off to the user's UPI app. Hisab only opens the app. It never sees or handles the payment. */
 static void openUpiApp(MainActivity a) {
  Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(upiLink()));
  try { a.startActivity(Intent.createChooser(i, L.t("Open in a UPI app"))); }
  catch (android.content.ActivityNotFoundException | SecurityException e) { a.toast(L.t("No UPI app found on this phone"), null); }
 }

 static void copyUpiId(MainActivity a) {
  ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
  if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("UPI ID", UPI_ID));
  a.toast("Copied", null);
 }

 /** Page with the bundled UPI QR code at the top. Tapping it opens the user's UPI app. */
 static void supportPage(MainActivity a) {
  Kit.page(a, L.t("Support the developer"), null, null, c -> {
   c.setGravity(Gravity.CENTER_HORIZONTAL);
   ImageView qr = new ImageView(a); qr.setImageResource(R.drawable.upi_qr); qr.setTag("upiQr"); qr.setBackgroundColor(0xFFFFFFFF); qr.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8)); qr.setAdjustViewBounds(true);
   qr.setContentDescription(L.t("UPI QR code. Tap to open your UPI app"));
   Ui.tap(qr, () -> openUpiApp(a));
   c.addView(qr, Ui.lpm(Ui.dp(260), Ui.dp(260), 0, 4, 0, 0));
   c.addView(Ui.text(a, L.t("Scan it with any UPI app"), 13, Ui.onBg(), false), Ui.lpm(-2, -2, 0, 10, 0, 0));
   TextView id = Ui.text(a, L.t("UPI ID") + ": " + UPI_ID, 15, Ui.ink, true); id.setTag("upiId"); c.addView(id, Ui.lpm(-2, -2, 0, 14, 0, 0));
   LiquidCopy copy = new LiquidCopy(a, "copy", L.t("Copy UPI ID"), L.t("Copied"), () -> copyUpiId(a)); copy.setTag("copyUpi");
   c.addView(copy, Ui.lpm(-2, Ui.dp(52), 0, 10, 0, 0));
   c.addView(Ui.text(a, L.t("Hisab is free and stays free. If it helps you, you can buy the developer a coffee. This is optional and changes nothing in the app."), 13.5f, Ui.onBg(), false), Ui.lpm(-1, -2, 0, 22, 0, 0));
   c.addView(Ui.text(a, L.t("Hisab does not handle payments. Your UPI app does."), 12.5f, Ui.onBg(), false), Ui.lpm(-1, -2, 0, 10, 0, 0));
  });
 }
}
