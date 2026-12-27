/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.graphics.Bitmap;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import in.aicon.hisab.ocr.Ctc;
import in.aicon.hisab.ocr.DbPost;
import in.aicon.hisab.ocr.OcrChars;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * On-device text reading with PP-OCRv6 small (Apache-2.0) on onnxruntime, both running on this phone.
 * Stage 1 finds the lines, stage 2 reads each line. The models are downloaded once and checked against their
 * published SHA-256; the character table ships inside the APK.
 */
public final class LocalOcr {
 private LocalOcr() {}

 /** Thrown when the models are not on this phone yet. */
 public static final class Missing extends Exception {
  public Missing() { super("The on-device reader is not downloaded yet"); }
 }

 /** Thrown when onnxruntime cannot open the model files, with the real reason kept. */
 public static final class SessionFailed extends Exception {
  public final String reason;
  SessionFailed(Throwable c) { super("The reader could not start: " + describe(c)); reason = describe(c); }
  static String describe(Throwable c) {
   if (c == null) return "unknown error";
   String m = c.getMessage();
   return c.getClass().getSimpleName() + (m == null || m.isEmpty() ? "" : ": " + m);
  }
 }

 /** Model thresholds, taken from the model's own inference.yml, not from older PP-OCR versions. */
 static final float THRESH = 0.2f, BOX_THRESH = 0.45f, UNCLIP = 1.4f;
 static final int MAX_SIDE = 1280, REC_HEIGHT = 48, REC_WIDTH = 320;

 private static OrtEnvironment env;
 private static OrtSession det, rec;

 public static boolean ready(Context c) {
  for (AiModels.M m : AiModels.OCR) if (!AiModels.installed(c, m)) return false;
  return true;
 }

