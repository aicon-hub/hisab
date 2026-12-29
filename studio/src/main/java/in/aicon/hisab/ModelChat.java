/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.widget.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The AI model half of Ask Hisab: a model downloaded to this phone answers; Hisab code supplies exact facts when Read is on. */
final class ModelChat {
 /** The one warning a reader has to see without tapping anything, so the bubble carries it too (ChatPage). */
 static final String UNCHECKED = "Warning: some numbers here are not from your Hisab data. Do not trust them.";
 private ModelChat() {}
 static final String SYSTEM = "You are a helpful assistant inside the Hisab money app. Answer like a normal AI chat, clearly and briefly. You cannot see the user's Hisab entries now, so never invent their numbers. If asked about their own data, tell them to switch on Read in the chat settings.";
 static final String SYSTEM_DATA = "You are the assistant inside the Hisab money app. The user allowed you to read their Hisab data. Use ONLY the facts below for anything about their money. The numbers in the facts are exact: copy them, never change, add up or invent numbers. If the facts do not answer the question, say what is missing. Answer briefly.\nFACTS FROM HISAB:\n";
 /** Sent instead of the normal system text when the model reasoned without answering and the question is asked again. */
 static final String PLAIN = "Answer the user's message directly. Do not think out loud. Do not write a reasoning, a plan or an analysis. Do not write the words Thinking Process. Start your reply with the answer itself.";
 /** Added when the user asked for Malayalam or wrote in it. */
 static final String MALAYALAM = "The user wants Malayalam: write your reply in Malayalam using Malayalam script (മലയാളം). Do not reply in English and do not talk about the language, just answer in Malayalam.";
 static final String SYSTEM_GROUND = "You are inside the Hisab money app. Below is the exact answer Hisab already worked out from the user's own entries. Say it to the user in one or two friendly sentences. Copy every number exactly as written. Never add, remove, change or calculate a number.";
 private static java.lang.ref.WeakReference<TextView> liveViewW, liveStatW;
 static void live(TextView view, TextView stat) { liveViewW = new java.lang.ref.WeakReference<>(view); liveStatW = new java.lang.ref.WeakReference<>(stat); }
 static void release() { liveViewW = null; liveStatW = null; }
 private static final android.os.Handler H = new android.os.Handler(android.os.Looper.getMainLooper());

 static boolean ready(MainActivity a) { return AiEngine.installed(a) && current(a) != null; }

