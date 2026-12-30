/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** "Ask Hisab": a chat where a model on this phone answers. Reading and writing the user's data are separate switches, both off until he turns them on. */
final class ChatPage {
 private ChatPage() { }
 /** [who, text, note]: who is "me" or "hisab". */
 static final List<String[]> LOG = new ArrayList<>();
 static ChatBrain.Reply pending;
 /** The entries a delete or a change could mean, when more than one could: he picks, the app never guesses. */
 static java.util.List<Store.Tx> choices;
 static String choiceAct = "";
 /** True while the chat page is on screen, so the model is not unloaded from under it. */
 static boolean pageOpen = false;
 static String draft = "";
 /** True once the experimental-model warning has been shown in this session. */
 static boolean toyWarned;
 /** Weak, so a closed chat page and its Activity can be freed. The views are held by the window while the page is open. */
 private static java.lang.ref.WeakReference<LinearLayout> topW, msgsW; private static java.lang.ref.WeakReference<ScrollView> scrollW;
 private static java.lang.ref.WeakReference<View> footerW;
 /** Rebuilds the composer in place, for when the model arrives and the box can answer questions. */
 /** The composer says what it can do. It is updated in place rather than swapped for a new view: the page pins it
  *  straight into the shell's FrameLayout with a layout link that a fresh view would not inherit, so a swap used to
  *  leave the old composer in place saying "needs a model" long after the model had arrived. */
 static void rebuildFooter(MainActivity a) {
  View foot = footerW == null ? null : footerW.get();
  if (foot == null) return;
  boolean ready = ModelChat.ready(a);
  View send = foot.findViewWithTag("chatSend");
  if (send != null) {
   send.setContentDescription(L.t(ready ? "Send" : "Send, needs a model"));
   if (send.getBackground() != null) send.getBackground().setTint(ready ? Ui.accent : Ui.surface2);
   if (send instanceof android.view.ViewGroup && ((android.view.ViewGroup) send).getChildCount() > 0) {
    View icon = ((android.view.ViewGroup) send).getChildAt(0);
    if (icon instanceof android.widget.ImageView) ((android.widget.ImageView) icon).setColorFilter(ready ? Ui.onAccent : Ui.muted);
   }
  }
  View in = foot.findViewWithTag("chatInput");
  if (in instanceof EditText) ((EditText) in).setHint(L.t("Ask Hisab..."));
 }
 private static LinearLayout top() { return topW == null ? null : topW.get(); }
 private static LinearLayout msgs() { return msgsW == null ? null : msgsW.get(); }
 private static ScrollView scroll() { return scrollW == null ? null : scrollW.get(); }
 /** Called when the Activity is destroyed. */
 static void release() { topW = null; msgsW = null; scrollW = null; pending = null; pageOpen = false; }
 private static void scrollDown() { ScrollView s = scroll(); if (s != null) s.post(() -> s.fullScroll(View.FOCUS_DOWN)); }
 private static int contentHeight(ScrollView s) { return s.getChildCount() == 0 ? 0 : s.getChildAt(0).getHeight(); }
 /** True while the strip above the messages is tucked away because the user is reading further down. */
 private static boolean stripHidden;
 /** The strip's own height, remembered so it can animate back to it after being collapsed. */
 private static int stripHeight;

 /** Slides the strip above the messages away while reading, and brings it back at the bottom. Animated, never a jump. */
 static void autoHide(MainActivity a, boolean show) { autoHide(a, show, true); }

 /** animate=false sets the end state at once; the render harness uses that, and so does a phone with animations off. */
 static void autoHide(MainActivity a, boolean show, boolean animate) {
  LinearLayout top = top();
  if (top == null || top.getParent() == null) return;
  if (stripHidden != show) return;
  stripHidden = !show;
  final LinearLayout strip = top;
  if (!show && strip.getHeight() > 0) stripHeight = strip.getHeight();
  boolean motion = animate && android.animation.ValueAnimator.areAnimatorsEnabled();
  if (!motion) { setStrip(strip, !show); return; }
  if (show) {
   setStrip(strip, false);
   strip.setTranslationY(-(stripHeight > 0 ? stripHeight : Ui.dp(120))); strip.setAlpha(0f);
   strip.animate().translationY(0f).alpha(1f).setDuration(170).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
  } else {
   strip.animate().translationY(-(stripHeight > 0 ? stripHeight : Ui.dp(120))).alpha(0f).setDuration(170)
    .setInterpolator(new android.view.animation.AccelerateInterpolator())
    .withEndAction(() -> { setStrip(strip, true); strip.setTranslationY(0f); strip.setAlpha(1f); }).start();
  }
 }

 /** Collapsed to nothing, or back to its own height. */
 private static void setStrip(LinearLayout strip, boolean hidden) {
  android.view.ViewGroup.LayoutParams p = strip.getLayoutParams();
  if (p != null) { p.height = hidden ? 0 : android.view.ViewGroup.LayoutParams.WRAP_CONTENT; strip.setLayoutParams(p); }
  strip.setVisibility(hidden ? View.GONE : View.VISIBLE);
 }

 /** After a rebuild: the strip keeps whatever state the user left it in. */
 private static void applyStrip(LinearLayout top) { setStrip(top, stripHidden); }
 private static final android.os.Handler H = new android.os.Handler(android.os.Looper.getMainLooper());

 /* Built in and on by default: the switch in Chat settings is the way to turn each one off. */
 static boolean read(MainActivity a) { return a.db.flag("chatRead", true); }
 static boolean write(MainActivity a) { return a.db.flag("chatWrite", true); }
 static boolean memory(MainActivity a) { return a.db.flag("chatSave", true); }
 /** "hisab" (money, entries, bills) or "general" (talk about anything else). Chosen before any action runs. */

