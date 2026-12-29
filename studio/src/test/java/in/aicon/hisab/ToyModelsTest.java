/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.File;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The experimental tiny models are real, are never a default, and the chat says once what they cannot do. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ToyModelsTest {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); ChatPage.LOG.clear(); ChatPage.toyWarned = false; ChatPage.toyNote = ""; }
 @After public void stop() { AiEngine.backend = AiEngine.JNI; AiEngine.loadedId = ""; ChatPage.toyWarned = false; ChatPage.toyNote = ""; }

 @Test public void theTwoTinyModelsAreRealAndCarryTheirFacts() {
  assertEquals(2, AiModels.EXPERIMENTAL.length);
  AiModels.M smol = AiModels.EXPERIMENTAL[0], tiny = AiModels.EXPERIMENTAL[1];
  assertEquals(105454432L, smol.size); assertEquals("apache-2.0", smol.licence);
  assertEquals(114060736L, tiny.size); assertEquals("mit", tiny.licence);
  assertTrue(smol.note.contains("27 of 42")); assertTrue(smol.note.contains("1 of 14"));
  assertTrue(tiny.note.contains("has not been measured"));
  assertEquals("Q8_0", AiModels.quant(tiny)); assertEquals("Q4", AiModels.quant(smol));
  for (AiModels.M m : AiModels.ALL) assertFalse("a tiny model must not be in the default set", AiModels.toy(m));
  assertFalse(AiModels.toy(ModelChat.floor()));
  assertEquals("Qwen3.5 0.8B Instruct", ModelChat.floor().name);
 }

 @Test public void aChosenTinyModelIsWarnedAboutOnce() throws Exception {
  AiEngine.backend = new ModelChatTest.Fake();
  AiModels.M tiny = AiModels.EXPERIMENTAL[1];
  File f = AiModels.file(a, tiny); f.getParentFile().mkdirs(); f.createNewFile(); AiModels.mark(a, tiny);
  a.db.setPref("aiModel", tiny.id);
  a.db.setPref("chatMode", "general");
  assertTrue(ModelChat.current(a) == tiny);
  ChatPage.submit(a, "hello"); ChatPage.submit(a, "hello again");
  /* The warning is a notice next to the model chip, never a chat reply: a notice dressed as an answer buries
     the real answer. It is still said exactly once, and it is not in the transcript at all. */
  assertNotNull(ChatPage.toyNote);
  assertTrue(ChatPage.toyNote.startsWith("This model cannot reliably answer money questions"));
  int inLog = 0; for (String[] m : ChatPage.LOG) if (m[1].startsWith("This model cannot reliably answer money questions")) inLog++;
  assertEquals(0, inLog);
  String first = ChatPage.toyNote;
  ChatPage.submit(a, "hello a third time");
  assertEquals("said once, not on every message", first, ChatPage.toyNote);
 }
}
