package in.aicon.hisab;

import android.graphics.Bitmap;
import android.graphics.Rect;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.ArrayList;
import java.util.List;

/** Google's ML Kit text recogniser, github build only. The model is bundled in the APK, so it needs no Play services download at first use. */
final class MlKitOcr implements OcrEngine.Alt {
 public String name() { return "ML Kit (Google)"; }

 public List<OcrParse.El> read(Bitmap bmp) throws Exception {
  Text t = com.google.android.gms.tasks.Tasks.await(
   TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(InputImage.fromBitmap(bmp, 0)));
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