 /** One compact row: back, the title, a Tiny pill, a new-chat button and an overflow that holds the rest. */
 static View header(MainActivity a, MainActivity.Layer[] ref) {
  LinearLayout r = Ui.row(a); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(8)); r.setTag("chatHeader");
  FrameLayout back = Ui.badge(a, "back", 40, Ui.surface, Ui.ink); r.addView(back, Ui.lp(Ui.dp(40), Ui.dp(40))); Ui.tap(back, () -> a.close(ref[0])); back.setContentDescription(L.t("Back"));
  /* The title carries its own status: the model and the promise that it runs here, in one quiet line. */
  LinearLayout title = Ui.col(a); title.setPadding(Ui.dp(12), 0, Ui.dp(8), 0);
  title.addView(Ui.big(a, "Ask Hisab", 21, Ui.ink));
  LinearLayout status = Ui.row(a); status.setGravity(Gravity.CENTER_VERTICAL); status.setPadding(0, Ui.dp(3), 0, 0);
  View dot = new View(a); GradientDrawable dg = new GradientDrawable(); dg.setShape(GradientDrawable.OVAL); dg.setColor(Ui.accent); dot.setBackground(dg);
  status.addView(dot, Ui.lpm(Ui.dp(6), Ui.dp(6), 0, 0, 6, 0));
  TextView st = Ui.text(a, L.t("Tiny, on this phone"), 11, Ui.muted, true); st.setTag("tinyPill"); status.addView(st);
  title.addView(status);
  r.addView(title, Ui.weight(1));
  FrameLayout nw = Ui.badge(a, "plus", 34, Ui.surface, Ui.ink); nw.setContentDescription(L.t("New chat")); nw.setTag("chatNew");
  Ui.tap(nw, () -> { if (AiEngine.running) return; LOG.clear(); pending = null; save(a); refresh(a); });
  r.addView(nw, Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 8, 0));
  TextView more = Ui.text(a, "\u22ee", 20, Ui.ink, true); more.setGravity(Gravity.CENTER); more.setBackground(Ui.solid(17, Ui.surface)); more.setContentDescription(L.t("More")); more.setTag("chatMore");
  Ui.tap(more, () -> more(a));
  r.addView(more, Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 0, 0));
  return r;
 }

 /** One sheet for everything the chat may use: the model, the settings, and what it may read or write. */
 static void more(MainActivity a) {
  LinearLayout c = Sheets.sheetBody(a, L.t("Ask Hisab settings"));
  LinearLayout model = Ui.row(a); model.setBackground(Ui.outline(Ui.surface, Ui.line, 18, 1)); model.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(12), Ui.dp(14)); model.setTag("moreModel");
  model.addView(Ui.badge(a, "spark", 34, Ui.accent, Ui.onAccent), Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 12, 0));
  LinearLayout mt = Ui.col(a); mt.addView(Ui.text(a, L.t("Model"), 13.5f, Ui.ink, true)); mt.addView(Ui.text(a, L.t("Tiny, on this phone"), 11.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 2, 0, 0));
  model.addView(mt, Ui.weight(1));
  model.addView(Ui.icon(a, "right", 16, Ui.muted), Ui.lpm(Ui.dp(16), Ui.dp(16), 8, 0, 2, 0));
  Ui.tap(model, () -> { a.closeTop(); ModelsPage.open(a); });
  c.addView(model, Ui.lpm(-1, -2, 0, 4, 0, 10));
  LinearLayout set = Ui.row(a); set.setBackground(Ui.outline(Ui.surface, Ui.line, 18, 1)); set.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(12), Ui.dp(14));
  set.addView(Ui.badge(a, "settings", 34, Ui.surface2, Ui.ink), Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 12, 0));
  LinearLayout stt = Ui.col(a); stt.addView(Ui.text(a, L.t("Chat settings"), 13.5f, Ui.ink, true)); stt.addView(Ui.text(a, L.t("Answers, voice and memory"), 11.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 2, 0, 0));
  set.addView(stt, Ui.weight(1));
  set.addView(Ui.icon(a, "right", 16, Ui.muted), Ui.lpm(Ui.dp(16), Ui.dp(16), 8, 0, 2, 0));
  Ui.tap(set, () -> { a.closeTop(); settings(a); });
  c.addView(set, Ui.lpm(-1, -2, 0, 0, 0, 14));
  c.addView(Ui.text(a, (read(a) ? L.t("Reads your entries") : L.t("Does not read your entries")) + " \u00b7 " + (write(a) ? L.t("can add, always with a confirm") : L.t("cannot change anything")), 12, Ui.muted, false), Ui.lpm(-1, -2, 2, 0, 2, 2));
  Sheets.show(a, c);
 }

 static String mode(MainActivity a) { String m = a.db.pref("chatMode", "hisab"); return m.equals("general") ? "general" : "hisab"; }
 static String pendingPhoto;

 static void open(MainActivity a) {
  pending = null; try { AiEngine.threadsPref = Integer.parseInt(a.db.pref("aiThreads", "0")); } catch (Exception ignored) { }
  if (LOG.isEmpty() && memory(a)) load(a);
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  ref[0] = a.open(() -> {
   pageOpen = true;
   android.widget.FrameLayout shell = new android.widget.FrameLayout(a);
   LinearLayout outer = Ui.col(a);
   /* The composer stays against the keyboard. The window already shrinks for the keyboard through MainActivity's
      insets, so this only covers what that path misses: if the system pans the window instead of resizing it, the
      page pads itself by exactly the missing amount, and the newest message is kept in view while it does. */
   shell.setOnApplyWindowInsetsListener((v, ins) -> {
    int ime = ins.getInsets(android.view.WindowInsets.Type.ime()).bottom;
    int missing = Math.max(0, ime - a.bottomInset - a.keyboardInset);
    if (v.getPaddingBottom() != missing) { v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), missing); scrollDown(); }
    return ins;
   });
   outer.addView(header(a, ref));
   LinearLayout top = Ui.col(a); topW = new java.lang.ref.WeakReference<>(top); top.setTag("chatTop"); top.setPadding(Ui.dp(16), 0, Ui.dp(16), 0); outer.addView(top, new LinearLayout.LayoutParams(-1, -2));
   ScrollView scroll = new ScrollView(a); scrollW = new java.lang.ref.WeakReference<>(scroll); scroll.setVerticalScrollBarEnabled(false); LinearLayout msgs = Ui.col(a); msgsW = new java.lang.ref.WeakReference<>(msgs); msgs.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(14), Ui.dp(18)); scroll.setClipToPadding(false); scroll.addView(msgs);
   /* The mic button un-clips every ancestor of the input row. The list sits in its own clipping frame so old bubbles cannot draw over the title or the input. */
   android.widget.FrameLayout frame = new android.widget.FrameLayout(a); frame.setClipChildren(true); frame.setClipToPadding(true);
   frame.addView(scroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
   /* The keyboard opening shrinks this list without changing its scroll position, which would leave the newest answer
      below the fold. When the height changes, keep the newest answer in view. */
   scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
    boolean atBottom = y + scroll.getHeight() >= contentHeight(scroll) - Ui.dp(24);
    if (atBottom || y < Ui.dp(8)) autoHide(a, true);
    else if (y > oy + Ui.dp(6)) autoHide(a, false);
   });
   scroll.addOnLayoutChangeListener((v, l, t, r, bo, ol, ot, orr, ob) -> {
    int was = (ob - ot), now = (bo - t);
    if (now == was) return;
    boolean atBottom = scroll.getScrollY() + was >= contentHeight(scroll) - Ui.dp(24);
    if (atBottom || now < was) scrollDown();
   });
   outer.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));
   shell.addView(outer, new android.widget.FrameLayout.LayoutParams(-1, -1));
   /* The composer is pinned to the bottom edge of the page instead of being stacked under everything above it, so a
      set-up strip that grows, or a page the keyboard shrinks, can never move it off the keyboard. */
   View foot = footer(a); footerW = new java.lang.ref.WeakReference<>(foot);
   shell.addView(foot, new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
   /* The list ends where the composer starts, so the newest answer can always scroll clear of it. */
   foot.addOnLayoutChangeListener((v, l2, t2, r2, b2, ol, ot, orr, ob) -> {
    int fh = b2 - t2;
    if (!(frame.getLayoutParams() instanceof LinearLayout.LayoutParams)) return;
    LinearLayout.LayoutParams flp = (LinearLayout.LayoutParams) frame.getLayoutParams();
    if (flp.bottomMargin != fh) { flp.bottomMargin = fh; frame.setLayoutParams(flp); }
   });
   refresh(a); return shell;
  }, false);
 }

 /** The first choice in the chat: money and entries, or general conversation. Nothing runs before it is picked. */
 static View modeRow(MainActivity a) {
  LinearLayout box = Ui.col(a); box.setTag("chatMode");
  LinearLayout seg = Ui.row(a);
  String cur = mode(a);
  String[][] opts = {{"hisab", "My money"}, {"general", "General chat"}};
  for (String[] o : opts) {
   boolean on = o[0].equals(cur);
   LinearLayout cell = Ui.col(a); cell.setGravity(Gravity.CENTER_HORIZONTAL);
   TextView t = Ui.text(a, o[1], 14, on ? Ui.ink : Ui.muted, true);
   t.setGravity(Gravity.CENTER); t.setPadding(0, Ui.dp(11), 0, Ui.dp(8));
   t.setContentDescription(L.t(o[1]));
   Ui.tap(t, () -> { if (AiEngine.running) return; a.db.setPref("chatMode", o[0]); refresh(a); });
   cell.addView(t, Ui.lp(-1, -2));
   View bar = new View(a); bar.setBackground(Ui.solid(2, on ? Ui.accent : 0));
   cell.addView(bar, Ui.lpm(on ? Ui.dp(36) : 1, Ui.dp(3), 0, 0, 0, 0));
   seg.addView(cell, Ui.weight(1));
  }
  box.addView(seg);
  box.addView(Ui.divider(a), Ui.lpm(-1, Math.max(1, Ui.dp(0.6f)), 0, 0, 0, 0));
  return box;
 }

 /** Reads the text off a photo he attached, so a text-only model can still work with it. */
 /** The attach badge: a photo, or a file. Both end up as text the model can read. */
 static void attach(MainActivity a) {
  java.util.List<String> labels = new java.util.ArrayList<>(); labels.add(L.t("Photo")); labels.add(L.t("File"));
  java.util.List<String> icons = new java.util.ArrayList<>(); icons.add("camera"); icons.add("notebook");
  Sheets.pick(a, L.t("Read something"), labels, icons, -1, i -> { if (i == 0) pickPhoto(a); else pickFile(a); });
 }

 static void pickPhoto(MainActivity a) {
  Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
  a.request(pick, d -> { if (d == null || d.getData() == null) return; readPhoto(a, d.getData()); }, null, "chat-photo");
 }

 static void pickFile(MainActivity a) {
  Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)
   .putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf", "text/*"});
  a.request(pick, d -> { if (d == null || d.getData() == null) return; readFile(a, d.getData()); });
 }

 /** A picked file: a PDF is rendered and read page by page, an image goes to the photo reader, anything else is taken as text. */
 static void readFile(MainActivity a, android.net.Uri u) {
  a.toast(L.t("Reading the file..."), null);
  new Thread(() -> {
   try {
    String type = a.getContentResolver().getType(u);
    String name = OcrImport.displayName(a, u);
    String text;
    if (OcrImport.looksLikePdf(type, name)) {
     StringBuilder b = new StringBuilder();
     OcrImport.readPdf(a, u, (els, w) -> { for (OcrParse.El e : els) b.append(e.text).append('\n'); });
     text = b.toString().trim();
    } else if (type != null && type.startsWith("image/")) {
     a.runOnUiThread(() -> readPhoto(a, u)); return;
    } else {
     byte[] bytes = Backup.read(a.getContentResolver().openInputStream(u));
     text = bytes == null ? "" : new String(bytes, "UTF-8").trim();
     if (text.length() > 6000) text = text.substring(0, 6000);
    }
    final String out = text;
    a.runOnUiThread(() -> {
     if (out.isEmpty()) { a.toast(L.t("No text found in that file."), null); return; }
     pendingPhoto = out; a.toast(L.t("File text added. Type your question, or just send."), null); refresh(a);
    });
   } catch (Throwable e) {
    a.runOnUiThread(() -> {
     if (OcrImport.modelBusy(e)) { OcrSettings.ensure(a, () -> readFile(a, u)); return; }
     a.toast(String.valueOf(e.getMessage()), null);
    });
   }
  }, "hisab-file").start();
 }

 static void readPhoto(MainActivity a, android.net.Uri u) {
  a.toast(L.t("Reading the photo..."), null);
  new Thread(() -> {
   try {
    android.graphics.Bitmap bmp = OcrImport.decode(a, u);
    if (bmp == null) throw new java.io.IOException("That photo could not be opened.");
    java.util.List<OcrParse.El> els = OcrImport.ocr(a, bmp);
    StringBuilder t = new StringBuilder(); for (OcrParse.El e : els) t.append(e.text).append('\n');
    final String text = t.toString().trim();
    a.runOnUiThread(() -> {
     if (text.isEmpty()) { a.toast(L.t("No text found in that photo."), null); return; }
     pendingPhoto = text; a.toast(L.t("Photo text added. Type your question, or just send."), null); refresh(a);
    });
   } catch (Throwable e) {
    a.runOnUiThread(() -> {
     if (e instanceof LocalOcr.Missing) { OcrSettings.ensure(a, () -> readPhoto(a, u)); }
     else a.toast(String.valueOf(e.getMessage()), null);
    });
   }
  }, "hisab-photo").start();
 }

 static View footer(MainActivity a) {
  LinearLayout f = Ui.col(a); f.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(14), Ui.dp(16));
  /* With no engine or no model, entries and Hisab's own answers still work; only free-form questions need the model. The composer says so instead of letting a question die. */
  boolean ready = ModelChat.ready(a);
  EditText in = Sheets.field(a, "Ask Hisab...", draft, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  in.setTag("chatInput"); in.setMaxLines(4);
  MicButton mic = new MicButton(a);
  android.widget.FrameLayout send = Ui.badge(a, "right", 42, ready ? Ui.accent : Ui.surface2, ready ? Ui.onAccent : Ui.muted);
  send.setContentDescription(L.t(ready ? "Send" : "Send, needs a model")); send.setTag("chatSend");
  Runnable go = () -> {
   String s = in.getText().toString().trim(); if (s.isEmpty() || AiEngine.running) return;
   draft = s;
   /* The field is cleared only once the app has taken the message, so a question that needs a model keeps its words. */
   if (submit(a, s)) { in.setText(L.t("")); draft = ""; }
  };
  Ui.tap(send, go);
  VoicePill vp = new VoicePill(a);
  Ui.tap(mic, () -> { mic.setListening(true); Voice.tap(a, v -> { in.setText(v); in.setSelection(v.length()); go.run(); }, on -> a.runOnUiThread(() -> { mic.setListening(on); if (on) { in.setVisibility(View.GONE); send.setVisibility(View.GONE); vp.start(); } else { vp.stop(); in.setVisibility(View.VISIBLE); send.setVisibility(View.VISIBLE); } })); });
  in.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
  in.setOnEditorActionListener((v, id, ev) -> { go.run(); return true; });
  LinearLayout row = Ui.row(a); row.setGravity(Gravity.CENTER_VERTICAL);
  row.setBackground(Ui.outline(Ui.surface, Ui.line, 26, 1)); row.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6)); row.setTag("composer");
  android.widget.FrameLayout clip = Ui.badge(a, "camera", 34, Ui.surface2, Ui.ink); clip.setContentDescription(L.t("Attach a photo")); clip.setTag("chatAttach");
  Ui.tap(clip, () -> attach(a));
  row.addView(clip, Ui.lpm(Ui.dp(34), Ui.dp(34), 2, 0, 6, 0));
  row.addView(in, new LinearLayout.LayoutParams(0, -2, 1)); row.addView(vp, new LinearLayout.LayoutParams(0, Ui.dp(46), 1));
  row.addView(mic, Ui.lpm(Ui.dp(42), Ui.dp(42), 4, 0, 0, 0)); row.addView(send, Ui.lpm(Ui.dp(40), Ui.dp(40), 6, 0, 2, 0));
  /* Empty box: the mic. Once there is something to send: the arrow, and the mic steps aside. */
  Runnable swap = () -> {
   boolean has = in.getText().toString().trim().length() > 0;
   send.setVisibility(has ? View.VISIBLE : View.GONE);
   mic.setVisibility(has ? View.GONE : View.VISIBLE);
  };
  in.addTextChangedListener(new android.text.TextWatcher() {
   public void beforeTextChanged(CharSequence s2, int a2, int b2, int c2) {}
   public void onTextChanged(CharSequence s2, int a2, int b2, int c2) { swap.run(); }
   public void afterTextChanged(android.text.Editable s2) {}
  });
  swap.run();
  if (pendingPhoto != null) f.addView(Ui.text(a, L.t("Ready: its text goes with your next message."), 11.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 0, 0, 6));
  f.addView(row);
  /* One quiet line under the capsule: the model, and the promise that the answers stay here. */
  LinearLayout cap = Ui.row(a); cap.setGravity(Gravity.CENTER_VERTICAL); cap.setPadding(Ui.dp(6), Ui.dp(8), Ui.dp(6), 0);
  View cdot = new View(a); GradientDrawable cdg = new GradientDrawable(); cdg.setShape(GradientDrawable.OVAL); cdg.setColor(Ui.accent); cdot.setBackground(cdg);
  cap.addView(cdot, Ui.lpm(Ui.dp(6), Ui.dp(6), 0, 0, 6, 0));
  String capText = L.t("Tiny, on this phone") + " \u00b7 " + L.t("nothing leaves the phone");
  if (mode(a).equals("hisab")) capText += " \u00b7 " + (read(a) ? L.t("reads your entries") : L.t("reads nothing")) + ", " + (write(a) ? L.t("can add with a confirm") : L.t("cannot change anything"));
  cap.addView(Ui.text(a, capText, 10.5f, Ui.muted, false));
  f.addView(cap);
  return f;
 }

 /** Redraws the set-up area and the messages; the input bar stays untouched so typing is not lost. */
 static void refresh(MainActivity a) {
  LinearLayout top = top(), msgs = msgs();
  if (top == null || msgs == null || top.getParent() == null) return;
  top.removeAllViews(); msgs.removeAllViews();
  top.addView(modeRow(a), Ui.lpm(-1, -2, 0, 2, 0, 2));
  boolean empty = LOG.isEmpty() && !AiEngine.running;
  /* The data-permission line is said once, in a pill he can dismiss, and never as a paragraph in the feed. */
  if (LOG.isEmpty() && !AiEngine.running) {
   LinearLayout intro = Ui.col(a); intro.setTag("chatIntro"); intro.setPadding(Ui.dp(2), Ui.dp(18), Ui.dp(2), Ui.dp(4));
   intro.addView(Ui.big(a, L.t("Ask anything about your money"), 24, Ui.ink));
   intro.addView(Ui.text(a, L.t("Answered from your own ledger, on this phone."), 13, Ui.muted, false), Ui.lpm(-1, -2, 0, 8, 0, 18));
   String[] chips = read(a) ? new String[]{"How much did I spend this month?", "Who owes me?", "Top categories"} : new String[]{"Explain a budget in simple words", "Ideas to save money"};
   for (String ch : chips) {
    LinearLayout sr = Ui.row(a); sr.setBackground(Ui.outline(Ui.surface, Ui.line, 18, 1)); sr.setPadding(Ui.dp(14), Ui.dp(13), Ui.dp(12), Ui.dp(13));
    sr.addView(Ui.icon(a, "spark", 16, Ui.ink), Ui.lpm(Ui.dp(16), Ui.dp(16), 0, 0, 12, 0));
    sr.addView(Ui.text(a, ch, 13.5f, Ui.ink, false), Ui.weight(1));
    sr.addView(Ui.icon(a, "right", 15, Ui.muted), Ui.lpm(Ui.dp(15), Ui.dp(15), 8, 0, 2, 0));
    Ui.tap(sr, () -> submit(a, ch));
    intro.addView(sr, Ui.lpm(-1, -2, 0, 0, 0, 9));
   }
   /* Nothing is "step 1" when nothing is required: one quiet row, below the questions, that opens the full card. */
   LinearLayout holder = Ui.col(a); holder.setVisibility(View.GONE);
   ModelChat.setup(a, holder, () -> refresh(a));
   if (holder.getChildCount() > 0) {
    final boolean[] open = {false};
    LinearLayout er = Ui.row(a); er.setBackground(Ui.outline(Ui.surface, Ui.line, 16, 1)); er.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(12), Ui.dp(12)); er.setTag("engineRow");
    er.addView(Ui.icon(a, "download", 16, Ui.muted), Ui.lpm(Ui.dp(16), Ui.dp(16), 0, 0, 12, 0));
    er.addView(Ui.text(a, L.t("Answer beyond your ledger"), 13, Ui.ink, false), Ui.weight(1));
    TextView tag = Ui.text(a, L.t("7 MB engine"), 11, Ui.muted, true); er.addView(tag, Ui.lpm(-2, -2, 8, 0, 8, 0));
    er.addView(Ui.icon(a, "down", 14, Ui.muted), Ui.lpm(Ui.dp(14), Ui.dp(14), 0, 0, 2, 0));
    Ui.tap(er, () -> { open[0] = !open[0]; holder.setVisibility(open[0] ? View.VISIBLE : View.GONE); });
    intro.addView(er, Ui.lpm(-1, -2, 0, Ui.dp(6), 0, 8));
    intro.addView(holder, Ui.lpm(-1, -2, 0, 0, 0, 0));
   }
   msgs.addView(intro, Ui.lpm(-1, -2, 0, 0, 0, 0));
  }
  for (String[] m : LOG) bubble(a, m);
  if (!AiEngine.running && pending == null && choices != null && !choices.isEmpty()) {
   LinearLayout card = Ui.card(a); card.setTag("pickCard");
   card.addView(Ui.text(a, L.t("Which entry?"), 15, Ui.ink, true));
   for (final Store.Tx t : choices) {
    LinearLayout row = Ui.row(a); row.setPadding(0, Ui.dp(10), 0, Ui.dp(10)); row.setTag("pickRow");
    LinearLayout col = Ui.col(a);
    TextView n = Ui.text(a, t.note == null || t.note.isEmpty() ? Fmt.money(t.amount) : t.note, 14.5f, Ui.ink, true); col.addView(n);
    col.addView(Ui.text(a, Fmt.money(t.amount) + " \u00b7 " + Fmt.dayLabel(t.day), 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 2, 0, 0));
    row.addView(col, Ui.weight(1));
    row.addView(Ui.icon(a, "right", 16, Ui.muted), Ui.lpm(Ui.dp(16), Ui.dp(16), 8, 0, 0, 0));
    Ui.tap(row, () -> askAbout(a, t, "edit".equals(choiceAct), ""));
    card.addView(row);
   }
   TextView no = Ui.button(a, L.t("Cancel"), false);
   Ui.tap(no, () -> { choices = null; choiceAct = ""; refresh(a); });
   card.addView(no, Ui.lpm(-1, -2, 0, 8, 0, 0));
   msgs.addView(card, Ui.lpm(-1, -2, 0, 4, 0, 8));
  }
  if (!AiEngine.running && pending != null && !pending.act.isEmpty()) {
   LinearLayout card = Ui.card(a);
   card.addView(Ui.text(a, pending.text, 15, Ui.ink, true));
   card.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE); card.setContentDescription(L.t("Confirm needed. ") + L.t(pending.text));
   SlideConfirm yes = new SlideConfirm(a, "Slide to confirm", () -> confirm(a));
   TextView no = Ui.button(a, "Cancel", false);
   Ui.tap(no, () -> { LOG.add(new String[]{"hisab", "Cancelled. Nothing was changed.", ""}); pending = null; save(a); refresh(a); });
   card.addView(yes, Ui.lpm(-1, Ui.dp(56), 0, 10, 0, 0)); card.addView(no, Ui.lpm(-1, -2, 0, 8, 0, 0));
   msgs.addView(card, Ui.lpm(-1, -2, 0, 4, 0, 8));
  }
  applyStrip(top);
  if (AiEngine.running) live(a);
  scrollDown();
 }

 static void bubble(MainActivity a, String[] m) {
  if ("me".equals(m[0])) {
   LinearLayout b = Ui.col(a); b.setPadding(Ui.dp(15), Ui.dp(11), Ui.dp(15), Ui.dp(11));
   GradientDrawable g = new GradientDrawable(); g.setColor(Ui.accent);
   g.setCornerRadii(new float[]{Ui.dp(20), Ui.dp(20), Ui.dp(20), Ui.dp(20), Ui.dp(6), Ui.dp(6), Ui.dp(20), Ui.dp(20)});
   b.setBackground(g);
   b.addView(Links.attach(Ui.styled(a, Links.tappable(m[1], Ui.onAccent), 14.5f, Ui.onAccent, false)), new LinearLayout.LayoutParams(-2, -2));
   LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.gravity = Gravity.END; lp.bottomMargin = Ui.dp(16); lp.leftMargin = Ui.dp(56);
   msgs().addView(b, lp); return;
  }
  String[] parts = ChatText.split(m[1]);
  LinearLayout b = Ui.col(a);
  LinearLayout who = Ui.row(a); who.setTag("cardWho");
  who.addView(Ui.badge(a, "spark", 22, Ui.accent, Ui.onAccent), Ui.lpm(Ui.dp(22), Ui.dp(22), 0, 0, 8, 0));
  who.addView(Ui.text(a, "Hisab", 11.5f, Ui.muted, true));
  b.addView(who, Ui.lpm(-1, -2, 0, 0, 0, 8));
  b.addView(Links.attach(Ui.styled(a, Links.tappable(ChatText.md(ChatText.rupees(parts[0]), Ui.surface2)), 14.5f, Ui.ink, false)), new LinearLayout.LayoutParams(-2, -2));
  String note = m.length > 2 ? m[2] : "";
  if (note.contains(ModelChat.UNCHECKED)) {
   LinearLayout warn = Ui.row(a);
   View dot = new View(a); GradientDrawable wd = new GradientDrawable(); wd.setShape(GradientDrawable.OVAL); wd.setColor(Ui.neg);
   dot.setBackground(wd); warn.addView(dot, Ui.lpm(Ui.dp(7), Ui.dp(7), 0, 0, 6, 0));
   warn.addView(Ui.text(a, L.t("numbers not checked"), 11, Ui.neg, true));
   b.addView(warn, Ui.lpm(-2, -2, 0, 6, 0, 0));
  }
  String extra = (parts[1].isEmpty() ? "" : L.t("Reasoning") + "\n" + parts[1]) + (note.isEmpty() ? "" : (parts[1].isEmpty() ? "" : "\n\n") + note);
  /* Quiet text actions under the answer: a follow-up when there is one, then details and copy. Nothing full width. */
  LinearLayout foot = Ui.row(a); foot.setGravity(Gravity.CENTER_VERTICAL); foot.setTag("cardFoot");
  String follow = m.length > 3 ? m[3] : "";
  if (!follow.isEmpty()) {
   TextView chip = Ui.text(a, follow, 12, Ui.ink, true);
   chip.setPadding(Ui.dp(13), Ui.dp(7), Ui.dp(13), Ui.dp(7)); chip.setBackground(Ui.solid(16, Ui.accent)); chip.setTag("cardFollow");
   Ui.tap(chip, () -> submit(a, follow));
   foot.addView(chip, Ui.lpm(-2, -2, 0, 0, 10, 0));
  }
  final TextView[] detailRef = new TextView[1];
  if (!extra.isEmpty()) {
   TextView why = Ui.text(a, L.t("Show details"), 11.5f, Ui.muted, true); why.setPadding(Ui.dp(2), Ui.dp(8), Ui.dp(12), Ui.dp(8)); why.setTag("cardInfo");
   TextView detail = Links.attach(Ui.styled(a, Links.tappable(ChatText.md(extra, 0)), 11.5f, Ui.muted, false)); detail.setVisibility(View.GONE);
   detail.setPadding(0, Ui.dp(4), 0, 0); detailRef[0] = detail;
   Ui.tap(why, () -> detail.setVisibility(detail.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
   foot.addView(why);
  }
  TextView cp = Ui.text(a, L.t("Copy"), 11.5f, Ui.muted, true); cp.setPadding(Ui.dp(2), Ui.dp(8), Ui.dp(2), Ui.dp(8)); cp.setTag("cardCopy");
  Ui.tap(cp, () -> { android.content.ClipboardManager cm = (android.content.ClipboardManager) a.getSystemService(android.content.Context.CLIPBOARD_SERVICE); if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("Hisab", m[1])); a.toast("Copied", null); });
  foot.addView(cp);
  b.addView(foot, Ui.lpm(-1, -2, 0, 4, 0, 0));
  if (detailRef[0] != null) b.addView(detailRef[0], Ui.lpm(-1, -2, 0, 0, 0, 0));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.gravity = Gravity.START; lp.bottomMargin = Ui.dp(20); lp.rightMargin = Ui.dp(24);
  msgs().addView(b, lp);
 }

 static void live(MainActivity a) {
  LinearLayout b = Ui.col(a); b.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
  GradientDrawable g = new GradientDrawable(); g.setColor(Ui.surface); g.setCornerRadius(Ui.dp(18)); b.setBackground(g);
  TextView lv = Ui.text(a, "...", 14.5f, Ui.ink, false); b.addView(lv);
  TextView ls = Ui.text(a, "", 11.5f, Ui.muted, false); b.addView(ls, Ui.lpm(-1, -2, 0, 6, 0, 0)); ModelChat.live(lv, ls);
  TextView stop = Ui.text(a, "Stop", 12, Ui.ink, true); stop.setPadding(0, Ui.dp(8), Ui.dp(12), 0); Ui.tap(stop, AiEngine::stop); b.addView(stop);
  ModelChat.paint();
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = Ui.dp(32); lp.bottomMargin = Ui.dp(8); msgs().addView(b, lp);
  scrollDown();
 }

 /** Entry point for typed or spoken text. History is kept by default, so there is no first-run question. True when the message was taken. */
 static boolean submit(MainActivity a, String s) { return run(a, s); }


 static void settings(MainActivity a) {
  LinearLayout c = Sheets.sheetBody(a, "Chat settings");
  Privacy.toggle(a, c, "Read my Hisab data", "chatRead", true, () -> refresh(a));
  c.addView(Ui.text(a, "The model sees your numbers. Hisab code works them out exactly and gives them to the model, which only words the answer. Off: the model never sees your data.", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 0, 0, 12));
  Privacy.toggle(a, c, "Write to my Hisab data", "chatWrite", true, () -> refresh(a));
  c.addView(Ui.text(a, "Typing an entry like \"tea 20\" in the chat can add, edit or delete. Every change shows a Confirm card first. Nothing changes without Confirm.", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 0, 0, 12));
  Privacy.toggle(a, c, "Keep chat memory on this phone", "chatSave", true, () -> { if (!memory(a)) a.db.setPref("chatLog", ""); else save(a); refresh(a); });
  TextView clr = Ui.button(a, "Clear saved history", false); Ui.tap(clr, () -> { LOG.clear(); a.db.setPref("chatLog", ""); a.toast("History cleared", null); refresh(a); });
  c.addView(clr, Ui.lpm(-1, -2, 0, 8, 0, 0));
  c.addView(Ui.text(a, "Speed", 14, Ui.ink, true), Ui.lpm(-1, -2, 0, 18, 0, 4));
  c.addView(Ui.text(a, AiEngine.diag() + (AiEngine.loadMs > 0 ? " Model load " + String.format(java.util.Locale.US, "%.1f", AiEngine.loadMs / 1000.0) + " s." : "") + (AiEngine.lastNote.isEmpty() ? "" : " Last answer: " + AiEngine.lastNote), 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 0, 0, 8));
  c.addView(Ui.text(a, "Threads (changes reload the model)", 12, Ui.muted, true), Ui.lpm(-1, -2, 0, 0, 0, 4));
  LinearLayout tr = Ui.row(a); int cur = a.db.pref("aiThreads", "0").equals("0") ? 0 : Integer.parseInt(a.db.pref("aiThreads", "0"));
  for (int t : new int[]{0, 2, 3, 4, 6}) { TextView p = Ui.pill(a, t == 0 ? "Auto" : "" + t, t == cur); Ui.tap(p, () -> { a.db.setPref("aiThreads", "" + t); AiEngine.threadsPref = t; refresh(a); }); tr.addView(p, Ui.lpm(-2, -2, 0, 0, 8, 0)); }
  c.addView(tr, Ui.lpm(-1, -2, 0, 0, 0, 8));
  TextView sp = Ui.button(a, "Speed test (one short answer)", false); Ui.tap(sp, () -> { if (!AiEngine.running) submit(a, "Say hello in one short sentence."); });
  c.addView(sp, Ui.lpm(-1, -2, 0, 4, 0, 0));
  Sheets.show(a, c);
 }

 /** Said once beside the model chip when an experimental model is chosen. Never added to the transcript. */
 static String toyNote = "";

 static boolean run(MainActivity a, String s) {
  String photo = pendingPhoto; pendingPhoto = null;
  if (photo != null && !photo.trim().isEmpty()) s = s + "\n\nText read from the photo I attached:\n" + photo.trim();
  LOG.add(new String[]{"me", s, ""}); while (LOG.size() > 60) LOG.remove(0);
  choices = null; choiceAct = "";
  /* A tiny model is allowed, but what it cannot do is said once, next to the model chip, and never as a chat reply:
     a notice about the model is not an answer, and dressing it as one buries the real answer underneath it. */
  AiModels.M chosen = ModelChat.current(a);
  if (chosen != null && AiModels.toy(chosen) && !toyWarned) { toyWarned = true; ChatPage.toyNote = "This model cannot reliably answer money questions. Hisab's own answers still work without it."; }
  /* General mode is picked before anything else, so no entry, bill or setting action can run in it. */
  if (mode(a).equals("general")) return answer(a, s, null, null);
  String fixed = FixedFacts.answer(a, s);
  if (fixed != null) { LOG.add(new String[]{"hisab", fixed, FixedFacts.NOTE}); save(a); refresh(a); return true; }
  ChatBrain.Reply r = Brain.rescue(a, ChatBrain.ask(a.db, s, LocalDate.now()), s, LocalDate.now());
  if (r.direct) { LOG.add(new String[]{"hisab", r.text, ""}); save(a); refresh(a); return true; }
  /* The classifier knows a delete or a change was asked for even when the rules do not. The entry it lands on is
     found in the ledger, never taken from the model: one entry is asked about, several are offered, none is a
     question back. The confirm card is the same one every other change goes through. */
  if (r.act.isEmpty()) {
   String label = IntentLabel.ready(a) && write(a) ? IntentLabel.label(a, s) : "";
   if ("delete_entry".equals(label) || "update_entry".equals(label)) return resolveCommand(a, s, "update_entry".equals(label));
  }
  if (!r.act.isEmpty()) {
   if (write(a) && (r.tx != null || r.txs != null || r.set != null)) { pending = r; save(a); refresh(a); return true; }
   LOG.add(new String[]{"hisab", "To add, change or delete entries from chat, turn on Write in Chat settings. Nothing was changed.", ""}); save(a); refresh(a); return true;
  }
  /* Routing before data: a greeting, a capability question or anything else with no money intent never sees the ledger,
     so the same spending block cannot come back for every question. */
  boolean money = read(a) && !r.intent.isEmpty();
  String facts = money ? ModelChat.facts(a, s, r) : null;
  String ground = money ? r.text : null;
  return answer(a, s, facts, ground, money ? r : null);
 }

 /** Hands the message to the model, or says in the transcript that a model is needed and offers the download, keeping the typed words. */
 private static boolean answer(MainActivity a, String s, String facts, String ground) { return answer(a, s, facts, ground, null); }

 private static boolean answer(MainActivity a, String s, String facts, String ground, ChatBrain.Reply r) {
  if (ModelChat.ready(a)) { ModelChat.send(a, s, facts, ground, r, LOG, () -> { save(a); refresh(a); }); return true; }
  needsModel(a, s); return false;
 }

 /** No engine or no model yet: say so where the answer would have been, open the model sheet, and leave the question in the box. */
 static void needsModel(MainActivity a, String s) {
  /* The question was added to the transcript on the way in; take it back out, so it is not shown twice when it is sent again. */
  if (!LOG.isEmpty()) { String[] last = LOG.get(LOG.size() - 1); if ("me".equals(last[0]) && s.equals(last[1])) LOG.remove(LOG.size() - 1); }
  LOG.add(new String[]{"hisab", "This one needs a model on the phone. Choose and download a model, then send it again. Your words are kept in the box.", ""});
  draft = s; save(a); refresh(a);
  ModelsPage.open(a);
 }

 /** Finds the entry a spoken delete or change means, and asks about it. Nothing is written until the confirm card
  *  is slid, and nothing is ever aimed at the last entry unless he said so. */
 static boolean resolveCommand(MainActivity a, String s, boolean update) {
  java.util.List<Store.Tx> recent = a.db.recent(60);
  java.util.List<Store.Tx> hits = EntryFinder.find(recent, s, LocalDate.now());
  if (hits.size() == 1) return askAbout(a, hits.get(0), update, s);
  if (recent.isEmpty()) { say(a, L.t("There is nothing to change yet.")); return true; }
  /* One entry is a question, several are a choice, and nothing found is the newest few to pick from. */
  choices = new java.util.ArrayList<>(hits.isEmpty() ? recent.subList(0, Math.min(4, recent.size())) : hits);
  choiceAct = update ? "edit" : "delete";
  refresh(a);
  return true;
 }

 /** The confirm card for one entry. A change needs the new amount, and asks for it rather than assuming one. */
 static boolean askAbout(MainActivity a, Store.Tx t, boolean update, String s) {
  ChatBrain.Reply r = new ChatBrain.Reply();
  String what = (t.note == null || t.note.isEmpty() ? Fmt.money(t.amount) : t.note + " " + Fmt.money(t.amount)) + " \u00b7 " + Fmt.dayLabel(t.day);
  if (!update) {
   r.act = "delete"; r.tx = t; r.text = L.t("Delete this entry?") + " " + what;
  } else {
   long nu = EntryFinder.newAmount(s, t);
   if (nu <= 0) { say(a, L.t("Change it to what amount?")); return true; }
   Store.Tx copy = copyOf(t); copy.amount = nu;
   r.act = "edit"; r.tx = copy; r.text = L.t("Change this entry?") + " " + what + " \u2192 " + Fmt.money(nu);
  }
  pending = r; choices = null; choiceAct = ""; save(a); refresh(a);
  return true;
 }

 /** A copy of an entry with the same id, so a change saves over the row instead of adding one. */
 static Store.Tx copyOf(Store.Tx t) {
  Store.Tx c = new Store.Tx();
  c.id = t.id; c.kind = t.kind; c.day = t.day; c.note = t.note; c.amount = t.amount; c.account = t.account;
  c.dest = t.dest; c.cat = t.cat; c.person = t.person; c.tags = t.tags; c.grp = t.grp;
  c.fxCode = t.fxCode; c.fxRate = t.fxRate; c.fxDay = t.fxDay; c.fxSrc = t.fxSrc;
  return c;
 }

 /** One line back to him, with no model involved. */
 static void say(MainActivity a, String text) {
  LOG.add(new String[]{"hisab", text, ""}); save(a); refresh(a);
 }

 /** The one sentence the classifier is allowed to add: what a delete or a change can reach from here. Null when
  *  it has nothing to say, which is every other label. */
 static String guide(MainActivity a, String message, boolean nothingHappenedYet) {
  if (!nothingHappenedYet || !IntentLabel.ready(a) || !write(a)) return null;
  return guideFor(IntentLabel.label(a, message), nothingHappenedYet, write(a));
 }

 /** The rule itself, without the model: only a delete or a change gets a sentence, and only when the rules have
  *  not already handled it and writing is on. */
 static String guideFor(String label, boolean nothingHappenedYet, boolean writeOn) {
  if (!nothingHappenedYet || !writeOn) return null;
  if (!"delete_entry".equals(label) && !"update_entry".equals(label)) return null;
  return L.t("I can remove or change the last entry from the chat. Say \"delete the last entry\", or open Entries and tap the one you mean.");
 }

 static void save(MainActivity a) {
  if (!memory(a)) return;
  try {
   org.json.JSONArray arr = new org.json.JSONArray();
   for (String[] m : LOG) { org.json.JSONArray e = new org.json.JSONArray(); e.put(m[0]); e.put(m[1]); e.put(m.length > 2 ? m[2] : ""); arr.put(e); }
   a.db.setPref("chatLog", arr.toString());
  } catch (Exception ignored) { }
 }

 static void load(MainActivity a) {
  try {
   org.json.JSONArray arr = new org.json.JSONArray(a.db.pref("chatLog", "[]"));
   for (int i = 0; i < arr.length(); i++) { org.json.JSONArray e = arr.getJSONArray(i); LOG.add(new String[]{e.getString(0), e.getString(1), e.getString(2)}); }
  } catch (Exception ignored) { }
 }

 static String sources(MainActivity a, ChatBrain.Reply r) {
  if (r.sources.isEmpty()) return "";
  Map<Long, Store.Cat> cm = a.db.categoryMap(); StringBuilder b = new StringBuilder(); int n = 0;
  for (Store.Tx x : r.sources) { if (n++ >= 8) break; b.append(ChatBrain.line(a.db, x, cm)).append("\n"); }
  if (r.sources.size() > 8) b.append("+ ").append(r.sources.size() - 8).append(" more");
  return b.toString().trim();
 }


 static void confirm(MainActivity a) {
  ChatBrain.Reply r = pending; pending = null; if (r == null || (r.tx == null && r.txs == null && r.set == null)) { refresh(a); return; }
  if (r.act.equals("setting")) { applySetting(a, r.set); return; }
  if (r.act.equals("deleteMany")) { deleteMany(a, r.txs); return; }
  String done;
  switch (r.act) {
   case "add": a.db.save(r.tx); done = "Added: " + Fmt.money(r.tx.amount) + "  " + r.tx.note; break;
   case "delete": a.db.trashTx(r.tx.id); done = "Deleted. You can bring it back from the Trash."; break;
   case "edit": a.db.save(r.tx); done = "Changed to " + Fmt.money(r.tx.amount) + "."; break;
   default: done = "";
  }
  LOG.add(new String[]{"hisab", L.isMl() ? "ശരി, ചെയ്തു. " + done : done, ""});
  try { a.refresh(); } catch (Exception ignored) { }
  save(a); refresh(a);
 }

 /** Moves every listed entry to the Trash in one transaction, off the main thread, with the 24 hour safety copy first. */
 private static void deleteMany(MainActivity a, java.util.List<Store.Tx> list) {
  final java.util.List<Store.Tx> ids = new java.util.ArrayList<>(list);
  Undo.runOff(a, "chat delete", "Deleting " + ids.size() + " entries", h -> {
   java.util.List<Long> keys = new java.util.ArrayList<>(); for (Store.Tx x : ids) keys.add(x.id); a.db.trashMany(keys, n -> { if (n % 2000 == 0) h.set(n + " of " + ids.size() + " rows"); });
   final String msg = "Deleted " + ids.size() + ". Undo here, or restore from the Trash.";
   a.runOnUiThread(() -> { LOG.add(new String[]{"hisab", L.isMl() ? "ശരി, ചെയ്തു. " + ids.size() + " എൻട്രികൾ ഇല്ലാതാക്കി." : "Deleted " + ids.size() + " entries. They are in the Trash for 30 days, and you can Undo for 24 hours.", ""}); save(a); refresh(a); });
   return msg;
  });
 }

 /** Writes one setting, then rebuilds the screens when it changes the look. */
 private static void applySetting(MainActivity a, ChatSettings.Change c) {
  a.db.setPref(c.key, c.value);
  if (c.key.equals("secureScreen") || c.key.equals("shots")) Privacy.apply(a);
  if (c.theme) a.restyle(); else a.refresh();
  LOG.add(new String[]{"hisab", L.isMl() ? "ശരി, ചെയ്തു. " + c.ml : "Done. " + c.en, ""});
  save(a); refresh(a);
 }
}
