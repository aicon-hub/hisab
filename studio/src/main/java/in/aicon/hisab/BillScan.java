/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.widget.*;
import java.io.File;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

/** Scan a supermarket or mall bill: photo in, itemised expenses out, GST picked up. All on this phone. */
final class BillScan {
 private BillScan() {}

 private static final Pattern SKIP_WORD = Pattern.compile("\\b(cgst|sgst|igst|utgst|gst|tax|total|change|cash|card|upi|balance|discount|savings|tender|round ?(off)?|bill|invoice|order|token|date|time|cashier|counter|tel|phone|gstin|fssai|cin|thank|visit|welcome|address|mob|page)\\b", Pattern.CASE_INSENSITIVE);
 /** Only summary and header lines: a GST line, a total, a payment line. The word "tax" inside an item name is not one. */
 private static final Pattern SKIP_ROW = Pattern.compile("\\b(cgst|sgst|igst|utgst|gst|total|subtotal|sub total|round ?(off|ed)?|change|cash|card|upi|balance|discount|savings|tender|invoice|order no|token|date|time|cashier|counter|tel|phone|gstin|fssai|cin|thank|welcome|address|mob|page|payable|to pay|qty|price|amt|amount|particulars|description|hsn|sn)\\b", Pattern.CASE_INSENSITIVE);
 private static final Pattern CURRENCY = Pattern.compile("[\u20B9]|\\b(rs\\.?|inr)\\b", Pattern.CASE_INSENSITIVE);
 private static final Pattern TOTAL_WORD = Pattern.compile("\\b(grand total|total|net amount|amount payable|bill amount|to pay|payable|subtotal|sub total)\\b", Pattern.CASE_INSENSITIVE);
 /* Any number of digits, with a thousands comma or without: a plain 5725.82 used to match only its last three digits. */
 private static final Pattern AMOUNT_CELL = Pattern.compile("^[₹$€£\\s]*(?:rs\\.?)?\\s*-?((?:\\d{1,3}(?:,\\d{2,3})*|\\d+)(?:[.]\\d{1,2})?)\\s*$", Pattern.CASE_INSENSITIVE);

 static final class Bill {
  LocalDate date; final List<OcrParse.Entry> items = new ArrayList<>(); long gst; String merchant = ""; int rows;
  /** What the paper says, so the app can compare instead of guessing: printed total, discounts, rounding. */
  long total, discount, roundOff, charges; boolean totalFound;
  /** How many amount cells carried a currency mark, and whether this paper shows enough signs of being a bill. */
  int currency; boolean evidence;
  /** True when the paper looks like a bill but its total is not in the photo, which is a retake, not a refusal. */
  boolean truncated;
  /** Every line that looked like a total, strongest first, so the sheet can ask instead of guessing. */
  final List<Long> candidates = new ArrayList<>();
  /** What is missing, in his words, when it does not look like a bill. */
  String missing() {
   StringBuilder s = new StringBuilder();
   if (!totalFound) s.append(L.t("no total line"));
   if (currency == 0) s.append(s.length() > 0 ? ", " + L.t("no rupee sign on any amount") : L.t("no rupee sign on any amount"));
   if (merchant.isEmpty()) s.append(s.length() > 0 ? ", " + L.t("no shop name") : L.t("no shop name"));
   return s.length() == 0 ? L.t("nothing that says this is a bill") : s.toString();
  }
  /** Items plus GST minus discounts and rounding, against the printed total. Zero when there is no total to compare with. */
  long difference() { if (!totalFound || items.isEmpty()) return 0; long sum = gst + charges - discount + roundOff; for (OcrParse.Entry e : items) sum += e.amount; return sum - total; }
 }