 /** Engine and model set-up cards. Returns true when a model is ready to answer. */
 static boolean setup(MainActivity a, LinearLayout box, Runnable rebuild) {
  AiModels.repair(a, () -> a.runOnUiThread(rebuild));
  if (!in.aicon.hisab.platform.Platform.llm().downloadAllowed()) {
   LinearLayout card = Ui.card(a);
   card.addView(Ui.text(a, "AI models", 15, Ui.ink, true));
   card.addView(Ui.text(a, in.aicon.hisab.platform.Platform.llm().note(), 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 6, 0, 0));
   box.addView(card, Ui.lpm(-1, -2, 0, 0, 0, 10));
   return false;
  }
  if (!AiEngine.installed(a)) {
   LinearLayout card = Ui.card(a);
   card.addView(Ui.text(a, "Step 1: the AI engine (about " + AiModels.mb(AiEngine.size()) + ")", 15, Ui.ink, true));
   card.addView(Ui.text(a, "A small program that runs the model on this phone (llama.cpp, MIT licence). It is downloaded once from Hisab's GitHub release, checked against its SHA-256, and kept in Hisab's private storage. Nothing about you is sent.", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 6, 0, 0));
   if (AiEngine.dl) {
    DlBar bar = new DlBar(a); bar.set(AiEngine.done / (float) AiEngine.size(), true); card.addView(bar, Ui.lpm(-1, -2, 0, 10, 0, 0));
    TextView st = Ui.text(a, (int) Math.min(100, AiEngine.done * 100 / AiEngine.size()) + "%", 12.5f, Ui.ink, true); card.addView(st, Ui.lpm(-1, -2, 0, 6, 0, 0));
    poll(a, bar, st);
   } else {
    TextView go = Ui.button(a, "Download engine", true); Ui.tap(go, () -> Sheets.confirm(a, "Download the AI engine?", AiModels.mb(AiEngine.size()) + " from github.com. It runs models on this phone only.", "Download", () -> {
     AiEngine.download(a, () -> { }, err -> a.runOnUiThread(() -> { if (err != null) Toast.makeText(a, err, Toast.LENGTH_LONG).show(); rebuild.run(); })); rebuild.run(); }));
    card.addView(go, Ui.lpm(-1, -2, 0, 10, 0, 0));
    if (AiEngine.dlError != null) card.addView(Ui.text(a, AiEngine.dlError, 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 6, 0, 0));
   }
   box.addView(card, Ui.lpm(-1, -2, 0, 0, 0, 10)); return false;
  }
  if (installed(a).isEmpty()) {
   /* One tap, on this card: the smallest model that can actually answer a money question, named with its size before he agrees. */
   final AiModels.M pick = floor();
   LinearLayout card = Ui.card(a);
   card.addView(Ui.text(a, "Step 2: download a model", 15, Ui.ink, true));
   card.addView(Ui.text(a, "The smallest model that can answer questions about your money. One tap, it stays on this phone, and you can cancel while it downloads.", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 4, 0, 0));
   boolean running = AiModels.busy() && AiModels.active == pick;
   long have = running ? AiModels.done : AiModels.partial(a, pick);
   if (running) {
    DlBar bar = new DlBar(a); bar.set(AiModels.done / (float) pick.size, true); card.addView(bar, Ui.lpm(-1, -2, 0, 10, 0, 0));
    TextView st = Ui.text(a, progressText(AiModels.done, pick.size), 12.5f, Ui.ink, true); card.addView(st, Ui.lpm(-1, -2, 0, 6, 0, 0));
    TextView stop = Ui.button(a, "Cancel", false); Ui.tap(stop, () -> { AiModels.pause(); rebuild.run(); }); card.addView(stop, Ui.lpm(-1, -2, 0, 8, 0, 0));
    pollDownload(a, bar, st, rebuild);
   } else {
    TextView go = Ui.button(a, (have > 0 ? "Resume " : "Download ") + pick.name + " · " + AiModels.mb(pick.size), true);
    Ui.tap(go, () -> {
     AiModels.startGuarded(a, pick, () -> { }, err -> a.runOnUiThread(() -> {
      if (err != null && !"paused".equals(err)) Toast.makeText(a, err, Toast.LENGTH_LONG).show();
      /* The composer was built before the model existed, so it is rebuilt here and the box becomes usable at once. */
      ChatPage.rebuildFooter(a); rebuild.run();
     }));
     rebuild.run();
    });
    card.addView(go, Ui.lpm(-1, -2, 0, 10, 0, 0));
    if (have > 0) card.addView(Ui.text(a, "Partly downloaded: " + AiModels.mb(have) + " of " + AiModels.mb(pick.size) + ". Tapping again carries on from there.", 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 6, 0, 0));
    TextView more = Ui.button(a, "Other models", false); Ui.tap(more, () -> ModelsPage.open(a)); card.addView(more, Ui.lpm(-1, -2, 0, 8, 0, 0));
   }
   box.addView(card, Ui.lpm(-1, -2, 0, 0, 0, 10)); return false;
  }
  return true;
 }

