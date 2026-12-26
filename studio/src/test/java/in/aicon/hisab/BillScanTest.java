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
}
