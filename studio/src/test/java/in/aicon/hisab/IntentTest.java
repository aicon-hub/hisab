/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.content.Context;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The classifier ships as an asset, so two things have to hold. The app has to build the exact vector the model
 * was trained on, and the shipped file has to answer with the label and the scores the trainer recorded for it.
 *
 * The vector hashes pin the first: they were produced by the trainer's own preprocessing, so if the Java port
 * drifts anywhere the hash changes here before a wrong label can reach the screen. The last two tests run the
 * ONNX session itself against the bundle's own test_vectors.json - all 100 phrasings, the exact label, and the
 * three scores the trainer recorded to 1e-3 - so a swapped, re-exported or truncated model fails here rather
 * than on his phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class IntentTest {

 /** From the bundle manifest: the file that was trained, not a rebuild. */
 static final String MODEL_SHA256 = "343b45fced1c3d6b43908df045d625659a4fc08593c95ec66a3e84fa97c190d6";

 @Test public void theLabelsAreInScoreOrder() {
  assertEquals(12, IntentLabel.LABELS.length);
  assertEquals("add_expense", IntentLabel.LABELS[0]);
  assertEquals("delete_entry", IntentLabel.LABELS[8]);
  assertEquals("update_entry", IntentLabel.LABELS[9]);
  assertEquals("clarify", IntentLabel.LABELS[10]);
  assertEquals("unsupported", IntentLabel.LABELS[11]);
 }

 @Test public void theShippedModelIsTheOneThatWasTrained() throws Exception {
  byte[] all;
  try (InputStream in = org.robolectric.RuntimeEnvironment.getApplication().getAssets().open(IntentLabel.ASSET)) {
   java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
   byte[] b = new byte[8192]; int n;
   while ((n = in.read(b)) > 0) out.write(b, 0, n);
   all = out.toByteArray();
  }
  assertTrue("the model is in the apk", all.length > 3000000);
  assertEquals(MODEL_SHA256, sha256(all));
 }

 @Test public void theVectorIsTheOneTheModelWasTrainedOn() {
  String[][] cases = {
  {"paid 88 for auto fare yesterday by gpay", "6ef5d3181192e4b66771bbe55edca8dec467c313961b805c909f4b9dae3a9631"},
  {"Rahul ₹15300 ayachu thannu", "0f98ad0bb7301072690340641215e3bfe8cfacf51f9488e43a16f7b79f60ea85"},
  {"innale room vaadaka 2738 rs aayi", "f6da25d48eb4f288068343ae8ed5e4b425c8af8910ec0144b648be9db479f6a7"},
  {"add 359 for diesel today via UPI", "1a2d6e8d32128f9b95040143937b8d967c4af082076fa8967388b78fd771ab50"},
  {"yesterday biryani Rs 195 in cash", "1e6f90ad3519a0f2b892e6b95843593504a2bc0e6bde26ba68e91c0e4a78f452"},
  {"oraalkku ₹39200 koduthu", "dc4ec30a3f600ffb3ba6895cb22e761627f73083e7f39f3062b9e5cb621698bc"},
  {"ഇന്ന് വരുമാനം ₹152, സ്കോളർഷിപ്പ് യുപിഐ വഴി", "9bc3c0504bea427da7bde2a02dd37bfdc93bf1f99bfe3ac2d97ce7ff80382731"},
  {"lent Rs 3800 to Shameer yesterday by gpay", "41637b595176ba474cd68925719e323c7a7c776a98036c79587c0fd008fc797b"},
  {"refund 3800 rupees credited today by gpay", "28ef7fc33e4151a2062227d4ba9b3328de786ade99c9b767162d75ea180db588"},
  {"₹2249 ചെലവ്, ഷർട്ട്", "845ec7d2bd7fc606a0997c95e72c066e4cd4df0a7b9be7a16c0a9d1909992d52"},
  {"16500 rs Divyakku koduthu", "140e8c216d45d26b6ed385387095290538082ce3fa04dad0d321166231f7f186"},
  {"day before yesterday spent 1316 rupees on oil", "f2b0d24928f5aa28f6bf0f8f863e6bdf6a762dd4cc526cc3155cdd9416ff5ea2"},
  {"28400 thirichu kitti gpay vazhi", "5c13bc9fdf121a9baacadec550789b442ffc4164d6a91f3cea62a5cc22e3f8f9"},
  {"₹2770 Meerakku koduthu", "6f5d63cebb8be16f85f46386d693d9b6bc738b392b7a041f566256e50bc2aafa"},
  {"ഇന്നലെ വൈഫൈ ബിൽ 2897 രൂപ ആയി യുപിഐ വഴി", "8cd9b391c5dc8d1e37ce766051b66f05657928f2d3d254388ebeed3bd92fc991"},
  {"ശരി, ഞാൻ അഞ്ജലിക്ക് എത്ര കൊടുക്കണം", "2ce70a35078edca6ead5da742872274dc7f62a275f31471e6f552ab4ac3c65f3"},
  {"onnu parayu, ee aazhcha chikitsainu ethra aayi please?", "8418a2b7bb487d51521c9755bbeab25bc911262b003077cbc685876e179fc4fa"},
  {"day before yesterday Ashraf gave me ₹51", "2d25882ce0a87f81240f90262efd5907245307ce1b5206de5f8b85d2dcbee9cc"},
  {"മീരയ്ക്ക് ഇന്നലെ ₹477 കടം കൊടുത്തു പണമായി", "1a02a192fc625173f57f9e1cec7b7aaeb85ba2f00d69bfcecbefe4f322270056"},
  {"lent 42600 to Rashid today", "5a06f85d2ee02db14bffabcd8595c59374a9538aef73b952dfa24983053d66f9"},
  {"tell me, how much does Sneha owe me please.", "0357feb6b73929dfcea9f919aa0acefec7c843ba19f9ba7dc03ebd194618495f"},
  {"received 214 rupees as freelance in cash", "a29352bf71090f988e0d451b4b52710378e5baae5616f10a5a8cff3427de094a"},
  {"ചെരുപ്പ് വാങ്ങാൻ ₹1354 കൊടുത്തു യുപിഐ വഴി", "281d8e59ffc3b87de83defe77308ba336c058f9f62a833a41549e3bbc15dd6eb"},
  {"tell me, how much did I spend on bills this year bro.", "b154b7ff8476bdba9f39a16d2457fb0e8a219515f0d2b48f35a83be22c2bf45b"},
  {"Anu 4490 rs thirichu thannu gpay vazhi", "4533be2aab0579a7050abcc4d4f1cff8fb1813c8aafde1f132efeacba9832b27"},
  };
  for (String[] c : cases) {
   float[] x = IntentLabel.features(c[0]);
   assertEquals("one bucket per hash, plus the count", 65537, x.length);
   assertEquals("the vector for: " + c[0], c[1], vectorHash(x));
  }
 }

 @Test public void theGramCountLandsInTheLastSlot() {
  float[] x = IntentLabel.features("tea 20");
  float grams = 0;
  for (int i = 0; i < 65536; i++) grams += x[i];
  assertEquals("the last slot is the number of grams", x[65536], grams, 0.001f);
  assertTrue(x[65536] > 0);
 }

 @Test public void theSameMessageAlwaysGivesTheSameVector() {
  assertArrayEquals(IntentLabel.features("delete the petrol entry"), IntentLabel.features("delete the petrol entry"), 0f);
  assertArrayEquals("case does not matter", IntentLabel.features("Tea 20"), IntentLabel.features("tea 20"), 0f);
 }

 /** The classifier never acts: its only output the chat uses is this one sentence, and only for two labels.
  *
  * clarify is never an output at all. The trainer scores that label 0.336, which looks alarming next to the
  * others, and it is not a defect in what ships: a sentence missing an amount or a person genuinely looks like an
  * ordinary add_expense, so the label is a boundary case by construction. The app never reads it. The clarify
  * card comes from the missing-slot check, and guideFor returns null for this label, asserted below. Read 0.336
  * as a property of the label set, not as a wrong answer the person can see. */
 @Test public void theGuideSentenceOnlyForTheTwoCommands() {
  assertNotNull(ChatPage.guideFor("delete_entry", true, true));
  assertNotNull(ChatPage.guideFor("update_entry", true, true));
  assertNull("nothing to say when the rules already acted", ChatPage.guideFor("delete_entry", false, true));
  assertNull("and nothing when writing is off", ChatPage.guideFor("delete_entry", true, false));
  assertNull(ChatPage.guideFor("add_expense", true, true));
  assertNull(ChatPage.guideFor("query_spend", true, true));
  assertNull("clarify is never an output", ChatPage.guideFor("clarify", true, true));
  assertNull(ChatPage.guideFor("", true, true));
 }

 /** How far a score may sit from the trainer's number. The model is one MatMul over float counts, so the Java
  *  path reproduces the reference far closer than this; the allowance is for float summation order, nothing else. */
 static final double SCORE_TOL = 1e-3;

 /** The bundle's own vectors, from studio/src/test/resources/intent/test_vectors.json. */
 static JSONArray vectors() throws Exception {
  InputStream in = IntentTest.class.getResourceAsStream("/intent/test_vectors.json");
  assertNotNull("the bundle's test vectors are in the test resources", in);
  StringBuilder s = new StringBuilder();
  try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(in, "UTF-8"))) {
   String l; while ((l = r.readLine()) != null) s.append(l);
  }
  return new JSONArray(s.toString());
 }

 static List<String> topThree(float[] scores) {
  List<Integer> order = new ArrayList<>();
  for (int i = 0; i < scores.length; i++) order.add(i);
  order.sort((a, b) -> Float.compare(scores[b], scores[a]));
  List<String> out = new ArrayList<>();
  for (int i = 0; i < 3 && i < order.size(); i++) out.add(IntentLabel.LABELS[order.get(i)]);
  return out;
 }

 /** All 100 phrasings from the bundle through the shipped ONNX session: the exact label, and the three scores the
  *  trainer recorded, to 1e-3. This is the test the class header used to describe without running. */
 @Test public void theShippedModelAnswersTheWayTheTrainerRecordedIt() throws Exception {
  Context c = org.robolectric.RuntimeEnvironment.getApplication();
  assertTrue("the model has to load, or nothing below means anything", IntentLabel.ready(c));
  JSONArray all = vectors();
  assertEquals("every vector in the bundle", 100, all.length());
  for (int i = 0; i < all.length(); i++) {
   JSONObject v = all.getJSONObject(i);
   String text = v.getString("text");
   float[] got = IntentLabel.scores(c, text);
   assertNotNull("scores for: " + text, got);
   assertEquals(12, got.length);
   assertEquals("label for: " + text, v.getString("expected"), IntentLabel.label(c, text));
   JSONObject want = v.getJSONObject("scores");
   JSONArray wantLabels = want.names();
   TreeSet<String> wantSet = new TreeSet<>();
   for (int k = 0; k < wantLabels.length(); k++) wantSet.add(wantLabels.getString(k));
   assertEquals("the trainer's top three for: " + text, wantSet, new TreeSet<>(topThree(got)));
   for (int k = 0; k < wantLabels.length(); k++) {
    String label = wantLabels.getString(k);
    int idx = Arrays.asList(IntentLabel.LABELS).indexOf(label);
    assertTrue("a label the model has: " + label, idx >= 0);
    assertEquals("score for " + label + " on: " + text, want.getDouble(label), got[idx], SCORE_TOL);
   }
  }
 }

 /** Six phrasings by name, so a failure reads as the kind of sentence that broke, not as a row number. */
 @Test public void theLabelForSixKnownPhrasings() {
  Context c = org.robolectric.RuntimeEnvironment.getApplication();
  assertTrue(IntentLabel.ready(c));
  String[][] cases = {
   {"paid 88 for auto fare yesterday by gpay", "add_expense"},
   {"Rahul ₹15300 ayachu thannu", "got_money"},
   {"ഇന്ന് വരുമാനം ₹152, സ്കോളർഷിപ്പ് യുപിഐ വഴി", "add_income"},
   {"Marunnu entry venda please", "delete_entry"},
   {"onnu parayu, vaadaka entry thettanu, ₹3733 aakku ippo", "update_entry"},
   {"tell me, how much does Sneha owe me please.", "query_person"},
  };
  for (String[] k : cases) assertEquals("label for: " + k[0], k[1], IntentLabel.label(c, k[0]));
 }

 /** A load that failed has to be sayable in one short line, and the line has to clear once the model loads again.
  *  The fallback itself does not change: the chat keeps its own rules either way, and the label comes back empty
  *  rather than throwing. */
 @Test public void aFailedLoadIsReportedInOneLine() {
  Context c = org.robolectric.RuntimeEnvironment.getApplication();
  assertTrue(IntentLabel.ready(c));
  assertEquals("nothing to report when the model loaded", "", IntentLabel.failure(c));
  IntentLabel.failForTest("UnsatisfiedLinkError: no onnxruntime in java.library.path");
  assertEquals("the reason is kept as it came", "UnsatisfiedLinkError: no onnxruntime in java.library.path", IntentLabel.failure(c));
  assertFalse("the fallback stands", IntentLabel.ready(c));
  assertEquals("and no label comes back", "", IntentLabel.label(c, "paid 88 for auto fare yesterday by gpay"));
  IntentLabel.reset();
  assertTrue(IntentLabel.ready(c));
  assertEquals("the line goes away once the model loads", "", IntentLabel.failure(c));
 }

 /** The About line: absent on a working phone, one line with the reason when the model is not there, and in
  *  Malayalam too when that is the language. */
 @Test public void theAboutLineAppearsOnlyWhenTheModelDidNotLoad() {
  Context c = org.robolectric.RuntimeEnvironment.getApplication();
  assertTrue(IntentLabel.ready(c));
  assertNull("no line on a working phone", Settings.intentModelLine(c));
  IntentLabel.failForTest("UnsatisfiedLinkError: no onnxruntime in java.library.path");
  String line = Settings.intentModelLine(c);
  assertNotNull("one line when the model is not there", line);
  assertTrue(line, line.startsWith("Intent model did not load: "));
  assertTrue(line, line.contains("UnsatisfiedLinkError"));
  L.language = "മലയാളം";
  String ml = Settings.intentModelLine(c);
  L.language = "English";
  assertTrue("the line is in Malayalam too: " + ml, ml.matches(".*[\u0D00-\u0D7F].*"));
  assertTrue("and the reason stays as it came: " + ml, ml.contains("UnsatisfiedLinkError"));
  IntentLabel.reset();
 }

 /** Class and message on one line, capped, never a stack. */
 @Test public void theReasonIsOneShortLineAndNeverAStack() {
  assertEquals("IllegalStateException: bad file second line", IntentLabel.reason(new IllegalStateException("bad file\nsecond line")));
  assertEquals("IllegalStateException", IntentLabel.reason(new IllegalStateException()));
  String longOne = IntentLabel.reason(new RuntimeException(new String(new char[400]).replace('\0', 'x')));
  assertTrue("capped at 120: " + longOne.length(), longOne.length() <= 120);
 }

 static String vectorHash(float[] x) {
  ByteBuffer b = ByteBuffer.allocate(x.length * 4).order(ByteOrder.LITTLE_ENDIAN);
  for (float v : x) b.putFloat(v);
  return sha256(b.array());
 }

 static String sha256(byte[] data) {
  try {
   StringBuilder s = new StringBuilder();
   for (byte v : MessageDigest.getInstance("SHA-256").digest(data)) s.append(String.format("%02x", v));
   return s.toString();
  } catch (Exception e) { throw new RuntimeException(e); }
 }
}
