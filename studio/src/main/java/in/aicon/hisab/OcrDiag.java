/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.util.Log;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What the reader actually did on the last scan: which reader ran, whether the models were on the phone,
 * the photo and detector sizes, how many boxes and lines came back, how many items the parser made, and
 * where it stopped. Written to logcat under "HisabOcr" and shown on screen when a scan fails, so a failed
 * scan says what happened instead of one catch-all toast.
 */
final class OcrDiag {
 private OcrDiag() {}
 static final String TAG = "HisabOcr";

 static final class Run {
  String reader = "", stage = "", error = "";
  boolean modelsOk;
  long detBytes, recBytes;
  int decodeW, decodeH, detW, detH, boxes, lines, rows, items;
  long detMs;
  float probMax;
  final List<String> raw = new ArrayList<>();

  void log() {
   Log.i(TAG, "reader=" + reader + " modelsOk=" + modelsOk + " detBytes=" + detBytes + " recBytes=" + recBytes
    + " decode=" + decodeW + "x" + decodeH + " detInput=" + detW + "x" + detH + " detMs=" + detMs
    + " probMax=" + probMax + " boxes=" + boxes + " lines=" + lines + " rows=" + rows + " items=" + items
    + " stage=" + stage + (error.isEmpty() ? "" : " error=" + error));
   /* The bill's own lines are the user's data: they go to logcat only in a debug build, never in a release one. */
   if (in.aicon.hisab.BuildConfig.DEBUG) for (String s : raw) Log.i(TAG, "line |" + s + "|");
  }
 }

 static volatile Run last;
 static Run begin() { Run r = new Run(); last = r; return r; }

 /** The last run, or null before the first scan. */
 static Run last() { return last; }

 /** One line for the settings page: which reader ran and how much it found. */
 static String summary() {
  Run r = last;
  if (r == null) return "";
  if (!r.error.isEmpty() || r.items == 0) return (r.reader.isEmpty() ? "No reader" : r.reader) + " · " + r.lines + " lines · " + r.items + " items";
  return r.reader + " · " + r.lines + " lines · " + r.items + " items";
 }

 static void report(MainActivity a, String title, String message, Run r) {
  LinearLayout c = Sheets.sheetBody(a, title);
  TextView m = Ui.styled(a, message, 14.5f, Ui.muted, false);
  m.setPadding(0, 0, 0, Ui.dp(14)); c.addView(m);

  StringBuilder b = new StringBuilder();
  b.append("reader: ").append(r.reader.isEmpty() ? "none ran" : r.reader).append('\n');
  b.append("models on phone: ").append(r.modelsOk ? "yes" : "no")
   .append("  (finder ").append(r.detBytes / 1024).append(" KB, reader ").append(r.recBytes / 1024).append(" KB)\n");
  if (r.decodeW > 0) b.append("photo: ").append(r.decodeW).append(" x ").append(r.decodeH).append('\n');
  if (r.detW > 0) b.append("detector input: ").append(r.detW).append(" x ").append(r.detH).append(" in ").append(r.detMs)
   .append(" ms, peak ").append(String.format(Locale.US, "%.2f", r.probMax)).append('\n');
  b.append("boxes ").append(r.boxes).append("   lines read ").append(r.lines).append("   rows ").append(r.rows).append("   items ").append(r.items).append('\n');
  if (!r.stage.isEmpty() && message.isEmpty()) b.append("stopped at: ").append(r.stage).append('\n');
  if (!r.error.isEmpty()) b.append("error: ").append(r.error);
  TextView facts = Ui.styled(a, b.toString().trim(), 12.5f, Ui.ink, false);
  facts.setTextIsSelectable(true); c.addView(facts);

  if (!r.raw.isEmpty()) {
   c.addView(Ui.text(a, "Lines the reader found", 13, Ui.ink, true), Ui.lpm(-1, -2, 0, 16, 0, 6));
   StringBuilder t = new StringBuilder();
   for (int i = 0; i < Math.min(r.raw.size(), 80); i++) t.append(i + 1).append(". ").append(r.raw.get(i)).append('\n');
   TextView rawv = Ui.styled(a, t.toString().trim(), 12, Ui.muted, false);
   rawv.setTextIsSelectable(true); c.addView(rawv);
  }

  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  TextView close = Ui.button(a, "Close", false);
  Ui.tap(close, () -> a.close(ref[0]));
  c.addView(close, Ui.lpm(-1, -2, 0, 18, 0, 0));
  ref[0] = Sheets.show(a, c);
 }
}
