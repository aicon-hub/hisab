/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;
import java.util.*;
import java.util.concurrent.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class ModelChatTest {
 static class Fake implements AiEngine.Backend {
  List<byte[]> out = new ArrayList<>(); int i; int loadResult; String[] lastRoles, lastTexts; int loads;
  public int load(String p, int n, int t) { loads++; return loadResult; }
  public String chatPrompt(String[] r, String[] t) { lastRoles = r; lastTexts = t; return "<bos>p"; }
  List<List<byte[]>> seq = new ArrayList<>(); int run;
  public int begin(String p, float t) { if (run < seq.size()) { out = seq.get(run); run++; } i = 0; return 5; }
  public byte[] next() { return i < out.size() ? out.get(i++) : null; }
  public void stop() { }
  public void unload() { }
 }
 AiModels.M model;
 MainActivity setup(Fake f) throws Exception {
  for (int k = 0; k < 100 && AiEngine.running; k++) Thread.sleep(50); AiEngine.running = false; /* a slow earlier answer must not block this test */
  MainActivity a = ShotTest.start(false); AiEngine.backend = f; AiEngine.loadedId = ""; model = AiModels.ALL[2];
  AiModels.delete(a, model); java.io.File mf = AiModels.file(a, model); mf.createNewFile(); new java.io.File(mf.getPath() + ".ok").createNewFile();
  a.db.setPref("aiModel", model.id); ChatPage.LOG.clear(); return a;
 }
 @After public void tearDown() { AiEngine.backend = AiEngine.JNI; AiEngine.loadedId = ""; }

 @Test public void utf8Boundaries() {
  byte[] ok = "a\u0d2e".getBytes(java.nio.charset.StandardCharsets.UTF_8); assertEquals(ok.length, AiEngine.utf8Complete(ok));
  assertEquals(1, AiEngine.utf8Complete(new byte[]{'a', (byte) 0xE0, (byte) 0xB4}));
  assertEquals(0, AiEngine.utf8Complete(new byte[]{(byte) 0xE0}));
 }
 @Test public void answerStreamsAndKeepsTimingAndHistory() throws Exception {
  Fake f = new Fake(); byte[] ml = "\u0d2e".getBytes("UTF-8");
  f.out.add("Hel".getBytes()); f.out.add(new byte[]{ml[0], ml[1]}); f.out.add(new byte[]{ml[2]}); f.out.add("lo".getBytes());
  MainActivity a = setup(f); ChatPage.open(a);
  ChatPage.LOG.add(new String[]{"me", "hi there", ""});
  CountDownLatch l = new CountDownLatch(1);
  ModelChat.send(a, "hi there", null, ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertFalse(AiEngine.running); String[] last = ChatPage.LOG.get(ChatPage.LOG.size() - 1);
  assertEquals("Hel\u0d2elo", last[1]); assertTrue(last[2].startsWith("AI model")); assertTrue(last[2].contains("4 pieces"));
  assertEquals("system", f.lastRoles[0]); assertEquals("user", f.lastRoles[f.lastRoles.length - 1]); assertEquals("hi there", f.lastTexts[f.lastTexts.length - 1]);
  assertEquals(1, f.loads);
  // second question: model stays loaded, previous answer goes in as history
  f.i = 0; ChatPage.LOG.add(new String[]{"me", "again", ""});
  ModelChat.send(a, "again", null, ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  assertEquals(1, f.loads); assertTrue(Arrays.asList(f.lastRoles).contains("assistant"));
 }
 /** Waits for the answer to finish and for any automatic second attempt to finish too, then drains the main looper. */
 static void settle() throws Exception {
  for (int k = 0; k < 400; k++) {
   org.robolectric.shadows.ShadowLooper.idleMainLooper();
   if (!AiEngine.running) {
    Thread.sleep(80); org.robolectric.shadows.ShadowLooper.idleMainLooper();
    if (!AiEngine.running) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); return; }
   }
   Thread.sleep(20);
  }
 }

 /** The model reasoned and stopped without an answer: the app asks once more plainly and shows that answer. */
 @Test public void reasoningWithoutAnAnswerIsAskedAgainOnce() throws Exception {
  Fake f = new Fake();
  List<byte[]> thinking = new ArrayList<>(); thinking.add("Thinking Process:\n\n1. **Analyze the Request:** the user says hello.\n".getBytes("UTF-8"));
  List<byte[]> answer = new ArrayList<>(); answer.add("Hi! How can I help with your money today?".getBytes("UTF-8"));
  f.seq.add(thinking); f.seq.add(answer);
  MainActivity a = setup(f); ChatPage.open(a);
  ChatPage.LOG.add(new String[]{"me", "hello", ""});
  ModelChat.send(a, "hello", null, ChatPage.LOG, () -> { });
  settle();
  String[] last = ChatPage.LOG.get(ChatPage.LOG.size() - 1);
  assertEquals("Hi! How can I help with your money today?", last[1]);
  assertEquals(2, f.run);
  assertTrue("the second attempt must ask for the answer with no reasoning", f.lastTexts[0].startsWith(ModelChat.PLAIN));
  assertTrue(f.lastTexts[0].contains("Do not think out loud"));
  assertFalse(AiEngine.thinkCut);
 }

 /** A real answer after the reasoning is shown as it is, with no second attempt. */
 @Test public void reasoningThenAnswerNeedsNoSecondAttempt() throws Exception {
  Fake f = new Fake();
  List<byte[]> one = new ArrayList<>();
  one.add("Thinking Process:\n\n1. **Analyze:** greet.\n\nHi there, ready when you are.".getBytes("UTF-8"));
  f.seq.add(one);
  MainActivity a = setup(f); ChatPage.open(a);
  ChatPage.LOG.add(new String[]{"me", "hi", ""});
  ModelChat.send(a, "hi", null, ChatPage.LOG, () -> { });
  settle();
  String[] last = ChatPage.LOG.get(ChatPage.LOG.size() - 1);
  assertEquals("Hi there, ready when you are.", last[1]);
  assertEquals(1, f.run);
  assertFalse(f.lastTexts[0].startsWith(ModelChat.PLAIN));
 }

 /** Asking for Malayalam tells the model to answer in Malayalam, not about Malayalam. */
 @Test public void malayalamRequestCarriesAMalayalamInstruction() throws Exception {
  Fake f = new Fake();
  List<byte[]> one = new ArrayList<>(); one.add("\u0d28\u0d2e\u0d38\u0d4d\u0d15\u0d3e\u0d30\u0d02".getBytes("UTF-8"));
  f.seq.add(one);
  MainActivity a = setup(f); ChatPage.open(a);
  assertTrue(ModelChat.wantsMalayalam("Can you talk in malayalam language"));
  assertTrue(ModelChat.wantsMalayalam("\u0d0e\u0d28\u0d4d\u0d24\u0d4a\u0d15\u0d4d\u0d15\u0d46 \u0d35\u0d3f\u0d36\u0d47\u0d37\u0d02"));
  assertFalse(ModelChat.wantsMalayalam("what did I spend on tea"));
  ChatPage.LOG.add(new String[]{"me", "Can you talk in malayalam language", ""});
  ModelChat.send(a, "Can you talk in malayalam language", null, ChatPage.LOG, () -> { });
  settle();
  assertTrue(f.lastTexts[0].contains("\u0d2e\u0d32\u0d2f\u0d3e\u0d33\u0d02"));
 }

 @Test public void loadFailureIsSaidInPlainWords() throws Exception {
  Fake f = new Fake(); f.loadResult = 2; MainActivity a = setup(f); ChatPage.open(a);
  ChatPage.LOG.add(new String[]{"me", "q", ""});
  ModelChat.send(a, "q", null, ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  String t = ChatPage.LOG.get(ChatPage.LOG.size() - 1)[1]; assertTrue(t, t.contains("Not enough memory"));
 }
 /** No engine and no model: a question keeps its words, the transcript says why, and the model sheet opens instead of a toast. */
 @Test public void questionWithoutAModelKeepsItsWords() throws Exception {
  MainActivity a = ShotTest.start(false); AiEngine.backend = AiEngine.JNI; ChatPage.LOG.clear(); ChatPage.open(a);
  assertFalse(ModelChat.ready(a));
  android.widget.EditText in = a.root.findViewWithTag("chatInput"); android.view.View send = a.root.findViewWithTag("chatSend");
  assertNotNull(in); assertNotNull(send);
  in.setText("Hlo"); send.performClick();
  assertEquals("Hlo", in.getText().toString());
  assertEquals("Hlo", ChatPage.draft);
  assertTrue(ChatPage.LOG.get(ChatPage.LOG.size() - 1)[1].contains("needs a model"));
  for (String[] m : ChatPage.LOG) assertFalse("the question must not be left in the transcript as asked: " + m[1], "me".equals(m[0]) && "Hlo".equals(m[1]));
 }
 /** A typed entry still works with no model at all: Hisab's own parser handles it. */
 @Test public void entryStillWorksWithoutAModel() throws Exception {
  MainActivity a = ShotTest.start(false); AiEngine.backend = AiEngine.JNI; ChatPage.LOG.clear(); ChatPage.open(a);
  assertFalse(ModelChat.ready(a));
  assertTrue(ChatPage.submit(a, "tea 20"));
  assertNotNull(ChatPage.pending); assertEquals("add", ChatPage.pending.act);
 }
 @Test public void engineMissingCardAppearsWithoutBackend() throws Exception {
  MainActivity a = ShotTest.start(false); AiEngine.backend = AiEngine.JNI; ChatPage.LOG.clear(); ChatPage.open(a);
  assertFalse(AiEngine.installed(a)); assertNotNull(a.root.findViewWithTag("chatInput"));
 }
 @Test public void variantPick() {
  assertEquals(0, AiEngine.pick(" fp asimd")); assertEquals(1, AiEngine.pick(" fp asimd asimddp")); assertEquals(2, AiEngine.pick(" fp asimd asimddp i8mm"));
  assertTrue(AiEngine.size() > 6_000_000L);
 }
 @Test public void readOffMeansNoDataReachesModel() throws Exception {
  Fake f = new Fake(); f.out.add("ok".getBytes()); MainActivity a = setup(f); ChatPage.open(a);
  /* Built in and on by default since 1.0.69; the switch turns it off. */
  assertTrue(ChatPage.read(a)); assertTrue(ChatPage.write(a)); assertTrue(ChatPage.memory(a));
  a.db.setPref("chatRead", "0"); assertFalse(ChatPage.read(a));
  ChatPage.LOG.add(new String[]{"me", "how much did I spend", ""});
  ModelChat.send(a, "how much did I spend", null, ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  assertEquals(ModelChat.SYSTEM, f.lastTexts[0]);
 }
 /** General mode is picked before anything runs: no ledger, no actions, plain chat prompt. */
 @Test public void generalModeNeverTouchesTheLedgerOrTheActions() throws Exception {
  Fake f = new Fake(); f.out.add("ok".getBytes()); MainActivity a = setup(f); ChatPage.open(a);
  a.db.setPref("chatMode", "general");
  int n = a.db.recent(100000).size();
  ChatPage.submit(a, "tea 20");
  assertNull("general mode must not offer an entry action", ChatPage.pending);
  assertEquals(n, a.db.recent(100000).size());
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  assertEquals(ModelChat.SYSTEM, f.lastTexts[0]);
  a.db.setPref("chatMode", "hisab");
 }
 @Test public void readOnGivesExactFacts() throws Exception {
  Fake f = new Fake(); f.out.add("ok".getBytes()); MainActivity a = setup(f); ChatPage.open(a);
  String facts = ModelChat.facts(a, "food spend this month", ChatBrain.ask(a.db, "food spend this month", java.time.LocalDate.now()));
  assertTrue(facts.length() > 20 && facts.length() <= 2400);
  ChatPage.LOG.add(new String[]{"me", "q", ""});
  ModelChat.send(a, "q", facts, ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); /* the answer is logged on the UI thread after running turns false */
  assertTrue(f.lastTexts[0].startsWith(ModelChat.SYSTEM_DATA)); assertTrue(ChatPage.LOG.get(ChatPage.LOG.size() - 1)[2].contains("Hisab data"));
 }
 @Test public void writeOffNeverChangesEntriesAndWriteOnNeedsConfirm() throws Exception {
  Fake f = new Fake(); MainActivity a = setup(f); ChatPage.open(a); int n = a.db.recent(100000).size();
  a.db.setPref("chatWrite", "0"); ChatPage.submit(a, "tea 20");
  assertNull(ChatPage.pending); assertEquals(n, a.db.recent(100000).size());
  a.db.setPref("chatWrite", "1"); ChatPage.submit(a, "tea 20");
  assertNotNull(ChatPage.pending); assertEquals(n, a.db.recent(100000).size());
  ChatPage.confirm(a); assertEquals(n + 1, a.db.recent(100000).size());
 }
 private static void addTx(Store db, String cat, long amount, String day) {
  Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = amount; t.day = day; t.account = db.accounts().get(0).id; t.note = "bulk-test";
  for (Store.Cat c : db.categories("expense")) if (c.name.equalsIgnoreCase(cat)) t.cat = c.id;
  db.save(t);
 }
 private static int liveNotes(Store db) { int n = 0; for (Store.Tx x : db.recent(100000)) if ("bulk-test".equals(x.note)) n++; return n; }
 @Test public void deleteAllFoodAsksThenTrashesOnlyFoodAndUndoBringsItBack() throws Exception {
  Fake f = new Fake(); MainActivity a = setup(f); a.db.wipe(); a.db.seedBasics(); ChatPage.open(a);
  for (int i = 1; i <= 3; i++) addTx(a.db, "Food", 100 * i, "2026-05-0" + i);
  for (int i = 1; i <= 2; i++) addTx(a.db, "Transport", 50 * i, "2026-05-1" + i);
  a.db.setPref("chatAsked", "1"); a.db.setPref("chatWrite", "0"); ChatPage.submit(a, "delete all food entries");
  assertNull("Write off: no card", ChatPage.pending); assertEquals(5, liveNotes(a.db));
  a.db.setPref("chatWrite", "1"); ChatPage.submit(a, "delete all food entries");
  assertNotNull(ChatPage.pending); assertEquals("deleteMany", ChatPage.pending.act); assertEquals(3, ChatPage.pending.txs.size());
  assertTrue(ChatPage.pending.text.contains("3 Food entries")); assertEquals("nothing changes before Confirm", 5, liveNotes(a.db));
  ChatPage.confirm(a);
  for (int k = 0; k < 120 && liveNotes(a.db) != 2; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(25); }
  assertEquals("only the 2 transport entries remain", 2, liveNotes(a.db));
  for (int k = 0; k < 40 && !Undo.available(a, System.currentTimeMillis()); k++) Thread.sleep(25);
  assertTrue(Undo.available(a, System.currentTimeMillis()));
 }
 @Test public void vagueDeleteAllAsksWhichEntriesAndChangesNothing() throws Exception {
  Fake f = new Fake(); MainActivity a = setup(f); a.db.wipe(); a.db.seedBasics(); addTx(a.db, "Food", 100, "2026-05-01");
  ChatBrain.Reply r = ChatBrain.ask(a.db, "delete all", java.time.LocalDate.of(2026, 6, 1));
  assertEquals("", r.act); assertTrue(r.text.startsWith("Which entries?")); assertEquals(1, liveNotes(a.db));
  ChatBrain.Reply e = ChatBrain.ask(a.db, "delete everything", java.time.LocalDate.of(2026, 6, 1));
  assertEquals("deleteMany", e.act); assertEquals(1, e.txs.size());
 }
 @Test public void settingsByChatNeedConfirmAndLockTopicsAreRefused() throws Exception {
  Fake f = new Fake(); MainActivity a = setup(f); ChatPage.open(a); a.db.setPref("chatAsked", "1");
  assertEquals("Dark", ChatSettings.parse("switch to dark mode").value); assertEquals("Large", ChatSettings.parse("set text size to large").value);
  assertEquals("USD", ChatSettings.parse("change currency to USD").value); assertEquals("1", ChatSettings.parse("turn off animations").value);
  assertEquals("0", ChatSettings.parse("turn off vibration on every tap").value); assertEquals("500000", ChatSettings.parse("set daily limit to 5000").value);
  assertNull(ChatSettings.parse("set my pin to 1234")); assertNull(ChatSettings.parse("turn off app lock")); assertNull(ChatSettings.parse("spinach 40"));
  a.db.setPref("chatWrite", "1"); a.db.setPref("appearance", "Light");
  ChatPage.submit(a, "switch to dark mode"); assertNotNull(ChatPage.pending); assertEquals("setting", ChatPage.pending.act); assertEquals("Light", a.db.pref("appearance", ""));
  ChatPage.confirm(a); assertEquals("Dark", a.db.pref("appearance", ""));
  ChatPage.submit(a, "change my pin"); assertNull(ChatPage.pending); assertTrue(ChatPage.LOG.get(ChatPage.LOG.size() - 1)[1].contains("only be changed in Settings"));
  a.db.setPref("chatWrite", "0"); ChatPage.submit(a, "switch to light mode"); assertNull(ChatPage.pending); assertEquals("Dark", a.db.pref("appearance", ""));
 }
 @Test public void historySavedOnlyWhenAllowed() throws Exception {
  Fake f = new Fake(); MainActivity a = setup(f); ChatPage.open(a);
  ChatPage.LOG.add(new String[]{"me", "secret", ""}); a.db.setPref("chatSave", "0"); ChatPage.save(a); assertEquals("", a.db.pref("chatLog", ""));
  a.db.setPref("chatSave", "1"); ChatPage.save(a); assertTrue(a.db.pref("chatLog", "").contains("secret"));
  ChatPage.LOG.clear(); ChatPage.load(a); assertEquals(1, ChatPage.LOG.size());
 }
 @Test public void loopingModelIsStoppedAndTrimmed() throws Exception {
  Fake f = new Fake(); for (int k = 0; k < 400; k++) f.out.add("Total spent on fun: 10,025. ".getBytes());
  MainActivity a = setup(f); ChatPage.open(a); ChatPage.LOG.add(new String[]{"me", "q", ""});
  ModelChat.send(a, "q", null, ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertTrue(AiEngine.tokens < 100); String[] last = ChatPage.LOG.get(ChatPage.LOG.size() - 1); assertTrue(last[2], last[2].contains("repeating"));
  assertTrue(last[1], last[1].split("10,025", -1).length - 1 <= 7);
 }
 @Test public void lengthCapStopsLongAnswers() throws Exception {
  Fake f = new Fake(); for (int k = 0; k < 1400; k++) f.out.add(("w" + k + " ").getBytes());
  MainActivity a = setup(f); ChatPage.open(a); ChatPage.LOG.add(new String[]{"me", "q", ""});
  ModelChat.send(a, "q", null, ChatPage.LOG, () -> { });
  settle();
  assertEquals(1000, AiEngine.tokens); String[] lastE = ChatPage.LOG.get(ChatPage.LOG.size() - 1); assertTrue("tokens=" + AiEngine.tokens + " capped=" + AiEngine.capped + " text=" + lastE[1] + " note=" + lastE[2], lastE[2].contains("cut off"));
 }
 @Test public void numberCheck() {
  assertTrue(ModelChat.numbersOk("You spent 10,025 this month, 3 times", "Spent 10025.00 total"));
  assertTrue(ModelChat.numbersOk("You spent 10,025.50", "Spent 10,025.50"));
  assertFalse(ModelChat.numbersOk("You spent 10,026", "Spent 10,025"));
 }
 @Test public void groundedAnswerReplacesInventedNumbers() throws Exception {
  Fake f = new Fake(); f.out.add("You spent 99,999 on food.".getBytes());
  MainActivity a = setup(f); ChatPage.open(a); ChatPage.LOG.add(new String[]{"me", "food?", ""});
  ModelChat.send(a, "food?", "facts", "Food this month: 2,295", ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  String[] last = ChatPage.LOG.get(ChatPage.LOG.size() - 1); assertEquals("Food this month: 2,295", last[1]); assertEquals(ModelChat.SYSTEM_GROUND, f.lastTexts[0]);
  f.i = 0; f.out.clear(); f.out.add("Food was 2,295 this month.".getBytes()); ChatPage.LOG.add(new String[]{"me", "food?", ""});
  ModelChat.send(a, "food?", "facts", "Food this month: 2,295", ChatPage.LOG, () -> { });
  for (int k = 0; k < 100 && AiEngine.running; k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(50); }
  Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertEquals("Food was 2,295 this month.", ChatPage.LOG.get(ChatPage.LOG.size() - 1)[1]);
 }
 @Test public void phoneLockRecoveryNeedsAPhoneLock() throws Exception {
  MainActivity a = ShotTest.start(false);
  org.robolectric.shadows.ShadowKeyguardManager k = org.robolectric.Shadows.shadowOf((android.app.KeyguardManager) a.getSystemService(android.content.Context.KEYGUARD_SERVICE));
  k.setIsDeviceSecure(false); assertFalse(Lock.phoneLockSet(a)); assertNull(Lock.phoneLockIntent(a));
  k.setIsDeviceSecure(true); assertTrue(Lock.phoneLockSet(a)); assertNotNull(Lock.phoneLockIntent(a));
  Lock.set(a.db, "1234"); assertTrue(Lock.enabled(a.db)); Lock.clear(a.db); assertFalse(Lock.enabled(a.db));
 }
 @Test public void ledgerMonthSwipeDirection() throws Exception {
  MainActivity a = ShotTest.start(false); java.time.YearMonth m0 = a.ledgerMonth;
  android.widget.TextView t = new android.widget.TextView(a); int[] c = {0, 0};
  LedgerPage.swipeMonth(a, t, () -> c[0]++, () -> c[1]++);
  java.util.function.BiConsumer<Float, Float> swipe = (x0, x1) -> {
   long now = android.os.SystemClock.uptimeMillis();
   t.dispatchTouchEvent(android.view.MotionEvent.obtain(now, now, android.view.MotionEvent.ACTION_DOWN, x0, 10, 0));
   t.dispatchTouchEvent(android.view.MotionEvent.obtain(now, now + 50, android.view.MotionEvent.ACTION_MOVE, (x0 + x1) / 2, 10, 0));
   t.dispatchTouchEvent(android.view.MotionEvent.obtain(now, now + 100, android.view.MotionEvent.ACTION_MOVE, x1, 10, 0));
   t.dispatchTouchEvent(android.view.MotionEvent.obtain(now, now + 120, android.view.MotionEvent.ACTION_UP, x1, 10, 0));
  };
  swipe.accept(400f, 100f); assertEquals(1, c[0]); assertEquals(0, c[1]);
  swipe.accept(100f, 400f); assertEquals(1, c[1]);
 }
 @Test public void ledgerSearchHasClearButton() throws Exception {
  MainActivity a = ShotTest.start(false); a.ledgerQuery = ""; android.view.View v = LedgerPage.build(a);
  assertNull(v.findViewWithTag("clearSearch"));
  a.ledgerQuery = "tea"; v = LedgerPage.build(a); android.view.View x = v.findViewWithTag("clearSearch"); assertNotNull(x);
  x.performClick(); assertEquals("", a.ledgerQuery);
 }
}
