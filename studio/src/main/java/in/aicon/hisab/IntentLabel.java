/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.CRC32;

/**
 * What the person is asking for, from the on-device intent classifier: a hashed bag of character and word
 * grams into a 65537-wide vector, then one MatMul in ONNX Runtime, which the app already carries for the bill
 * reader. Nothing leaves the phone and nothing is downloaded.
 *
 * The label is only a label. Every command it names still goes through the chat's own confirm card, and the
 * entry it names is resolved against the ledger, never taken from the model.
 */
final class IntentLabel {
 private IntentLabel() { }

 /** Score order, exactly as the model was trained. Never reorder without retraining. */
 static final String[] LABELS = {
  "add_expense", "add_income", "gave_money", "got_money", "query_spend", "query_income",
  "query_person", "open_screen", "delete_entry", "update_entry", "clarify", "unsupported"
 };

 static final int DIM = 65536;
 static final String ASSET = "hisab_intent.onnx";

 private static ai.onnxruntime.OrtEnvironment env;
 private static ai.onnxruntime.OrtSession session;
 private static boolean tried;
 private static String failure = "";

 /** The hashed feature vector the model expects: one float per bucket, and the gram count in the last slot. */
 static float[] features(String text) {
  String s = " " + (text == null ? "" : text.toLowerCase(Locale.ROOT)) + " ";
  List<String> grams = new ArrayList<>();
  for (int n = 2; n <= 4; n++) for (int i = 0; i + n <= s.length(); i++) grams.add(s.substring(i, i + n));
  String trimmed = s.trim();
  if (!trimmed.isEmpty()) for (String w : trimmed.split("\\s+")) if (w.length() > 1) grams.add("w:" + w);
  float[] x = new float[DIM + 1];
  CRC32 c = new CRC32();
  for (String g : grams) {
   c.reset();
   c.update(g.getBytes(StandardCharsets.UTF_8));
   x[(int) (c.getValue() % DIM)] += 1f;
  }
  x[DIM] = grams.size();
  return x;
 }

 /** The label with the highest score, or "" when the model is not there. Ties go to the lower index. */
 static synchronized String label(Context c, String text) {
  float[] scores = scores(c, text);
  if (scores == null) return "";
  int best = 0;
  for (int i = 1; i < scores.length; i++) if (scores[i] > scores[best]) best = i;
  return best < LABELS.length ? LABELS[best] : "";
 }

 /** The twelve scores in LABELS order, or null when the model is not there. Only the tests read these: they are
  *  how the shipped file is shown to still answer with the label and the numbers the trainer recorded. The app
  *  itself only ever asks for the label. */
 static synchronized float[] scores(Context c, String text) {
  if (!open(c)) return null;
  try {
   float[] x = features(text);
   long[] shape = {1, DIM + 1};
   try (ai.onnxruntime.OnnxTensor t = ai.onnxruntime.OnnxTensor.createTensor(env, java.nio.FloatBuffer.wrap(x), shape);
        ai.onnxruntime.OrtSession.Result r = session.run(java.util.Collections.singletonMap("x", t))) {
    float[][] s = (float[][]) r.get(0).getValue();
    return s[0].clone();
   }
  } catch (Throwable t) {
   return null;
  }
 }

 /** True when the model is loaded and answering. Absent, corrupt or unreadable all read as false, and the chat
  *  keeps working on its own rules. */
 static synchronized boolean ready(Context c) { return open(c); }

 private static boolean open(Context c) {
  if (tried) return session != null;
  tried = true;
  failure = "";
  try {
   env = ai.onnxruntime.OrtEnvironment.getEnvironment();
   byte[] model = asset(c);
   if (model == null || model.length == 0) { failure = "the model file is missing from the app"; return false; }
   ai.onnxruntime.OrtSession.SessionOptions o = new ai.onnxruntime.OrtSession.SessionOptions();
   try { o.setIntraOpNumThreads(1); } catch (Throwable ignored) { }
   session = env.createSession(model, o);
   return true;
  } catch (Throwable t) {
   session = null;
   failure = reason(t);
   return false;
  }
 }

 /** Why the model could not be loaded, as its class and message only, or "" when it loaded. The About screen shows
  *  this: the chat falls back to its own rules either way, and a fallback nobody can see is how a classifier that
  *  never ran stays unnoticed. Nothing here changes what the app does. */
 static synchronized String failure(Context c) {
  open(c);
  return failure;
 }

 /** Class and message, on one line, short enough for a settings row. Never the stack. */
 static String reason(Throwable t) {
  String m = t.getMessage();
  String s = t.getClass().getSimpleName() + (m == null || m.trim().isEmpty() ? "" : ": " + m.trim());
  s = s.replace('\n', ' ').replace('\r', ' ');
  return s.length() > 120 ? s.substring(0, 120) : s;
 }

 /** Only for tests and diagnostics: pretend the load failed for this reason. */
 static synchronized void failForTest(String why) {
  session = null;
  tried = true;
  failure = why == null ? "" : why;
 }

 private static byte[] asset(Context c) {
  try (InputStream in = c.getAssets().open(ASSET); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
   byte[] buf = new byte[8192];
   int n;
   while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
   return out.toByteArray();
  } catch (Throwable t) {
   return null;
  }
 }

 /** Only for tests and diagnostics: the session is dropped so a later call reloads it. */
 static synchronized void reset() { try { if (session != null) session.close(); } catch (Throwable ignored) { } session = null; tried = false; failure = ""; }
}
