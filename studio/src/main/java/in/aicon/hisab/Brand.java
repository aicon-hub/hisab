package in.aicon.hisab;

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
  TextView t = Ui.text(a, "by AiCoN", 13.5f, ink, true); t.setPadding(Ui.dp(8), 0, 0, 0); row.addView(t);
  return row;
 }

 /** Page with the bundled UPI QR code. Scanning is done by the user's own UPI app. */
 static void supportPage(MainActivity a) {
  Kit.page(a, "Support the developer", null, null, c -> {
   c.addView(Ui.text(a, "Hisab is free and stays free. If it helps you, you can buy the developer a coffee. This is optional and changes nothing in the app.", 13.5f, Ui.muted, false));
   ImageView qr = new ImageView(a); qr.setImageResource(R.drawable.upi_qr); qr.setTag("upiQr"); qr.setBackgroundColor(0xFFFFFFFF); qr.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8)); qr.setAdjustViewBounds(true);
   qr.setContentDescription(L.t("UPI QR code"));
   c.addView(qr, Ui.lpm(Ui.dp(260), Ui.dp(260), 0, 16, 0, 0));
   c.addView(Ui.text(a, "Scan it with any UPI app", 13.5f, Ui.ink, true), Ui.lpm(-2, -2, 0, 12, 0, 0));
   c.addView(Ui.text(a, "UPI ID: " + UPI_ID, 13, Ui.muted, false), Ui.lpm(-2, -2, 0, 4, 0, 0));
   c.addView(Ui.text(a, "Name: " + PAYEE, 13, Ui.muted, false), Ui.lpm(-2, -2, 0, 2, 0, 0));
   c.addView(Ui.text(a, "Hisab does not handle payments. Your UPI app does.", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 12, 0, 0));
  });
 }
}