 /** Model picker and load status. */
 static void modelBar(MainActivity a, LinearLayout box, Runnable rebuild) {
  AiModels.M cur = current(a); if (cur == null) return;
  HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout pr = Ui.row(a);
  for (AiModels.M x : installed(a)) { TextView p = Ui.pill(a, x.name.replace(" Instruct", ""), x == cur); Ui.tap(p, () -> { if (AiEngine.running || AiEngine.loading) return; a.db.setPref("aiModel", x.id); rebuild.run(); }); pr.addView(p, Ui.lpm(-2, -2, 0, 0, 8, 0)); }
  hs.addView(pr); box.addView(hs, Ui.lpm(-1, -2, 0, 0, 0, 4));
  TextView st = Ui.text(a, "", 12, Ui.muted, false); box.addView(st, Ui.lpm(-1, -2, 0, 0, 0, 6));
  /* Hisab Tiny is Hisab's own format, not a GGUF: the AI engine cannot open it, so it is never warmed here. */
  if (cur != AiModels.TINY) { AiEngine.warm(a, cur, () -> a.runOnUiThread(() -> status(a, st))); status(a, st); if (AiEngine.loading) pollStatus(a, st); }
  else { st.setText(L.t("Hisab Tiny runs on Hisab's own small runtime. It phrases answers Hisab has worked out.")); }
 }
 static void status(MainActivity a, TextView st) {
  AiModels.M cur = current(a); if (cur == null) return;
  if (cur == AiModels.TINY) { st.setText(L.t("Hisab Tiny runs on Hisab's own small runtime. It phrases answers Hisab has worked out.")); return; }
  if (AiEngine.warmError != null && !AiEngine.loading && !cur.id.equals(AiEngine.loadedId)) st.setText(AiEngine.warmError);
  else if (AiEngine.loading) st.setText("Loading " + cur.name + "... " + (System.currentTimeMillis() - AiEngine.tWarm) / 1000 + " s");
  else if (cur.id.equals(AiEngine.loadedId)) st.setText("Model loaded and ready" + (AiEngine.loadMs > 0 ? " (took " + String.format(java.util.Locale.US, "%.1f", AiEngine.loadMs / 1000.0) + " s)" : "") + ". It frees its memory 5 minutes after the last answer.");
  else st.setText(L.t("Model not loaded. The first question loads it."));
 }
 static void pollStatus(MainActivity a, TextView st) { H.postDelayed(() -> { if (!st.isAttachedToWindow()) return; status(a, st); if (AiEngine.loading) pollStatus(a, st); }, 500); }

 static List<AiModels.M> installed(MainActivity a) { List<AiModels.M> l = new ArrayList<>(); for (AiModels.M m : AiModels.all()) if (AiModels.installed(a, m)) l.add(m); return l; }

 /** The smallest model in the catalogue that can hold a question about money. Anything smaller writes stories, not answers. */
 static AiModels.M floor() {
  AiModels.M best = null;
  for (AiModels.M m : AiModels.ALL) if (!m.hasProjector() && (best == null || m.size < best.size)) best = m;
  return best == null ? AiModels.ALL[0] : best;
 }

 static String progressText(long done, long size) { return (int) Math.min(100, done * 100 / size) + "%  " + AiModels.mb(done) + " of " + AiModels.mb(size); }

 static void pollDownload(MainActivity a, DlBar bar, TextView st, Runnable rebuild) {
  H.postDelayed(() -> {
   if (!st.isAttachedToWindow()) return;
   AiModels.M m = AiModels.active;
   if (m == null) { rebuild.run(); return; }
   bar.set(AiModels.done / (float) m.size, true); st.setText(progressText(AiModels.done, m.size));
   pollDownload(a, bar, st, rebuild);
  }, 400);
 }
 /** The tiny model's answer, or Hisab's own sentence when its sentence cannot be used. */
 private static void tiny(MainActivity a, AiModels.M m, String text, String ground, ChatBrain.Reply reply, List<String[]> log, Runnable rebuild) {
  if (ground == null || reply == null || reply.figures == null) {
   log.add(new String[]{"hisab", L.t("This model answers only questions about your money. Turn on Read in the chat settings to use it."), ""});
   rebuild.run(); return;
  }
  List<String> names = new ArrayList<>();
  try { for (Store.Cat c : a.db.categories(null)) if (c.name != null) names.add(c.name); } catch (Exception ignored) { }
  String said = TinyAsk.answer(a, m, text, reply, names.toArray(new String[0]));
  if (said != null) {
   log.add(new String[]{"hisab", said, L.t("Hisab's own figures, put into words by the tiny model. No number comes from the model.")});
  } else {
   log.add(new String[]{"hisab", ground, L.t("Hisab's own answer: the tiny model's sentence was not one Hisab could fill safely.")});
  }
  rebuild.run();
 }

 static AiModels.M current(MainActivity a) {
  List<AiModels.M> h = installed(a); if (h.isEmpty()) return null; String id = a.db.pref("aiModel", "");
  for (AiModels.M m : h) if (m.id.equals(id)) return m; return h.get(0);
 }
 static void poll(MainActivity a, DlBar bar, TextView st) {
  H.postDelayed(() -> { if (!AiEngine.dl || !bar.isAttachedToWindow()) return; bar.set(AiEngine.done / (float) AiEngine.size(), true); st.setText((int) Math.min(100, AiEngine.done * 100 / AiEngine.size()) + "%  " + AiModels.mb(AiEngine.done) + " of " + AiModels.mb(AiEngine.size())); poll(a, bar, st); }, 250);
 }

