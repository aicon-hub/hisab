/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class ChatShotTest {
 static final String OUT = System.getProperty("shots", "/tmp/shots");
 static final String ANSWER = "**What Hisab can do**\n\nHisab keeps your money diary on this phone.\n\n- Add an entry from a sentence, like `tea 20`\n- See *where* the money went, month by month\n- Set a budget and get a warning before you cross it\n\n1. Open the Entries tab\n2. Tap the big plus button\n\nNothing leaves your phone unless you turn on Drive backup.";
 static final String NOTE = "AI model with your Hisab data. Qwen3.5 2B Instruct: 350 pieces, 5.6 per second, first word after 20.2 s. The answer was cut off.";
 static final String REASON = "Thinking Process:\n\n1. **Analyze the Request:** the user asks what the app can do.\n2. **Check the data:** totals are not needed here.\n3. **Plan:** list the main things, keep it short.";

 static void snap(View v, String name) throws Exception {
  int w = 1080, h = 2340;
  v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
  v.layout(0, 0, w, h);
  Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
  try (FileOutputStream o = new FileOutputStream(OUT + "/" + name + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
 }
 static void idle() { try { org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle(); } catch (Throwable t) { } }

 static void seed() {
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "What can you do in Hisab?", ""});
  ChatPage.LOG.add(new String[]{"hisab", ANSWER, NOTE + "\n" + REASON});
 }

 static void chat(boolean dark, String name, boolean expand) throws Exception {
  new File(OUT).mkdirs();
  seed();
  MainActivity a = ShotTest.start(dark);
  ChatPage.open(a); idle();
  if (expand) {
   idle();
   java.util.List<View> all = new java.util.ArrayList<>(); collect(a.getWindow().getDecorView(), all);
   for (View v : all) if (v instanceof TextView && L.t("Show details").contentEquals(((TextView) v).getText())) { v.performClick(); break; }
   idle();
  }
  idle();
  /* scrollDown() is posted, so pin the list to the top and snap before another looper turn can move it. */
  java.util.List<View> allv = new java.util.ArrayList<>(); collect(a.getWindow().getDecorView(), allv);
  for (View v : allv) if (v instanceof ScrollView) { if (expand) ((ScrollView) v).scrollTo(0, 100000); else ((ScrollView) v).scrollTo(0, 0); }
  snap(a.getWindow().getDecorView(), name);
 }
 static void collect(View v, java.util.List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }

 /** H-06: a reply whose numbers are not from the ledger must say so in the bubble, not only behind Show details. */
 @Test public void uncheckedNumbersAreMarkedInTheBubble() throws Exception {
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "how much did I spend this month", ""});
  ChatPage.LOG.add(new String[]{"hisab", "You spent 4,320 on food this month.", "AI model with your Hisab data. " + ModelChat.UNCHECKED});
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  java.util.List<View> all = new java.util.ArrayList<>(); collect(a.getWindow().getDecorView(), all);
  TextView mark = null;
  for (View v : all) if (v instanceof TextView && L.t("numbers not checked").contentEquals(((TextView) v).getText()) && v.getVisibility() == View.VISIBLE) { mark = (TextView) v; break; }
  org.junit.Assert.assertNotNull("the bubble itself must carry the marker", mark);
 }

 @Test public void chatLight() throws Exception { chat(false, "chat-light-360", false); }
 /** Engine present, no model: the Step 2 card offers the one-tap download with the name and size on the button. */
 @Test public void chatOneTapModel() throws Exception {
  new File(OUT).mkdirs();
  ChatPage.LOG.clear();
  MainActivity a = ShotTest.start(false); AiEngine.backend = new ModelChatTest.Fake();
  for (AiModels.M m : AiModels.ALL) AiModels.delete(a, m);
  ChatPage.open(a); idle();
  snap(a.getWindow().getDecorView(), "chat-one-tap-model-360");
 }
 /** No engine and no model: the composer says what it can do and the question keeps its words. */
 @Test public void chatNeedsModel() throws Exception {
  new File(OUT).mkdirs();
  ChatPage.LOG.clear();
  MainActivity a = ShotTest.start(false); AiEngine.backend = AiEngine.JNI;
  ChatPage.open(a); idle();
  android.widget.EditText in = a.root.findViewWithTag("chatInput"); if (in != null) in.setText("Hlo");
  android.view.View send = a.root.findViewWithTag("chatSend"); if (send != null) send.performClick();
  idle(); a.closeAll(); ChatPage.open(a); idle();
  snap(a.getWindow().getDecorView(), "chat-needs-model-360");
  if (in != null) System.out.println("typed text kept: " + in.getText());
 }
 @Test public void entrySheetWithScanRow() throws Exception {
  new File(OUT).mkdirs();
  MainActivity a = ShotTest.start(false);
  EntrySheet.open(a, "expense", null); idle();
  snap(a.getWindow().getDecorView(), "entry-360");
 }
 @Test public void readerReport() throws Exception {
  new File(OUT).mkdirs();
  MainActivity a = ShotTest.start(false);
  OcrDiag.Run r = new OcrDiag.Run();
  r.reader = "ML Kit (Google)"; r.modelsOk = true; r.detBytes = 9880512; r.recBytes = 21159378;
  r.decodeW = 466; r.decodeH = 659; r.detW = 480; r.detH = 672; r.detMs = 451; r.probMax = 1.0f;
  r.boxes = 58; r.lines = 58; r.rows = 25; r.items = 0;
  r.stage = "the reader read 58 lines but found no bill items";
  for (int i = 0; i < 8; i++) r.raw.add("sample item line " + (i + 1) + "  100.00");
  OcrDiag.report(a, "Bill scan did not finish", L.t(r.stage), r); idle();
  snap(a.getWindow().getDecorView(), "ocr-report-360");
 }

 @Test public void donutLight() throws Exception { donut(false, "donut-light-360"); }
 @Test public void donutDark() throws Exception { donut(true, "donut-dark-360"); }
 static void donut(boolean dark, String name) throws Exception {
  new File(OUT).mkdirs();
  MainActivity a = ShotTest.start(dark);
  FrameLayout f = new FrameLayout(a); f.setBackgroundColor(Ui.bg);
  f.addView(InsightsPage.build(a), new FrameLayout.LayoutParams(-1, -1));
  snap(f, name);
 }
 @Test public void pieSheetLight() throws Exception { pieSheet(false, "pie-sheet-light-360"); }
 @Test public void pieSheetDark() throws Exception { pieSheet(true, "pie-sheet-dark-360"); }
 static void pieSheet(boolean dark, String name) throws Exception {
  new File(OUT).mkdirs();
  MainActivity a = ShotTest.start(dark);
  PieColors.open(a); idle();
  snap(a.getWindow().getDecorView(), name);
 }

 @Test public void chatWithLinks() throws Exception {
  new File(OUT).mkdirs();
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "where is the docs page? https://github.com/aicon-hub/hisab/blob/main/docs/RELEASE-1.0.0.1.md and also www.example.com/help.", ""});
  ChatPage.LOG.add(new String[]{"hisab", "The release checklist is at https://github.com/aicon-hub/hisab/blob/main/docs/RELEASE-1.0.0.1.md and the reader models come from https://huggingface.co/PaddlePaddle/PP-OCRv6_small_det_onnx/tree/main. Tap either to open it.", ""});
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  java.util.List<View> allv = new java.util.ArrayList<>(); collect(a.getWindow().getDecorView(), allv);
  for (View v : allv) if (v instanceof ScrollView) ((ScrollView) v).scrollTo(0, 0);
  snap(a.getWindow().getDecorView(), "chat-links-360");
 }

 @Test public void chatStripHiddenLight() throws Exception { strip(false, "chat-strip-hidden-light-360"); }
 @Test public void chatStripHiddenDark() throws Exception { strip(true, "chat-strip-hidden-dark-360"); }
 static void strip(boolean dark, String name) throws Exception {
  new File(OUT).mkdirs();
  ChatPage.LOG.clear();
  for (int i = 0; i < 14; i++) {
   ChatPage.LOG.add(new String[]{"me", "question " + (i + 1), ""});
   ChatPage.LOG.add(new String[]{"hisab", "Answer " + (i + 1) + " with enough words to take a few lines inside the bubble, so the list really scrolls.", ""});
  }
  MainActivity a = ShotTest.start(dark);
  ChatPage.open(a); idle();
  /* The page is built on its first layout pass, so lay it out once before hiding the strip. */
  View d = a.getWindow().getDecorView();
  /* The page is built on its first draw, so draw it once, then hide the strip and draw again. */
  snap(d, name + "-before");
  java.util.List<View> sv = new java.util.ArrayList<>(); collect(d, sv);
  for (View v : sv) if (v instanceof ScrollView) ((ScrollView) v).scrollTo(0, Ui.dp(420));
  idle();
  ChatPage.autoHide(a, false, false); idle();
  snap(d, name);
 }

 @Test public void chatAttachSheet() throws Exception {
  new File(OUT).mkdirs(); ChatPage.LOG.clear();
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  View d = a.getWindow().getDecorView(); snap(d, "chat-attach-360-pre");
  ChatPage.attach(a); idle();
  snap(d, "chat-attach-360");
 }

 @Test public void chatGeneralMode() throws Exception {
  new File(OUT).mkdirs(); seed();
  MainActivity a = ShotTest.start(false);
  a.db.setPref("chatMode", "general");
  ChatPage.open(a); idle();
  java.util.List<View> allv = new java.util.ArrayList<>(); collect(a.getWindow().getDecorView(), allv);
  for (View v : allv) if (v instanceof ScrollView) ((ScrollView) v).scrollTo(0, 0);
  snap(a.getWindow().getDecorView(), "chat-general-360");
  a.db.setPref("chatMode", "hisab");
 }
 @Test public void chatDark() throws Exception { chat(true, "chat-dark-360", false); }
 @Test public void chatLightDetails() throws Exception { chat(false, "chat-light-details-360", true); }
}
