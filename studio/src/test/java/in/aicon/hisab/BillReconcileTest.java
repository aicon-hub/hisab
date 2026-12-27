/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** M1: the scanned items are compared with the printed total, and discounts and rounding are kept, not dropped. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class BillReconcileTest {
 static final int W = 1000;

 static List<OcrParse.El> lines(String... rows) {
  List<OcrParse.El> out = new ArrayList<>(); int y = 20;
  for (String r : rows) {
   int cut = r.lastIndexOf(' ');
   String title = cut < 0 ? r : r.substring(0, cut), amount = cut < 0 ? "" : r.substring(cut + 1);
   out.add(new OcrParse.El(title, 20, y, 600, y + 20));
   if (!amount.isEmpty()) out.add(new OcrParse.El(amount, 800, y, 960, y + 20));
   y += 40;
  }
  return out;
 }

 @Test public void itemsAndGstAddUpToThePrintedTotal() {
  BillScan.Bill b = BillScan.parse(lines("Corner Store", "Rice 100.00", "Oil 250.50", "CGST 9% 31.50", "Grand Total 382.00"), W, LocalDate.of(2026, 12, 20));
  assertEquals(2, b.items.size());
  assertTrue("total should be read", b.totalFound);
  assertEquals(38200, b.total);
  assertEquals("items plus GST must match the printed total: " + b.difference(), 0, b.difference());
 }

 @Test public void aDiscountLineIsKeptAndCounted() {
  BillScan.Bill b = BillScan.parse(lines("Corner Store", "Rice 100.00", "Oil 250.50", "CGST 9% 31.50", "Discount 20.00", "Grand Total 362.00"), W, LocalDate.of(2026, 12, 20));
  assertEquals(2, b.items.size());
  assertEquals(2000, b.discount);
  assertEquals(0, b.difference());
 }

 @Test public void roundingIsKeptAndCounted() {
  BillScan.Bill b = BillScan.parse(lines("Corner Store", "Rice 100.00", "Round off 0.40", "Grand Total 100.40"), W, LocalDate.of(2026, 12, 20));
  assertEquals(1, b.items.size());
  assertEquals(40, b.roundOff);
  assertEquals(0, b.difference());
 }

 @Test public void aTotalThatDisagreesIsReportedNotHidden() {
  BillScan.Bill b = BillScan.parse(lines("Corner Store", "Rice 100.00", "Oil 250.50", "CGST 9% 31.50", "Grand Total 400.00"), W, LocalDate.of(2026, 12, 20));
  assertTrue("a mismatch must be visible to the caller: " + b.difference(), b.difference() != 0);
  assertEquals(-1800, b.difference());
 }

 /** The review screen shows the difference, and does not change any row to make it go away. */
 @Test public void theReviewScreenShowsTheDifference() throws Exception {
  MainActivity a = ShotTest.start(false);
  OcrParse.Result r = new OcrParse.Result();
  OcrParse.Day d = new OcrParse.Day(); d.day = "2026-12-20"; d.label = "20 Dec";
  OcrParse.Entry e = new OcrParse.Entry("Rice", 10000, d.day); d.entries.add(e);
  r.days.add(d); r.billTotal = 40000; r.billDifference = -1800; r.billTotalFound = true;
  OcrImport.review(a, r, 1, 0); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertNotNull("the sheet must say the bill disagrees", find(a.getWindow().getDecorView(), "but the bill says"));
  assertEquals("the rows are never changed to force a match", 10000, r.days.get(0).entries.get(0).amount);
 }

 static String find(android.view.View v, String text) {
  if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().contains(text)) return ((android.widget.TextView) v).getText().toString();
  if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { String r = find(g.getChildAt(i), text); if (r != null) return r; } }
  return null;
 }
 @Test public void noPrintedTotalMeansNoComparison() {
  BillScan.Bill b = BillScan.parse(lines("Corner Store", "Rice 100.00", "Oil 250.50"), W, LocalDate.of(2026, 12, 20));
  assertFalse(b.totalFound);
  assertEquals(0, b.difference());
 }
}
