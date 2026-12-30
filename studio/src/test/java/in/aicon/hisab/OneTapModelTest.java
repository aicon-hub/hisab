/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** One tap on the Step 2 card downloads the smallest model that can answer a money question. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class OneTapModelTest {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); AiEngine.backend = new ModelChatTest.Fake(); ChatPage.LOG.clear(); }
 @After public void stop() { AiEngine.backend = AiEngine.JNI; AiEngine.loadedId = ""; }

 static String find(View v, String startsWith) {
  if (v instanceof TextView) { String t = ((TextView) v).getText().toString(); if (t.startsWith(startsWith)) return t; }
  if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { String r = find(g.getChildAt(i), startsWith); if (r != null) return r; } }
  return null;
 }

 @Test public void theFloorIsTheSmallestTextModelNotTheToyOrTheVisionOne() {
  AiModels.M m = ModelChat.floor();
  assertFalse(m.hasProjector());
  assertEquals(532517120L, m.size);
  assertTrue(m.name, m.name.startsWith("Qwen3.5 0.8B"));
  for (AiModels.M x : AiModels.ALL) if (!x.hasProjector()) assertTrue(x.name + " is smaller than the floor", x.size >= m.size);
 }

 @Test public void theCardNamesTheModelAndItsSizeBeforeHeTaps() throws Exception {
  for (AiModels.M m : AiModels.ALL) AiModels.delete(a, m);
  ChatPage.open(a); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  String label = find(a.getWindow().getDecorView(), "Download Qwen3.5 0.8B Instruct");
  /* The foss build has no model downloads by design, so the card is correctly absent there. */
  org.junit.Assume.assumeTrue("this flavour allows model downloads", in.aicon.hisab.platform.Platform.llm().downloadAllowed());
  assertNotNull("the card must offer the download itself", label);
  assertTrue("the size must be on the button: " + label, label.contains("533 MB"));
 }

 @Test public void theComposerTurnsUsableWhenTheModelArrives() throws Exception {
  for (AiModels.M m : AiModels.ALL) AiModels.delete(a, m);
  ChatPage.open(a); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  org.junit.Assume.assumeTrue("this flavour allows model downloads", in.aicon.hisab.platform.Platform.llm().downloadAllowed());
  assertFalse(ModelChat.ready(a));
  View send = a.root.findViewWithTag("chatSend");
  assertEquals(L.t("Send, needs a model"), String.valueOf(send.getContentDescription()));
  /* What a finished download leaves behind. */
  AiModels.M m = ModelChat.floor();
  File f = AiModels.file(a, m); f.getParentFile().mkdirs(); f.createNewFile(); AiModels.mark(a, m);
  ChatPage.rebuildFooter(a); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertTrue(ModelChat.ready(a));
  View after = a.root.findViewWithTag("chatSend");
  assertEquals(L.t("Send"), String.valueOf(after.getContentDescription()));
  /* The box has to stop asking for a model too, not only the button. */
  View box = a.root.findViewWithTag("chatInput");
  /* The placeholder is his own word for the box now, model or no model. */
  assertEquals(L.t("Ask Hisab..."), String.valueOf(((android.widget.EditText) box).getHint()));
 }
}
