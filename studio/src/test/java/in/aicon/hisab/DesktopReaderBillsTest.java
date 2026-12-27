/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The five test bills through the app's own reader path, run off-device: PP-OCRv6 small det + rec on onnxruntime,
 * exactly as LocalOcr does it, on the PNGs themselves. The fixtures are that recogniser's output, not hand-written
 * text: resources/reader/bill-N.json is one line per element with its box.
 */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class DesktopReaderBillsTest {
 static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

 static List<OcrParse.El> load(int bill) throws Exception {
  InputStream in = DesktopReaderBillsTest.class.getResourceAsStream("/reader/bill-" + bill + ".json");
  assertNotNull("fixture for bill " + bill, in);
  StringBuilder s = new StringBuilder();
  try (BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) { String l; while ((l = r.readLine()) != null) s.append(l); }
  JSONArray a = new JSONArray(s.toString());
  List<OcrParse.El> els = new ArrayList<>();
  for (int i = 0; i < a.length(); i++) {
   JSONObject o = a.getJSONObject(i);
   els.add(new OcrParse.El(o.getString("text"), o.getInt("left"), o.getInt("top"), o.getInt("right"), o.getInt("bottom")));
  }
  return els;
 }

 static BillScan.Bill parse(int bill) throws Exception { return BillScan.parse(load(bill), 1240, TODAY); }

 @Test public void theRealReaderBillOne() throws Exception { report(1, 94080, 3); }
 @Test public void theRealReaderBillTwo() throws Exception { report(2, 92400, 4); }
 @Test public void theRealReaderBillThree() throws Exception { report(3, 132356, 1); }
 @Test public void theRealReaderBillFour() throws Exception { report(4, 33750, 3); }
 @Test public void theRealReaderBillFive() throws Exception { report(5, 51190, 10); }

 static void report(int n, long total, int items) throws Exception {
  BillScan.Bill b = parse(n);
  System.out.println("READER bill " + n + ": items=" + b.items.size() + " total=" + b.total + " gst=" + b.gst + " charges=" + b.charges + " discount=" + b.discount + " diff=" + b.difference() + " evidence=" + b.evidence + " truncated=" + b.truncated);
  for (OcrParse.Entry e : b.items) System.out.println("   [" + e.title + "] " + e.amount);
  assertTrue("bill " + n + " must be accepted", b.evidence);
  assertEquals("bill " + n + " total", total, b.total);
  assertEquals("bill " + n + " items", items, b.items.size());
  assertEquals("bill " + n + " must add up", 0L, b.difference());
 }
}
