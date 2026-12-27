/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.junit.*;

/** The Java port must give the same answers as the Python hisab-brain it was ported from (400 synthetic commands; the expected values were written by the Python code). */
public class BrainParityTest {
 static BrainModel model;
 @BeforeClass public static void load() throws Exception { try (InputStream in = Files.newInputStream(Paths.get("src/main/assets/brain/intent.txt"))) { model = BrainModel.load(in); } }

 static List<String[]> rows() throws Exception {
  List<String[]> out = new ArrayList<>();
  try (InputStream in = BrainParityTest.class.getResourceAsStream("/brain_parity.tsv")) {
   BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)); String l;
   while ((l = br.readLine()) != null) out.add(l.split("\t", -1));
  }
  return out;
 }

 @Test public void labelsAndConfidenceMatchPython() throws Exception {
  List<String[]> rs = rows(); assertEquals(400, rs.size());
  for (String[] r : rs) { BrainModel.Result p = model.predict(r[0]); assertEquals(r[0], r[1], p.label); assertEquals(r[0], Double.parseDouble(r[2]), p.confidence, 1e-6); }
 }

 @Test public void slotsMatchPython() throws Exception {
  for (String[] r : rows()) {
   BrainSlots.Slots s = BrainSlots.extract(r[0]);
   assertEquals(r[0], Long.parseLong(r[3]), s.amountPaise);
   assertEquals(r[0], r[4], s.category == null ? "" : s.category);
   assertEquals(r[0], r[5], s.setting == null ? "" : s.setting);
   assertEquals(r[0], r[6], s.value == null ? "" : s.value);
  }
 }

 @Test public void similarityMatchesDifflibExamples() {
  assertEquals(0.75, SeqMatch.ratio("abcd", "bcde"), 1e-9);
  assertEquals(1.0, SeqMatch.ratio("", ""), 1e-9);
  assertEquals(0.25, SeqMatch.ratio("tide", "diet"), 1e-9);
 }

 @Test public void unsureOrUnsafeGivesNoRewrite() {
  BrainSlots.Slots none = BrainSlots.extract("hello there");
  assertNull(Brain.canonical(new BrainModel.Result("add_expense", 0.5), none, "hello"));
  assertNull(Brain.canonical(new BrainModel.Result("add_expense", 0.99), none, "hello"));
  assertNull(Brain.canonical(new BrainModel.Result("out_of_scope", 0.99), none, "hello"));
  BrainSlots.Slots tea = BrainSlots.extract("remove tea entries");
  assertNull("deletes are never started by the model", Brain.canonical(new BrainModel.Result("delete_filter", 0.99), tea, "remove tea entries"));
 }
}