 static void paint() {
  TextView liveView = liveViewW == null ? null : liveViewW.get(), liveStat = liveStatW == null ? null : liveStatW.get();
  if (liveView == null || liveStat == null) return;
  String t = ChatText.split(AiEngine.live.toString())[0]; liveView.setText(t.isEmpty() ? "..." : Links.tappable(ChatText.md(t, 0))); Links.attach(liveView);
  String s = AiEngine.running ? AiEngine.stage : "";
  if (AiEngine.tokens > 0) s = AiEngine.tokens + " pieces, " + String.format(java.util.Locale.US, "%.1f", AiEngine.tps()) + " per second";
  liveStat.setText(s + (AiEngine.running ? (s.isEmpty() ? "" : "  ") + (System.currentTimeMillis() - AiEngine.tStart) / 1000 + " s" : ""));
 }

 /** Exact facts for the model, computed by Hisab code from the user's own entries. */
 static String facts(MainActivity a, String q, ChatBrain.Reply r) {
  StringBuilder b = new StringBuilder(); LocalDate today = LocalDate.now();
  b.append("Today is ").append(today).append(". Currency amounts are shown the way Hisab shows them.\n");
  if (r != null && !r.intent.isEmpty() && r.act.isEmpty()) {
   b.append("About the question (").append(r.intent).append("): ").append(r.text).append("\n");
   String src = ChatPage.sources(a, r); if (!src.isEmpty()) b.append("Entries used:\n").append(src).append("\n");
  }
  String[] qs = {"how much did I spend this month", "income this month", "top categories this month", "account balances", "who owes whom"};
  for (String x : qs) {
   try { ChatBrain.Reply s = ChatBrain.ask(a.db, x, today); if (!s.intent.isEmpty() && s.act.isEmpty() && b.indexOf(s.text) < 0) b.append(s.text).append("\n"); } catch (Exception ignored) { }
   if (b.length() > 900) break;
  }
  return b.length() > 1200 ? b.substring(0, 1200) : b.toString();
 }

 /** Numbers of two digits or more (or with a comma or decimal point), without commas. */
 static java.util.Set<String> nums(String t) {
  java.util.Set<String> out = new java.util.HashSet<>(); java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?").matcher(t);
  while (m.find()) { String x = m.group().replace(",", "").replaceAll("\\.0+$", ""); while (x.endsWith(".")) x = x.substring(0, x.length() - 1); if (x.length() >= 2 || m.group().contains(".")) out.add(x); }
  return out;
 }
 /** True when every number in the answer also appears in the source text. */
 static boolean numbersOk(String answer, String source) { java.util.Set<String> src = nums(source); for (String n : nums(answer)) if (!src.contains(n)) return false; return true; }

 static void send(MainActivity a, String text, String facts, List<String[]> log, Runnable rebuild) { send(a, text, facts, null, log, rebuild, false, false); }

 /** True when the message asks for Malayalam or is written in Malayalam script. */
 static boolean wantsMalayalam(String text) {
  if (text == null) return false;
  if (text.toLowerCase(java.util.Locale.ROOT).contains("malayalam") || text.contains("മലയാള")) return true;
  for (int i = 0; i < text.length(); i++) { char c = text.charAt(i); if (c >= 0x0D00 && c <= 0x0D7F) return true; }
  return false;
 }

 /** Sends the typed text to the model. facts is null when Read is off. ground is Hisab's own exact answer that the model may only put in words. */
 static void send(MainActivity a, String text, String facts, String ground, List<String[]> log, Runnable rebuild) { send(a, text, facts, ground, log, rebuild, false, false); }

 /** plain asks for the answer with no reasoning at all; retried is true on the one second attempt. */
 static void send(MainActivity a, String text, String facts, String ground, List<String[]> log, Runnable rebuild, boolean plain, boolean retried) {
  send(a, text, facts, ground, null, log, rebuild, plain, retried);
 }

 /** The tiny model answers from Hisab's own figures only: it writes the sentence, the figures are filled in here. */
 static void send(MainActivity a, String text, String facts, String ground, ChatBrain.Reply reply, List<String[]> log, Runnable rebuild) {
  send(a, text, facts, ground, reply, log, rebuild, false, false);
 }

