/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.Test;

/**
 * The five test bills as the phone's reader actually returned them on 26 December, not as tidy text.
 * Rows are the reader's own: merged names, per-unit MRP, a service charge line, and a photo that cut the
 * bottom of the page off. This is the shape the parser has to survive.
 */
public class PhoneReaderBillsTest {
 static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

 static List<OcrParse.El> rows(String[][] lines) {
  List<OcrParse.El> els = new ArrayList<>(); int top = 40;
  for (String[] segs : lines) {
   int left = 40;
   for (String seg : segs) { els.add(new OcrParse.El(seg, left, top, left + seg.length() * 20, top + 40)); left += seg.length() * 20 + 120; }
   top += 70;
  }
  return els;
 }

 /** Restaurant: a subtotal and a total on the same page, and a service charge line. */
 @Test public void restaurantPicksTheTotalThatAddsUp() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"KAVERI SPICE HOUSE"}, {"14, Temple Street, Coimbatore"}, {"Date: 26/12/2026"},
   {"VEG THALI", "1", "260.00"}, {"PANEER BUTTER MASALA", "1", "320.00"},
   {"JEERA RICE", "1", "140.00"}, {"LIME SODA", "2", "120.00"},
   {"SUB TOTAL", "840.00"}, {"SERVICE CHARGE 5%", "42.00"}, {"CGST 2.5%", "21.00"},
   {"SGST 2.5%", "21.00"}, {"TOTAL", "\u20b9 924.00"},
  }), 1200, TODAY);
  assertEquals("the total must be the one the items add up to, not the subtotal", 92400L, b.total);
  assertEquals("the service charge is not tax", 4200L, b.charges);
  assertEquals("and the tax is the two halves", 4200L, b.gst);
  assertEquals("so the bill adds up", 0L, b.difference());
  assertTrue(b.evidence);
 }

 /** Pharmacy: MRP on the item line, the net on the line under it, then a discount and a net total. */
 @Test public void pharmacyReconcilesToTheNetAmount() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"AAROGYA MEDICALS"}, {"Shop 3, Green Park, Pune"}, {"Date: 26/12/2026"},
   {"PARACETAMOL 650MG 10T", "MRP", "45.00"}, {"2", "90.00"},
   {"COUGH SYRUP 100ML", "MRP", "165.00"}, {"1", "165.00"},
   {"VITAMIN D3 60K 4TAB", "MRP", "120.00"}, {"1", "120.00"},
   {"GROSS AMOUNT", "375.00"}, {"DISCOUNT 10%", "-37.50"},
   {"NET AMOUNT", "\u20b9 337.50"}, {"YOU SAVED", "\u20b9 37.50"},
  }), 1200, TODAY);
  assertEquals("the net amount is what he paid", 33750L, b.total);
  assertEquals("three items at the net price, not the unit MRP", 37500L, sum(b));
  assertEquals("with the discount counted once", 0L, b.difference());
 }

 /** Supermarket: the MRP total is the biggest number on the page and must not be taken as the total. */
 @Test public void supermarketNeverTakesTheMrpTotal() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"SHRINIDHI SUPER BAZAAR"}, {"MG Road, Kalyan Nagar, Bengaluru"}, {"Date: 26/12/2026"},
   {"RICE SONA MASOORI 5KG", "1", "349.00"}, {"ATTA WHOLE WHEAT 10KG", "1", "485.00"},
   {"MILK TONED 1L", "2", "62.00"},
   {"SUBTOTAL", "896.00"}, {"CGST 2.5%", "22.40"}, {"SGST 2.5%", "22.40"},
   {"GRAND TOTAL", "\u20b9 940.80"}, {"MRP TOTAL", "\u20b9 1,480.00"},
  }), 1200, TODAY);
  assertEquals("the grand total, not the MRP total", 94080L, b.total);
  assertEquals("and it adds up", 0L, b.difference());
 }

 /** Supermarket as his phone merged two item names into one line: the total is still right, the row is shown as it came. */
 @Test public void aMergedItemRowDoesNotBreakTheTotal() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"SHRINIDHI SUPER BAZAAR"}, {"Date: 26/12/2026"},
   {"RICE SONA MASOORI 5KG", "1", "349.00"},
   {"MILK TONED 1L ATTA WHOLE WHEAT 10KG HN", "485.00"},
   {"62.00"},
   {"GRAND TOTAL", "\u20b9 940.80"}, {"MRP TOTAL", "\u20b9 1,480.00"},
  }), 1200, TODAY);
  assertEquals("the total survives a merged row", 94080L, b.total);
  assertTrue("and there are entries to review", b.items.size() >= 2);
  assertTrue("a row that does not add up is flagged, not silently accepted", b.difference() != 0);
 }

 /** Hardware: the phone cut the bottom off, so there is no total line at all. That is a retake, not a refusal. */
 @Test public void aCutOffPhotoAsksForAnotherPhotoNotARefusal() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"SREE LAKSHMI HARDWARE & STATIONERY"}, {"No 7, Old Market Road, Thrissur"}, {"Date: 26/12/2026"},
   {"NAIL 2 INCH", "40"}, {"SCREW 1 INCH", "35.50"}, {"HINGE 2 NO", "110"},
   {"HACKSAW BLADE", "45"}, {"PVC PIPE 1 INCH", "185.40"}, {"INSULATION TAPE", "20"},
  }), 1200, TODAY);
  assertFalse("no total means no review sheet", b.evidence);
  assertTrue("but it must be told apart from a poster: this is a bill with its bottom cut off", b.truncated);
 }

 /** A poster is still not a bill: no total, no shop, no date, no rupee sign. */
 @Test public void aPosterIsStillNotABill() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"MUTAWASSITHA INSTITUTIONAL SCORE BOARD"},
   {"Madeenathunnoor", "35"}, {"Ma'deen School of Excellence", "43"}, {"Darul Huda Islamic Academy", "28"},
  }), 1200, TODAY);
  assertFalse(b.evidence);
  assertFalse("a poster is a refusal, not a cut-off photo", b.truncated);
 }

 /** Fuel: one line, one amount. */
 @Test public void aOneLineFuelBillBecomesOneEntry() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"SUNPETRO FUEL STATION"}, {"Date: 26/12/2026"}, {"PETROL 12.45 L @ 106.31 /L"},
   {"TOTAL", "\u20b9 1,323.56"}, {"UPI", "\u20b9 1,323.56"},
  }), 1200, TODAY);
  assertTrue(b.evidence);
  assertEquals(132356L, b.total);
  assertEquals("the bill itself is the entry", 1, b.items.size());
 }

 static long sum(BillScan.Bill b) { long s = 0; for (OcrParse.Entry e : b.items) s += e.amount; return s; }

 /** Exactly what his phone returned for the hardware bill: every row is one glued line, and the bottom is cut off. */
 @Test public void theHardwareBillAsHisPhoneReturnedIt() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"SREE LAKSHMI HARDWARE & STATIONERY"}, {"No 7, Old Market Road, Thrissur"},
   {"GSTIN: 32ABCDE7890S1Z4"}, {"Date: 26/12/2026"},
   {"NAIL 2 INCH 40"}, {"SCREW 1 INCH 35.50"}, {"HINGE 2 NO 110"}, {"HACKSAW BLADE 45"},
   {"PVC PIPE 1 INCH 185,40"}, {"INSULATION TAPE 20"},
  }), 1200, TODAY);
  assertEquals("every glued row the reader returned is an item", 6, b.items.size());
  assertEquals("a decimal comma is a decimal point", 18540L, b.items.get(4).amount);
  assertEquals("and the name keeps no amount", "PVC PIPE 1 INCH", b.items.get(4).title);
  assertTrue("with no total line it asks for another photo, it does not refuse the bill", b.truncated);
  assertFalse(b.evidence);
 }

 /** The supermarket row as his phone merged it: two names in one cell, the amounts in separate cells. */
 @Test public void theSupermarketMergedRowAsHisPhoneReturnedIt() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"SHRINIDHI SUPER BAZAAR"}, {"Date: 26/12/2026"},
   {"RICE SONA MASOORI 5KG 349.00"},
   {"MILK TONED 1L ATTA WHOLE WHEAT 10KG HN 485.00", "62.00"},
   {"GRAND TOTAL", "\u20b9 940.80"}, {"MRP TOTAL", "\u20b9 1,480.00"},
  }), 1200, TODAY);
  assertEquals("the grand total, never the MRP total", 94080L, b.total);
  assertTrue("the merged row still gives entries", b.items.size() >= 2);
 }

 /** The restaurant total as his phone read it: the amount glued to the label. */
 @Test public void theRestaurantTotalGluedToItsLabel() {
  BillScan.Bill b = BillScan.parse(rows(new String[][]{
   {"KAVERI SPICE HOUSE"}, {"Date: 26/12/2026"},
   {"VEG THALI", "1", "260.00"}, {"PANEER BUTTER MASALA", "1", "320.00"},
   {"JEERA RICE", "1", "140.00"}, {"LIME SODA", "2", "120.00"},
   {"SUB TOTAL 840.00"}, {"SERVICE CHARGE 5% 42.00"}, {"CGST 2.5% 21.00"},
   {"SGST 2.5% 21.00"}, {"TOTAL \u20b9 924.00"},
  }), 1200, TODAY);
  assertEquals("the total, not the subtotal", 92400L, b.total);
  assertEquals("and it adds up", 0L, b.difference());
 }
}