 private static synchronized void open(Context c) throws Exception {
  if (det != null && rec != null) return;
  if (env == null) env = OrtEnvironment.getEnvironment();
  OrtSession.SessionOptions o = new OrtSession.SessionOptions();
  try { o.setIntraOpNumThreads(Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1))); } catch (Throwable ignored) { }
  try {
   det = env.createSession(AiModels.file(c, AiModels.OCR[0]).getAbsolutePath(), o);
   rec = env.createSession(AiModels.file(c, AiModels.OCR[1]).getAbsolutePath(), o);
  } catch (Throwable t) {
   close();
   throw new SessionFailed(t);
  }
 }

 /** Closes the sessions; the next call reopens them. */
 public static synchronized void close() {
  try { if (det != null) det.close(); } catch (Throwable ignored) { }
  try { if (rec != null) rec.close(); } catch (Throwable ignored) { }
  det = null; rec = null;
 }

 /** Every line of text found in the picture, with its box in the picture's own pixels. */
 public static List<OcrParse.El> els(Context c, Bitmap bmp) throws Exception {
  if (!ready(c)) throw new Missing();
  open(c);
  String[] table = OcrChars.get(c);
  int ow = bmp.getWidth(), oh = bmp.getHeight();
  double scale = Math.min(1.0, MAX_SIDE / (double) Math.max(ow, oh));
  int nw = Math.max(32, (int) Math.round(ow * scale / 32.0) * 32);
  int nh = Math.max(32, (int) Math.round(oh * scale / 32.0) * 32);
  Bitmap small = (nw == ow && nh == oh) ? bmp : Bitmap.createScaledBitmap(bmp, nw, nh, true);
  OcrDiag.Run d = OcrDiag.last();
  if (d != null) { d.detW = nw; d.detH = nh; }
  long t0 = System.nanoTime();

  float[] prob;
  int pw, ph;
  try {
   float[] in = chw(small, null);
   try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(in), new long[]{1, 3, nh, nw});
        OrtSession.Result r = det.run(Collections.singletonMap("x", t))) {
    float[][][][] out = (float[][][][]) r.get(0).getValue();
    ph = out[0][0].length; pw = out[0][0][0].length;
    prob = new float[pw * ph];
    for (int y = 0; y < ph; y++) System.arraycopy(out[0][0][y], 0, prob, y * pw, pw);
   }
  } finally { if (small != bmp) small.recycle(); }

  if (d != null) { d.detMs = (System.nanoTime() - t0) / 1000000L; float mx = 0f; for (float v : prob) if (v > mx) mx = v; d.probMax = mx; }
  List<DbPost.Box> boxes = DbPost.boxes(prob, pw, ph, THRESH, BOX_THRESH, UNCLIP);
  if (d != null) d.boxes = boxes.size();
  double sx = ow / (double) pw, sy = oh / (double) ph;
  List<OcrParse.El> els = new ArrayList<>();
  for (DbPost.Box b : boxes) {
   int x0 = (int) Math.max(0, Math.floor(b.x0 * sx)), y0 = (int) Math.max(0, Math.floor(b.y0 * sy));
   int x1 = (int) Math.min(ow, Math.ceil(b.x1 * sx)), y1 = (int) Math.min(oh, Math.ceil(b.y1 * sy));
   if (x1 - x0 < 4 || y1 - y0 < 4) continue;
   Ctc.Out o = read(c, bmp, x0, y0, x1, y1, table);
   String text = o.text == null ? "" : o.text.trim();
   if (text.isEmpty()) continue;
   els.add(new OcrParse.El(text, x0, y0, x1, y1));
  }
  sort(els);
  if (d != null) {
   d.lines = els.size();
   d.raw.clear();
   for (int i = 0; i < els.size() && i < 80; i++) d.raw.add(els.get(i).text);
  }
  return els;
 }

 /** One line: crop, squash to height 48 keeping the shape, pad to 320, read. */
 static Ctc.Out read(Context c, Bitmap src, int x0, int y0, int x1, int y1, String[] table) throws Exception {
  int cw = x1 - x0, ch = y1 - y0;
  int rw = (int) Math.ceil(REC_HEIGHT * (cw / (double) ch));
  rw = Math.max(4, Math.min(REC_WIDTH, rw));
  Bitmap crop = Bitmap.createBitmap(src, x0, y0, cw, ch);
  Bitmap sized = Bitmap.createScaledBitmap(crop, rw, REC_HEIGHT, true);
  if (crop != sized) crop.recycle();
  float[] in;
  try { in = chw(sized, REC_WIDTH); } finally { sized.recycle(); }
  float[][][] out;
  try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(in), new long[]{1, 3, REC_HEIGHT, REC_WIDTH});
       OrtSession.Result r = rec.run(Collections.singletonMap("x", t))) {
   out = (float[][][]) r.get(0).getValue();
  }
  return Ctc.decode(out[0], table);
 }

 /** Bitmap to a 1x3xHxW float array in BGR, normalised the way the model was trained. padWidth 0 means no padding. */
 static float[] chw(Bitmap b, Integer padWidth) {
  int w = b.getWidth(), h = b.getHeight(), W = padWidth == null ? w : padWidth;
  int[] px = new int[w * h];
  b.getPixels(px, 0, w, 0, 0, w, h);
  float[] out = new float[3 * h * W];
  int plane = h * W;
  boolean pad = W != w;
  for (int y = 0; y < h; y++) {
   for (int x = 0; x < W; x++) {
    int i = y * W + x;
    if (pad && x >= w) { out[i] = 0f; out[plane + i] = 0f; out[2 * plane + i] = 0f; continue; }
    int p = px[y * w + x];
    float bl = (p & 0xFF) / 255f, g = ((p >> 8) & 0xFF) / 255f, r = ((p >> 16) & 0xFF) / 255f;
    if (pad) { out[i] = (bl - 0.5f) / 0.5f; out[plane + i] = (g - 0.5f) / 0.5f; out[2 * plane + i] = (r - 0.5f) / 0.5f; }
    else {
     out[i] = (bl - 0.485f) / 0.229f;
     out[plane + i] = (g - 0.456f) / 0.224f;
     out[2 * plane + i] = (r - 0.406f) / 0.225f;
    }
   }
  }
  return out;
 }

 /** Reading order: line by line down the page, left to right inside a line. */
 static void sort(List<OcrParse.El> els) {
  if (els.size() < 2) return;
  int[] hs = new int[els.size()];
  for (int i = 0; i < els.size(); i++) hs[i] = els.get(i).bottom - els.get(i).top;
  java.util.Arrays.sort(hs);
  final int band = Math.max(12, hs[hs.length / 2] / 2);
  Collections.sort(els, (a, b) -> {
   int ay = (a.top + a.bottom) / 2, by = (b.top + b.bottom) / 2;
   int ra = ay / band, rb = by / band;
   if (ra != rb) return Integer.compare(ra, rb);
   if (a.left != b.left) return Integer.compare(a.left, b.left);
   return Integer.compare(ay, by);
  });
 }
}
