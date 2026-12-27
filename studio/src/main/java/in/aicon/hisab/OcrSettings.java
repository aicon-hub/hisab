/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.os.Handler;
import android.os.Looper;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Settings page for the on-device reader: whether it is downloaded, how big it is, and how to remove it. */
final class OcrSettings {
 private OcrSettings() {}
 private static final Handler H = new Handler(Looper.getMainLooper());

 static long total() { long n = 0; for (AiModels.M m : AiModels.OCR) n += m.size; return n; }

 static String value(MainActivity a) {
  if (LocalOcr.ready(a)) return "Downloaded · " + AiModels.mb(total());
  if (AiModels.busy()) return "Downloading…";
  return "Not downloaded · " + AiModels.mb(total());
 }


 static void open(MainActivity a) {
  LinearLayout c = Sheets.sheetBody(a, "On-device reader");
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  final Runnable[] build = new Runnable[1];
  build[0] = () -> {
   c.removeAllViews();
   TextView t = Ui.text(a, "Hisab reads bills and screenshots with PP-OCRv6 small, a free and open-source reader from PaddleOCR (Apache-2.0). The two model files are downloaded once, checked against their published SHA-256 and kept in Hisab's private storage. Nothing leaves the phone.", 14, Ui.muted, false);
   t.setPadding(0, 0, 0, Ui.dp(14)); c.addView(t);
   boolean ready = LocalOcr.ready(a);
   LinearLayout card = Ui.card(a);
   card.addView(Ui.text(a, "PP-OCRv6 small", 15, Ui.ink, true));
   card.addView(Ui.text(a, ready ? "Downloaded · " + AiModels.mb(total()) + " · reads on this phone" : "Not downloaded · " + AiModels.mb(total()) + " · 9.4 MB finder plus 20.2 MB reader", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 4, 0, 0));
   if (AiModels.busy()) {
    DlBar bar = new DlBar(a); bar.setTag("bar"); card.addView(bar, Ui.lpm(-1, -2, 0, 10, 0, 0));
    TextView st = Ui.text(a, "", 12.5f, Ui.ink, true); st.setTag("st"); card.addView(st, Ui.lpm(-1, -2, 0, 6, 0, 0));
    poll(a, card, build);
   }
   c.addView(card, Ui.lpm(-1, -2, 0, 0, 0, 10));
   LinearLayout which = Ui.card(a);
   which.addView(Ui.text(a, "Which reader runs", 15, Ui.ink, true));
   which.addView(Ui.text(a, OcrEngine.alt != null ? "ML Kit first, PP-OCRv6 as the fallback" : "PP-OCRv6 only in this build", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 4, 0, 0));
   OcrDiag.Run lastRun = OcrDiag.last();
   which.addView(Ui.text(a, lastRun == null ? "Last scan: no scan yet" : "Last scan: " + OcrDiag.summary(), 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 8, 0, 0));
   if (lastRun != null) {
    TextView see = Ui.button(a, "See the last scan report", false);
    Ui.tap(see, () -> OcrDiag.report(a, "What the reader did", "", lastRun));
    which.addView(see, Ui.lpm(-1, -2, 0, 10, 0, 0));
   }
   c.addView(which, Ui.lpm(-1, -2, 0, 0, 0, 10));
   if (ready) {
    TextView del = Ui.button(a, "Remove the downloaded reader", false); c.addView(del, Ui.lpm(-1, -2, 0, 4, 0, 0));
    Ui.tap(del, () -> Sheets.confirm(a, "Remove the on-device reader?", "Bill scan and screenshot import stop working until it is downloaded again. Your entries are not touched.", "Remove", () -> {
     LocalOcr.close();
     for (AiModels.M m : AiModels.OCR) AiModels.delete(a, m);
     build[0].run();
    }));
   } else if (!AiModels.busy()) {
    TextView go = Ui.button(a, "Download the reader", true); c.addView(go, Ui.lpm(-1, -2, 0, 4, 0, 0));
    Ui.tap(go, () -> Sheets.confirm(a, "Download the on-device reader?", AiModels.mb(total()) + " from huggingface.co. It runs on this phone only.", "Download", () -> {
     next(a, 0, build);
     build[0].run();
    }));
   }
  };
  build[0].run();
  ref[0] = Sheets.show(a, c);
 }

 /** Offers the one-time download when the reader is missing, then runs then. Bill scan and the chat photo both use this. */
 static void ensure(MainActivity a, Runnable then) {
  if (LocalOcr.ready(a)) { then.run(); return; }
  if (AiModels.busy()) { a.toast("The on-device reader is downloading. Try again in a minute.", null); return; }
  Sheets.confirm(a, "Download the on-device reader?",
   AiModels.mb(total()) + " from huggingface.co, once. It runs on this phone only. Bill scan and the chat photo need it.",
   "Download", () -> next(a, 0, new Runnable[]{then}));
 }

 static void next(MainActivity a, int i, Runnable[] build) {
  if (i >= AiModels.OCR.length) { a.runOnUiThread(build[0]); return; }
  AiModels.startGuarded(a, AiModels.OCR[i], () -> { }, err -> a.runOnUiThread(() -> {
   if (err != null && !"paused".equals(err)) { a.toast(err, null); build[0].run(); return; }
   next(a, i + 1, build);
  }));
 }

 /** Keeps the bar moving while a download runs; stops on its own when the sheet is closed. */
 static void poll(MainActivity a, LinearLayout card, Runnable[] build) {
  H.postDelayed(() -> {
   DlBar bar = card.findViewWithTag("bar");
   if (bar == null || !bar.isAttachedToWindow()) return;
   TextView st = card.findViewWithTag("st");
   AiModels.M m = AiModels.active;
   if (m == null) { build[0].run(); return; }
   long done = AiModels.done, size = m.size;
   bar.set(size <= 0 ? 0 : done / (float) size, true);
   if (st != null) st.setText(String.format(Locale.US, "%d%%  %s of %s", (int) Math.min(100, done * 100 / Math.max(1, size)), AiModels.mb(done), AiModels.mb(size)));
   poll(a, card, build);
  }, 300);
 }
}
