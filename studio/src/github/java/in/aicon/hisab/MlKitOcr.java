/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.Bitmap;
import android.graphics.Rect;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.ArrayList;
import java.util.List;

/** Google's ML Kit text recogniser, github build only. The dependency is the Play-services one
 *  (play-services-mlkit-text-recognition, studio/build.gradle), so the model itself comes down through Google Play
 *  services on first use and is not in the APK. Without Play services the PP-OCRv6 reader does the work instead. */
final class MlKitOcr implements OcrEngine.Alt {
 /* One recogniser for the life of the process: each getClient() built a new one with its own model, and nothing
    ever closed them. */
 private com.google.mlkit.vision.text.TextRecognizer client;
 public String name() { return "ML Kit (Google)"; }

 private synchronized com.google.mlkit.vision.text.TextRecognizer client() {
  if (client == null) client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
  return client;
 }

 /** Frees the recogniser's model. Safe to call twice, and the next read makes a new one. */
 synchronized void close() { if (client != null) { try { client.close(); } catch (Throwable ignored) { } client = null; } }

 public List<OcrParse.El> read(Bitmap bmp) throws Exception {
  Text t = com.google.android.gms.tasks.Tasks.await(
   client().process(InputImage.fromBitmap(bmp, 0)));
  List<OcrParse.El> out = new ArrayList<>();
  for (Text.TextBlock b : t.getTextBlocks()) {
   for (Text.Line l : b.getLines()) {
    Rect r = l.getBoundingBox();
    if (r == null) continue;
    out.add(new OcrParse.El(l.getText(), r.left, r.top, r.right, r.bottom));
   }
  }
  return out;
 }
}