 static void open(MainActivity a) {
  LinearLayout c = Sheets.sheetBody(a, "Scan a bill");
  TextView t = Ui.text(a, "Take a photo of a supermarket or mall bill, or pick one from your gallery. Hisab reads the items on this phone, sorts each into a category and adds them as expenses. GST on the bill is picked up and totalled. Nothing is uploaded anywhere.", 14.5f, Ui.muted, false);
  c.addView(t);
  TextView cam = Ui.button(a, "Take a photo", true); c.addView(cam, Ui.lpm(-1, -2, 0, 16, 0, 0));
  TextView pick = Ui.button(a, "Pick from gallery", false); c.addView(pick, Ui.lpm(-1, -2, 0, 10, 0, 0));
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  sweepOldScans(a);
  Ui.tap(cam, () -> {
   /* The camera writes into the app's own cache, not into external app storage: a process death during a scan left
      a plain JPEG where a file manager could browse it, and this file is deleted once it has been read. */
   File dir = new File(a.getCacheDir(), "scans"); dir.mkdirs();
   File f = new File(dir, "scan-" + System.currentTimeMillis() + ".jpg");
   Uri out = androidx.core.content.FileProvider.getUriForFile(a, "in.aicon.hisab.pro.fileprovider", f);
   Intent cap = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).putExtra(android.provider.MediaStore.EXTRA_OUTPUT, out).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   a.request(cap, d -> { a.close(ref[0]); scan(a, Uri.fromFile(f), f); });
  });
  Ui.tap(pick, () -> {
   Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
   a.request(i, d -> {
    if (d == null) return;
    /* Several pages of one bill, or a few bills at once: all of them are read into one review sheet. */
    java.util.List<Uri> uris = new java.util.ArrayList<>();
    android.content.ClipData cd = d.getClipData();
    if (cd != null) for (int k = 0; k < cd.getItemCount(); k++) if (cd.getItemAt(k).getUri() != null) uris.add(cd.getItemAt(k).getUri());
    if (uris.isEmpty() && d.getData() != null) uris.add(d.getData());
    if (uris.isEmpty()) return;
    a.close(ref[0]); scanAll(a, uris, null);
   }, null, "bill-photo");
  });
  ref[0] = Sheets.show(a, c);
 }

 /** A photo that is not a bill gets no review sheet: what it could not find, the lines it did read, and another go. */
 static void retry(MainActivity a, String why, String lines, OcrDiag.Run run) {
  LinearLayout c = Sheets.sheetBody(a, L.t("Scan a bill photo"));
  String msg = why.isEmpty() ? L.t("the reader found no bill items") : why;
  c.addView(Ui.styled(a, msg, 15, Ui.ink, false), Ui.lpm(-1, -2, 0, 0, 0, 10));
  if (lines != null && !lines.isEmpty()) {
   TextView l = Ui.styled(a, lines, 12.5f, Ui.muted, false); l.setPadding(0, 0, 0, Ui.dp(14));
   c.addView(l, Ui.lpm(-1, -2, 0, 0, 0, 0));
  }
  TextView again = Ui.button(a, "Take another photo", true); c.addView(again, Ui.lpm(-1, -2, 0, 12, 0, 0));
  TextView close = Ui.button(a, "Close", false); c.addView(close, Ui.lpm(-1, -2, 0, 8, 0, 0));
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  Ui.tap(again, () -> { a.close(ref[0]); open(a); });
  Ui.tap(close, () -> a.close(ref[0]));
  ref[0] = Sheets.show(a, c);
 }

 /** Removes scan files a killed process left behind. They are only ever a hand-off to the camera. */
 static void sweepOldScans(MainActivity a) {
  try {
   File dir = new File(a.getCacheDir(), "scans"); File[] all = dir.listFiles();
   long cut = System.currentTimeMillis() - 24L * 60 * 60 * 1000;
   if (all != null) for (File f : all) if (f.isFile() && f.lastModified() < cut) f.delete();
  } catch (Throwable ignored) { }
 }

 static void scan(MainActivity a, Uri u, File temp) { scanAll(a, java.util.Collections.singletonList(u), temp); }

 /** Several photos in one go: the pages of one bill, or a few bills. One review sheet at the end. */
 static void scanAll(MainActivity a, java.util.List<Uri> uris, File temp) {
  a.toast(uris.size() > 1 ? L.t("Reading the photos…") : "Reading the bill…", null);
  new java.util.concurrent.ThreadPoolExecutor(1, 1, 0, java.util.concurrent.TimeUnit.SECONDS, new java.util.concurrent.LinkedBlockingQueue<Runnable>()).execute(() -> {
   OcrDiag.Run d = OcrDiag.begin();
   d.modelsOk = LocalOcr.ready(a);
   d.detBytes = AiModels.file(a, AiModels.OCR[0]).length();
   d.recBytes = AiModels.file(a, AiModels.OCR[1]).length();
   OcrParse.Result done = new OcrParse.Result();
   int failed = 0; boolean modelPending = false;
   String stage = "", error = "";
   for (Uri u : uris) try {
    Bitmap bmp = OcrImport.decode(a, u);
    if (bmp == null) { failed++; stage = "that photo could not be opened"; error = OcrImport.lastDecodeError; }
    else {
     d.decodeW = bmp.getWidth(); d.decodeH = bmp.getHeight();
     List<OcrParse.El> els = OcrImport.ocr(a, bmp);
     d.reader = OcrEngine.lastUsed;
     Bill b = parse(els, bmp.getWidth(), LocalDate.now());
     d.rows = b.rows; d.items = b.items.size();
     if (!b.items.isEmpty() && !b.evidence) {
      failed++;
      stage = b.truncated
       ? L.t("the bottom of the bill is not in the photo: the total line is missing. Take another photo with the whole bill in frame.")
       : L.t("this does not look like a bill") + ": " + b.missing();
      /* The lines it did read, so he can see at once that it was the wrong photo. */
      StringBuilder seen = new StringBuilder();
      List<List<OcrParse.El>> rr = OcrParse.rows(els, bmp.getWidth());
      for (int i2 = 0; i2 < Math.min(10, rr.size()); i2++) seen.append(join(rr.get(i2))).append('\n');
      error = seen.toString().trim();
     } else if (b.items.isEmpty()) {
      failed++;
      stage = els.isEmpty() ? "the reader found no text on this photo" : "the reader read " + els.size() + " lines but found no bill items";
     } else {
      OcrParse.Day day = new OcrParse.Day(); day.day = b.date.toString(); day.label = Fmt.dayLabel(day.day) + (b.merchant.isEmpty() ? "" : " · " + b.merchant);
      for (OcrParse.Entry e : b.items) { e.day = day.day; day.entries.add(e); }
      done.days.add(day);
      done.gst += b.gst; done.billTotal += b.total; done.billDifference += b.difference(); done.billTotalFound |= b.totalFound;
     }
    }
   } catch (Exception e) {
    failed++;
    if (OcrImport.modelBusy(e)) { modelPending = true; stage = "the reader is not downloaded"; }
    else stage = e instanceof LocalOcr.SessionFailed ? "the reader could not start on this phone" : "the reader failed on this photo";
    error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
   }
   d.stage = stage; d.error = error; d.log();
   if (temp != null) temp.delete();
   OcrParse.Result r = done; int f = failed; boolean mp = modelPending; OcrDiag.Run run = d;
   final String stageF = stage, errorF = error;
   a.runOnUiThread(() -> {
    /* The reader is a one-time download. Nothing was downloading before, so offer it here and scan again after. */
    if (mp && r.count() == 0) { OcrSettings.ensure(a, () -> scan(a, uris.get(0), null)); return; }
    if (r.count() == 0) { retry(a, stageF, errorF, run); return; }
    OcrImport.review(a, r, 1, f);
   });
  });
 }

 /** Pure parse of OCR lines from a printed bill. Unit-tested without Android. */
 static Bill parse(List<OcrParse.El> els, int width, LocalDate today) {
  Bill b = new Bill(); b.date = today; boolean foundDate = false;
  List<List<OcrParse.El>> rows = OcrParse.rows(els, width);
  b.rows = rows.size();
  int end = rows.size();
  for (int i = 0; i < rows.size(); i++) {
   if (TOTAL_WORD.matcher(join(rows.get(i))).find() && trailingAmount(rows.get(i)) > 0) { end = i; break; }
  }
  OcrParse.Entry last = null; int lastBottom = -(1 << 20);
  int gapMax = Math.max(10, width / 25);
  for (int i = 0; i < end; i++) {
   List<OcrParse.El> row = rows.get(i);
   String line = join(row);
   if (!foundDate) { LocalDate d = dateOn(row, today); if (d != null) { b.date = d; foundDate = true; } }
   if (i < 4 && b.merchant.isEmpty() && line.matches(".*\\p{L}{3}.*") && trailingAmount(row) <= 0 && !SKIP_WORD.matcher(line).find()) b.merchant = line.length() > 40 ? line.substring(0, 40) : line;
   long amt = trailingAmount(row);
   if (amt > 0 && CURRENCY.matcher(row.get(row.size() - 1).text).find()) b.currency++;
   if (amt <= 0) {
    /* A long item name wraps onto the next line ("Walnuts 5% Tax" then "Item"): it belongs to the item above it. */
    if (last != null && !SKIP_ROW.matcher(line).find() && line.matches(".*\\p{L}.*") && rowTop(row) - lastBottom <= gapMax && last.title.length() < 70) last.title = (last.title + " " + line).trim();
    continue;
   }
   if (SKIP_ROW.matcher(line).find()) continue;
   String title = withoutTrailingAmount(titleOf(row));
   if (title.isEmpty() || !title.matches(".*\\p{L}.*")) {
    /* A pharmacy bill prints the net amount on its own line under the item, and that is the amount he paid. */
    if (last != null && !title.matches(".*\\p{L}.*") && rowTop(row) - lastBottom <= gapMax) last.amount = amt;
    continue;
   }
   if (title.length() > 60) title = title.substring(0, 60);
   last = new OcrParse.Entry(title, amt, "");
   lastBottom = rowBottom(row);
   b.items.add(last);
   if (b.items.size() >= 80) break;
  }
  long split = 0, summary = 0, breakup = 0; List<long[]> cands = new ArrayList<>();
  for (List<OcrParse.El> row : rows) {
   long amt = trailingAmount(row);
   if (amt <= 0) continue;
   String low = join(row).toLowerCase(Locale.ROOT);
   /* A discount or a rounding line is part of what the paper adds up to, so it is kept rather than dropped as a header. */
   if (low.matches(".*\\b(discount|disc\\.?|less|savings|offer|scheme)\\b.*")) { b.discount += amt; continue; }
   if (low.matches(".*\\b(round ?(off|ed)|rounding)\\b.*")) { b.roundOff += amt; continue; }
   /* A service charge is on the bill but is not an item and is not GST, so it is kept apart and counted in the check. */
   if (low.matches(".*(service charge|service tax|packing charge|delivery charge|container charge|parcel charge).*")) { b.charges += amt; continue; }
   if (low.matches(".*\\b(cgst|sgst|utgst|igst)\\b.*")) split += amt;
   else if (low.matches(".*\\b(total tax|total gst|gst total|tax total|gst amount|tax amount)\\b.*")) summary = Math.max(summary, amt);
   else if (low.matches(".*gst\\s*[@(].*")) breakup += amt;
   /* The biggest number on the page is not always what he pays: a supermarket prints an MRP total above the
      grand total. The strongest total line wins, and a later line of the same strength beats an earlier one. */
   int rank = totalRank(low);
   if (rank > 0) cands.add(new long[]{amt, rank});
  }
  b.gst = summary > 0 ? summary : (split > 0 ? split : breakup);
  /* The total is chosen once the items, the tax and the charges are known, because that is what it is checked against. */
  chooseTotal(b, cands);
  /* A fuel receipt is one line and one amount: there are no item rows to read, and the entry is the bill itself. */
  if (b.items.isEmpty() && b.totalFound) b.items.add(new OcrParse.Entry(b.merchant.isEmpty() ? L.t("Bill") : b.merchant, b.total, ""));
  /* A bill has a total. Anything else - a score board, a menu, a poster - can produce rows with amounts on them, and a
     wrong number that looks plausible is the worst thing this app can write into the ledger. */
  b.evidence = b.totalFound && (b.currency > 0 || foundDate || !b.merchant.isEmpty());
  /* A phone photo can cut the bottom of the bill off, and then there is no total line to find. That is a retake,
     not a refusal: it has a shop name, a date or a rupee sign and item rows. A poster has none of those. */
  boolean dateWord = false;
  for (List<OcrParse.El> r2 : rows) if (join(r2).toLowerCase(Locale.ROOT).matches(".*\\bdate\\b.*")) { dateWord = true; break; }
  b.truncated = !b.totalFound && b.items.size() >= 2 && (b.currency > 0 || foundDate || dateWord);
  return b;
 }

 /** The total is the line whose number agrees with the items, the charges and the tax. A subtotal never wins while
  * the grand total agrees, and when nothing agrees the sheet is told so rather than a wrong number being chosen. */
 static void chooseTotal(Bill b, List<long[]> cands) {
  long items = 0; for (OcrParse.Entry e : b.items) items += e.amount;
  long expected = items + b.gst + b.charges - b.discount + b.roundOff;
  long best = 0; int bestRank = 0; boolean agreed = false;
  for (long[] c : cands) {
   boolean ok = Math.abs(expected - c[0]) <= 100;
   if (ok && (!agreed || c[1] > bestRank)) { agreed = true; best = c[0]; bestRank = (int) c[1]; }
  }
  if (!agreed) for (long[] c : cands) if (c[1] > bestRank) { bestRank = (int) c[1]; best = c[0]; }
  if (bestRank > 0) { b.total = best; b.totalFound = true; }
  /* Strongest first, so the sheet can offer them if he wants to pick. */
  cands.sort((x, y) -> Long.compare(y[1], x[1]));
  for (long[] c : cands) if (!b.candidates.contains(c[0])) b.candidates.add(c[0]);
 }

 /** How strongly a line claims to be the amount he pays: 3 a grand total, 2 a plain total, 1 a subtotal, 0 not one. */
 static int totalRank(String low) {
  if (low.matches(".*\\b(mrp total|total mrp|total savings|total saving|total tax|total qty|total quantity|total items|total discount|total amount saved|total mrp value)\\b.*")) return 0;
  if (low.matches(".*\\b(grand total|net amount|net payable|amount payable|bill amount|total payable|to pay|payable)\\b.*")) return 3;
  if (low.matches(".*\\bsub ?total\\b.*")) return 1;
  if (low.matches(".*\\btotal\\b.*")) return 2;
  return 0;
 }

 static String join(List<OcrParse.El> row) {
  StringBuilder s = new StringBuilder();
  for (OcrParse.El e : row) { if (s.length() > 0) s.append(' '); s.append(e.text.trim()); }
  return s.toString();
 }

 /** The reader often glues a label and its amount into one cell: "NAIL 2 INCH 40", "SCREW 1 INCH 35.50". */
 private static final Pattern TRAILING_AMOUNT = Pattern.compile("(?:₹|rs\\.?)?\\s*((?:\\d{1,3}(?:,\\d{2,3})*|\\d+)(?:[.,]\\d{1,2})?)\\s*$", Pattern.CASE_INSENSITIVE);

 /** A number at the end of a cell, with a thousands comma or a decimal comma read the way the paper meant it. */
 static long amountAtEnd(String cell) {
  if (cell == null) return 0;
  String whole = cell.trim();
  boolean currency = CURRENCY.matcher(whole).find();
  Matcher m = AMOUNT_CELL.matcher(whole);
  if (m.find()) {
   String num = m.group(1);
   if (!currency && looksLikeCode(num)) return 0;
   return OcrParse.amountMinor(grouped(num));
  }
  /* A date or a bill number ends in digits too, and neither is money. */
  if (whole.contains(":") || whole.contains("/")) return 0;
  Matcher t = TRAILING_AMOUNT.matcher(whole);
  if (!t.find()) return 0;
  String num = t.group(1);
  if (!currency && looksLikeCode(num)) return 0;
  return OcrParse.amountMinor(grouped(num));
 }

 /** Six or more digits and no decimal point is a PIN code, a phone number or a bill number, not an amount. */
 private static boolean looksLikeCode(String num) {
  String d = num.replace(",", "").trim();
  return d.indexOf('.') < 0 && d.length() >= 6;
 }

 /** In a bill, a comma groups thousands: 1,234 and 1,23,456 are both grouping. Only a lone comma with one or two
  *  digits after it, and nothing else, is read as a decimal comma. */
 private static String grouped(String num) {
  String n = num.trim();
  if (n.matches("\\d{1,3}(?:,\\d{3})+(?:[.]\\d{1,2})?") || n.matches("\\d{1,2}(?:,\\d{2})+,\\d{3}(?:[.]\\d{1,2})?")) return n;
  return n.replace(',', '.');
 }

 /** The same number taken off the name, so an item is not called "NAIL 2 INCH 40". */
 static String withoutTrailingAmount(String cell) {
  if (cell == null) return "";
  if (cell.contains(":") || cell.contains("/")) return cell;
  Matcher t = TRAILING_AMOUNT.matcher(cell);
  if (!t.find()) return cell;
  String head = cell.substring(0, t.start()).trim();
  return head.isEmpty() ? cell : head;
 }

 static long trailingAmount(List<OcrParse.El> row) {
  if (row.isEmpty()) return 0;
  return amountAtEnd(row.get(row.size() - 1).text.trim());
 }

 /** The item name: every segment except the amount, minus the serial number, quantity and unit price columns. */
 static String titleOf(List<OcrParse.El> row) {
  /* One cell holding both the name and the amount: the reader glued the line together. */
  if (row.size() == 1) return withoutTrailingAmount(row.get(0).text.trim());
  StringBuilder s = new StringBuilder();
  for (int i = 0; i + 1 < row.size(); i++) {
   String t = row.get(i).text.trim();
   if (t.isEmpty() || numberCell(t)) continue;
   if (s.length() > 0) s.append(' ');
   s.append(t);
  }
  return s.toString().trim();
 }

 /** A column that is a serial number, a quantity or a unit price, so it is not part of the item name. */
 static boolean numberCell(String t) {
  return AMOUNT_CELL.matcher(t).matches() || t.matches("\\d{1,3}") || t.matches("[xX*]\\s*\\d{1,3}");
 }

 static int rowTop(List<OcrParse.El> row) { int v = Integer.MAX_VALUE; for (OcrParse.El e : row) v = Math.min(v, e.top); return v; }

 static int rowBottom(List<OcrParse.El> row) { int v = 0; for (OcrParse.El e : row) v = Math.max(v, e.bottom); return v; }

 static LocalDate dateOn(List<OcrParse.El> row, LocalDate today) {
  for (OcrParse.El e : row) {
   LocalDate d = AnyCsv.parseDate(e.text.trim(), today);
   if (d != null) return d;
  }
  return null;
 }
}
