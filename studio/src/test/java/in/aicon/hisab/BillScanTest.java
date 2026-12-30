/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.*;

public class BillScanTest {
 static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

 static List<OcrParse.El> bill(String[][] lines) {
  List<OcrParse.El> els = new ArrayList<>(); int top = 40;
  for (String[] segs : lines) { int left = 40; for (String seg : segs) { els.add(new OcrParse.El(seg, left, top, left + seg.length() * 20, top + 40)); left += seg.length() * 20 + 120; } top += 70; }
  return els;
 }

 @Test public void supermarketBill() {
  List<OcrParse.El> els = bill(new String[][]{
   {"FRESH MART SUPERSTORE"},
   {"24/11/2026", "18:42"},
   {"RICE 5KG", "349.00"},
   {"ATTA 10KG", "485.00"},
   {"MILK 1L", "62.00"},
   {"CGST 2.5%", "22.40"},
   {"SGST 2.5%", "22.40"},
   {"GRAND TOTAL", "940.80"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(3, b.items.size());
  assertEquals("RICE 5KG", b.items.get(0).title);
  assertEquals(34900, b.items.get(0).amount);
  assertEquals(48500, b.items.get(1).amount);
  assertEquals(6200, b.items.get(2).amount);
  assertEquals(4480, b.gst);
  assertEquals("2026-11-24", b.date.toString());
  assertEquals("FRESH MART SUPERSTORE", b.merchant);
 }

 /** The defect from a real GST bill: 5725.82 used to be read as 725.82, and 5453.16 as 453.16. */
 @Test public void plainFourDigitAmountsKeepEveryDigit() {
  List<OcrParse.El> els = bill(new String[][]{
   {"SREE STORES"},
   {"22/11/2026"},
   {"CEMENT BAG", "1250.50"},
   {"STEEL ROD", "4475.32"},
   {"SUBTOTAL", "5725.82"},
   {"GRAND TOTAL", "5725.82"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(2, b.items.size());
  assertEquals(125050, b.items.get(0).amount);
  assertEquals(447532, b.items.get(1).amount);
  assertEquals("the total keeps its leading digit", 572582, b.total);
  assertTrue(b.totalFound);
  assertTrue("and the subtotal is offered as it was read: " + b.candidates, b.candidates.contains(572582L));
 }

 /** Five and six digit amounts, with the grouping a bill actually prints. */
 @Test public void fiveAndSixDigitAmountsWithCommas() {
  List<OcrParse.El> els = bill(new String[][]{
   {"TOOLS AND SPARES"},
   {"21/11/2026"},
   {"MACHINE PART", "1,23,456.00"},
   {"GRAND TOTAL", "1,23,456.00"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(1, b.items.size());
  assertEquals(12345600, b.items.get(0).amount);
  assertEquals(12345600, b.total);

  List<OcrParse.El> els2 = bill(new String[][]{
   {"TOOLS AND SPARES"},
   {"21/11/2026"},
   {"DRILL BIT", "12,345.00"},
   {"TOTAL", "12,345.00"},
  });
  BillScan.Bill b2 = BillScan.parse(els2, 1200, TODAY);
  assertEquals(1234500, b2.items.get(0).amount);
  assertEquals(1234500, b2.total);
 }

 /** A PIN code in the address is not an item, and never a one rupee one. */
 @Test public void aPinCodeIsNotAnItem() {
  List<OcrParse.El> els = bill(new String[][]{
   {"SREE STORES"},
   {"THIRUVANANTHAPURAM", "695001"},
   {"22/11/2026"},
   {"SOAP", "40.00"},
   {"GRAND TOTAL", "40.00"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(1, b.items.size());
  assertEquals("SOAP", b.items.get(0).title);
  assertEquals(4000, b.items.get(0).amount);
  assertEquals(4000, b.total);
 }

 /** With a rupee sign in front of it, six bare digits are money. */
 @Test public void aCurrencyMarkMakesSixBareDigitsMoney() {
  List<OcrParse.El> els = bill(new String[][]{
   {"SREE STORES"},
   {"22/11/2026"},
   {"CEMENT", "\u20b9123456"},
   {"GRAND TOTAL", "\u20b9123456"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(1, b.items.size());
  assertEquals(12345600, b.items.get(0).amount);
  assertEquals(12345600, b.total);
 }

 @Test public void keepsItemsWhoseNamesMentionTax() {
  List<OcrParse.El> els = bill(new String[][]{
   {"SAMPLE STORE"},
   {"SN", "Item", "Qty", "Price", "Amt"},
   {"1", "Almond Pack 5% Tax", "1", "200.00", "210.00"},
   {"Item"},
   {"2", "Soap Bar", "2", "50.00", "100.00"},
   {"3", "Cashew 12% Tax", "1", "150.00", "168.00"},
   {"Subtotal", "3", "478.00"},
   {"IGST at 5%", "10.00"},
   {"TOTAL", "488.00"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(3, b.items.size());
  assertEquals("Almond Pack 5% Tax Item", b.items.get(0).title);
  assertEquals(21000, b.items.get(0).amount);
  assertEquals("Soap Bar", b.items.get(1).title);
  assertEquals(10000, b.items.get(1).amount);
  assertEquals("Cashew 12% Tax", b.items.get(2).title);
  assertEquals(16800, b.items.get(2).amount);
  assertEquals(1000, b.gst);
 }

 @Test public void gstSummaryLineWins() {
  List<OcrParse.El> els = bill(new String[][]{
   {"CITY MALL"},
   {"SHIRT", "999.00"},
   {"TOTAL GST", "49.95"},
   {"CGST", "24.98"},
   {"SGST", "24.97"},
   {"TOTAL", "1048.95"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(1, b.items.size());
  assertEquals(4995, b.gst);
 }

 @Test public void skipsPaymentAndNoise() {
  List<OcrParse.El> els = bill(new String[][]{
   {"23-11-2026"},
   {"BREAD", "45.00"},
   {"CASH", "50.00"},
   {"CHANGE", "5.00"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertEquals(1, b.items.size());
  assertEquals("BREAD", b.items.get(0).title);
  assertEquals("2026-11-23", b.date.toString());
 }

 /** His case: a score board poster. Amounts on the right, no total, no rupee sign, no date. It must not become a bill. */
 @Test public void aScoreBoardIsNotABill() {
  List<OcrParse.El> els = bill(new String[][]{
   {"MUTAWASSITHA INSTITUTIONAL SCORE BOARD"},
   {"Madeenathunnoor", "35"},
   {"Ma'deen School of Excellence", "43"},
   {"Darul Huda Islamic Academy", "28"},
   {"Madeenathunnoor", "31"},
  });
  BillScan.Bill b = BillScan.parse(els, 1200, TODAY);
  assertFalse("a score board has no total, no currency and no shop, so it is not a bill", b.evidence);
  assertTrue("and it says what it could not find", b.missing().length() > 0);
 }

 /** A real bill passes the same check. */
 @Test public void aRealBillPassesTheEvidenceCheck() {
  List<OcrParse.El> els = bill(new String[][]{
   {"FRESH MART SUPERSTORE"},
   {"24/11/2026", "18:42"},
   {"RICE 5KG", "349.00"},
   {"GRAND TOTAL", "940.80"},
  });
  assertTrue(BillScan.parse(els, 1200, TODAY).evidence);
 }

 /** A name that is an institution is not a product: no category invented from it. */
 @Test public void anInstitutionNameGetsNoCategory() {
  org.junit.Assert.assertEquals("Other", OcrImport.guessCategory("Madeenathunnoor", null));
  org.junit.Assert.assertEquals("Other", OcrImport.guessCategory("Ma'deen School of Excellence", null));
 }

 /** The five bills made for his scanner test, line for line: each must be accepted and add up. */
 @Test public void theFiveTestBillsAddUp() {
  String[][][] bills = {
   {{"SHRINIDHI SUPER BAZAAR"}, {"MG Road, Kalyan Nagar, Bengaluru"}, {"GSTIN: 29ABCDE1234F1Z5"},
    {"Bill No: SSB/2026/11842"}, {"Date: 26/12/2026   Time: 18:42"}, {"ITEM", "QTY   RATE    AMOUNT"},
    {"RICE SONA MASOORI 5KG", "1", "349.00", "349.00"}, {"ATTA WHOLE WHEAT 10KG", "1", "485.00", "485.00"},
    {"MILK TONED 1L", "2", "31.00", "62.00"}, {"SUBTOTAL", "896.00"}, {"CGST 2.5%", "22.40"},
    {"SGST 2.5%", "22.40"}, {"ROUND OFF", "0.00"}, {"GRAND TOTAL", "\u20b9 940.80"},
    {"MRP TOTAL", "\u20b9 1,480.00"}, {"YOU SAVED", "\u20b9 539.20"}, {"CASH", "\u20b9 1,000.00"},
    {"CHANGE", "\u20b9 59.20"}},
   {{"KAVERI SPICE HOUSE"}, {"14, Temple Street, Coimbatore"}, {"GSTIN: 33PQRSX5678K1Z2"},
    {"Bill No: KSH-2291"}, {"Date: 26/12/2026   Time: 13:20"}, {"VEG THALI", "1", "260.00"},
    {"PANEER BUTTER MASALA", "1", "320.00"}, {"JEERA RICE", "1", "140.00"}, {"LIME SODA", "2", "120.00"},
    {"SUB TOTAL", "840.00"}, {"SERVICE CHARGE 5%", "42.00"}, {"CGST 2.5%", "21.00"},
    {"SGST 2.5%", "21.00"}, {"TOTAL", "\u20b9 924.00"}},
   {{"SUNPETRO FUEL STATION"}, {"NH 44, Devanahalli, Bengaluru"}, {"GSTIN: 29LMNOP9012Q1Z7"},
    {"Date: 26/12/2026   Time: 07:15"}, {"PETROL   12.45 L @ 106.31 /L"}, {"TOTAL", "\u20b9 1,323.56"},
    {"UPI", "\u20b9 1,323.56"}},
   {{"AAROGYA MEDICALS"}, {"Shop 3, Green Park, Pune"}, {"GSTIN: 27UVWXY3456R1Z9"},
    {"Bill No: AM/26/7741"}, {"Date: 26/12/2026"}, {"PARACETAMOL 650MG 10T", "MRP", "45.00"},
    {"2", "90.00"}, {"COUGH SYRUP 100ML", "MRP", "165.00"}, {"1", "165.00"},
    {"VITAMIN D3 60K 4TAB", "MRP", "120.00"}, {"1", "120.00"}, {"GROSS AMOUNT", "375.00"},
    {"DISCOUNT 10%", "-37.50"}, {"NET AMOUNT", "\u20b9 337.50"}, {"YOU SAVED", "\u20b9 37.50"}},
   {{"SREE LAKSHMI HARDWARE & STATIONERY"}, {"No 7, Old Market Road, Thrissur"},
    {"GSTIN: 32ABCDE7890S1Z4"}, {"Date: 26/12/2026"}, {"NAIL 2 INCH", "40"}, {"SCREW 1 INCH", "35.50"},
    {"HINGE 2 NO", "110"}, {"HACKSAW BLADE", "45"}, {"PVC PIPE 1 INCH", "185.40"},
    {"INSULATION TAPE", "20"}, {"ADHESIVE 100ML", "30"}, {"SAND PAPER 120 GRIT", "12"},
    {"WASHER SS", "8"}, {"BOLT 4 INCH", "26"}, {"TOTAL", "\u20b9 511.90"}},
  };
  long[] totals = {94080, 92400, 132356, 33750, 51190};
  int[] counts = {3, 4, 1, 3, 10};
  for (int i = 0; i < bills.length; i++) {
   BillScan.Bill b = BillScan.parse(bill(bills[i]), 1200, TODAY);
   String tag = "bill " + (i + 1);
   assertTrue(tag + " must be accepted as a bill", b.evidence);
   assertEquals(tag + " total", totals[i], b.total);
   assertEquals(tag + " items", counts[i], b.items.size());
   assertEquals(tag + " must add up", 0L, b.difference());
  }
 }
}