 static void send(MainActivity a, String text, String facts, String ground, ChatBrain.Reply reply, List<String[]> log, Runnable rebuild, boolean plain, boolean retried) {
  AiModels.M m = current(a);
  if (m == null || !(m == AiModels.TINY || AiEngine.installed(a))) { ChatPage.needsModel(a, text); return; }
  if (m == AiModels.TINY) { tiny(a, m, text, ground, reply, log, rebuild); return; }
  List<String> roles = new ArrayList<>(), texts = new ArrayList<>(); roles.add("system");
  String sys = ground != null ? SYSTEM_GROUND : facts == null ? SYSTEM : SYSTEM_DATA + facts;
  if (plain) sys = PLAIN + (facts == null ? "" : "\nFACTS FROM HISAB:\n" + facts);
  if (wantsMalayalam(text)) sys = sys + " " + MALAYALAM;
  texts.add(sys);
  if (ground == null) {
   int budget = 2000; List<String[]> hist = new ArrayList<>();
   for (int i = log.size() - 2; i >= 0 && hist.size() < 4; i--) {
    String[] e = log.get(i); boolean me = "me".equals(e[0]); boolean mod = e.length > 2 && e[2].startsWith("AI model");
    if (!me && !mod) continue; if (budget - e[1].length() < 0) break; budget -= e[1].length(); hist.add(0, e);
   }
   for (String[] e : hist) { roles.add("me".equals(e[0]) ? "user" : "assistant"); texts.add(e[1]); }
   roles.add("user"); texts.add(text.length() > 3000 ? text.substring(0, 3000) : text);
  } else { roles.add("user"); texts.add("Question: " + text + "\nHisab's exact answer: " + ground); }
  final String used = facts == null ? "" : " Hisab data used (exact): " + (facts.length() > 500 ? facts.substring(0, 500) + "..." : facts).replace("\n", " ");
  AiEngine.cap = ground != null ? 420 : plain ? 320 : facts != null ? 700 : 1000;
  AiEngine.ask(a, m, roles.toArray(new String[0]), texts.toArray(new String[0]), ground != null ? 0.3f : plain ? 0.6f : facts == null ? 0.7f : 0.4f,
   () -> a.runOnUiThread(ModelChat::paint),
   err -> a.runOnUiThread(() -> {
    String[] parts = ChatText.split(AiEngine.live.toString());
    String ans = parts[0].trim(), why = parts[1].trim(); String note = "";
    if (AiEngine.repeated) note += " Stopped early: the model began repeating itself.";
    if (AiEngine.capped) note += " The answer was cut off.";
    if (AiEngine.thinkCut) note += " The reasoning was cut short so the answer could be asked for plainly.";
    /* Only reasoning came back, or the reply is still the model's plan: ask once more, plainly, instead of telling the user to ask again. */
    boolean planOnly = ChatText.looksLikePlan(ans);
    if (ground == null && err == null && !retried && (ans.isEmpty() || planOnly)) {
     AiEngine.stage = "Asking again for the answer"; a.runOnUiThread(ModelChat::paint);
     send(a, text, facts, null, log, rebuild, true, true); return;
    }
    if (ground != null) {
     if (ans.isEmpty() || !numbersOk(ans, ground)) { log.add(new String[]{"hisab", ground, "Hisab's own exact answer (the model's wording had a number that is not in your data, so it was not shown)." + note + used}); release(); rebuild.run(); return; }
     log.add(new String[]{"hisab", ans, "AI model wording of Hisab's exact answer, numbers checked. " + AiEngine.lastNote + note + used + (why.isEmpty() ? "" : "\n" + why)});
    } else if (!ans.isEmpty()) {
     if (facts != null && !numbersOk(ans, facts + " " + text)) note += " " + UNCHECKED;
     log.add(new String[]{"hisab", ans, "AI model " + (facts == null ? "(general knowledge, not checked against your data). " : "with your Hisab data. ") + AiEngine.lastNote + note + used + (why.isEmpty() ? "" : "\n" + why)});
    }
    else if (err != null) log.add(new String[]{"hisab", err, ""});
    else if (!why.isEmpty()) log.add(new String[]{"hisab", L.t("The model thought out loud but did not answer. Ask again."), ""});
    else log.add(new String[]{"hisab", "The model gave no answer.", ""});
    if (err != null && !ans.isEmpty()) log.add(new String[]{"hisab", "Stopped: " + err, ""});
    release(); rebuild.run();
   }));
  rebuild.run();
 }
}
