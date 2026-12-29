/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.widget.TextView;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Two defects from his phone, held down so they cannot come back: a greeting gets a greeting instead of a spending
 * total, and a notice about the model is never dressed as the reply.
 */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ChatRoutingTest {

 private static MainActivity app() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics();
  Db d = a.db.getWritableDatabase();
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',1671500,?,1,0,0,'invented row',0,0,'')", new Object[]{LocalDate.now().toString()});
  return a;
 }

 /** 1. His words from the screenshot, and the neighbours of them, are greetings: no figure, no ledger, a reply. */
 @Test public void aGreetingGetsAGreetingAndNoSpendingTotal() {
  for (String s : new String[]{"Hi, how are you,", "hi how are you", "Hello!", "hey there", "good morning", "How are you?", "namaskaram", "ഹലോ"}) {
   ChatBrain.Reply r = ChatBrain.ask(StoreFor.test(), s, LocalDate.now());
   assertTrue("no money intent for: " + s, r.intent.isEmpty());
   assertTrue("answered directly for: " + s, r.direct);
   assertFalse("no spending total in the reply for: " + s, r.text.contains("16,715"));
   assertFalse("and nothing about spending for: " + s, r.text.toLowerCase(Locale.ROOT).contains("spent"));
  }
 }

 /** 2. A real money question still reaches the ledger, so the greeting fix did not close that path. */
 @Test public void aMoneyQuestionStillGetsTheLedger() {
  ChatBrain.Reply r = ChatBrain.ask(StoreFor.test(), "How much did I spend this month", LocalDate.now());
  assertFalse("this is a money question", r.intent.isEmpty());
  assertTrue("and it carries the total", r.text.contains("16,715"));
 }

 /** 3. Hisab Tiny is Hisab's own format: the header never asks the AI engine to open it, so the red
  *  "Could not open the model file" cannot appear for it. */
 @Test public void theTinyModelIsNeverOpenedByTheAiEngine() throws Exception {
  MainActivity a = app();
  File f = AiModels.file(a, AiModels.TINY); f.getParentFile().mkdirs();
  try (OutputStream o = new FileOutputStream(f)) { o.write(new byte[]{1, 2, 3, 4}); }
  AiModels.mark(a, AiModels.TINY);
  a.db.setPref("aiModel", AiModels.TINY.id);
  assertEquals(AiModels.TINY, ModelChat.current(a));

  AiEngine.warmError = "Could not open the model file.";
  TextView st = new TextView(a);
  ModelChat.status(a, st);
  assertFalse("the red engine error must not be shown for the tiny model", st.getText().toString().contains("Could not open"));
  assertTrue("it says where the tiny model runs instead: " + st.getText(), st.getText().toString().contains("own small runtime"));
 }

 /** 4. A notice about the model never becomes a chat bubble: the answer is the only thing added. */
 @Test public void aModelNoticeIsNeverTheReply() throws Exception {
  MainActivity a = app();
  File f = AiModels.file(a, AiModels.TINY); f.getParentFile().mkdirs();
  try (OutputStream o = new FileOutputStream(f)) { o.write(new byte[]{1, 2, 3, 4}); }
  AiModels.mark(a, AiModels.TINY);
  a.db.setPref("aiModel", AiModels.TINY.id);
  ChatPage.toyWarned = false; ChatPage.toyNote = ""; ChatPage.LOG.clear();

  ChatPage.run(a, "Hi, how are you,");

  for (String[] e : ChatPage.LOG) assertFalse("a model notice was put in the transcript: " + e[1], e[1].contains("cannot reliably answer money questions"));
  assertTrue("the greeting is in the transcript", ChatPage.LOG.get(ChatPage.LOG.size() - 1)[1].toLowerCase(Locale.ROOT).startsWith("hello"));
  assertTrue("and the notice was kept for the model chip", ChatPage.toyNote.contains("cannot reliably answer"));
 }

 /** A Store for the pure routing checks, opened once and reused. */
 static final class StoreFor {
  static Store s;
  static Store test() {
   if (s == null) { s = new Store(RuntimeEnvironment.getApplication()); s.wipe(); s.seedBasics();
    s.getWritableDatabase().execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',1671500,?,1,0,0,'invented row',0,0,'')", new Object[]{LocalDate.now().toString()}); }
   return s;
  }
 }
}
