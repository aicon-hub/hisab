/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Shared screen pieces. */
final class Kit {
 private Kit() {}
 static final int[] TONES = {0xFFA9B4FF, 0xFFFFA99B, 0xFF7FE6C3, 0xFFF3D98B, 0xFFC9B8FF, 0xFF9AD3FF, 0xFFFF9DBB, 0xFFD2F26B};
 static int tone(long id) { return TONES[(int) (Math.abs(id) % TONES.length)]; }

 /** Scrolling column with page padding. Bottom space clears the dock. */
 static LinearLayout column(MainActivity a, ScrollView[] out, boolean dockSpace) {
  ScrollView s = new SwipeScroll(a); s.setVerticalScrollBarEnabled(false); s.setOverScrollMode(View.OVER_SCROLL_NEVER); s.setFillViewport(false);
  LinearLayout c = Ui.col(a); c.setPadding(Ui.dp(20), a.topInset + Ui.dp(12), Ui.dp(20), a.bottomInset + (dockSpace ? a.dockClearance() : Ui.dp(32))); s.addView(c, new FrameLayout.LayoutParams(-1, -2)); out[0] = s; return c;
 }

 static View title(MainActivity a, String sub, String title, boolean avatar) {
  LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(6), 0, Ui.dp(18));
  LinearLayout t = Ui.col(a); t.addView(Ui.text(a, sub, 13, Ui.muted, true)); TextView h = Ui.big(a, title, 32, Ui.ink); h.setPadding(0, Ui.dp(5), 0, 0); t.addView(h); r.addView(t, Ui.weight(1));
  if (avatar) {
   View av = Profile.avatar(a,44);
   r.addView(av, Ui.lp(Ui.dp(44), Ui.dp(44))); av.setContentDescription(L.t("Settings")); Ui.tap(av, () -> { a.settingsSection = ""; Settings.open(a); });
  }
  return r;
 }

 /** Section heading. The action link sits on the page background, where the muted grey greys out in the light theme. */
 static View sectionHead(MainActivity a, String text, String action, Runnable onAction) {
  LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(action == null ? 26 : 14), 0, Ui.dp(action == null ? 12 : 0));
  r.addView(Ui.text(a, text, 17, Ui.ink, true), Ui.weight(1));
  if (action != null) { TextView x = Ui.text(a, action, 13, Ui.dark ? Ui.muted : Ui.ink, true); x.setPadding(Ui.dp(12), 0, 0, 0); x.setMinHeight(Ui.dp(48)); x.setGravity(Gravity.CENTER_VERTICAL | Gravity.END); r.addView(x); Ui.tap(x, onAction); }
  return r;
 }

 static String iconOf(Store.Tx t, Map<Long, Store.Cat> cats) {
  switch (t.kind) { case "transfer": return "swap"; case "lent": case "repay_out": return "lent"; case "borrowed": case "repay_in": return "borrowed"; default: Store.Cat c = cats.get(t.cat); return c == null ? (t.kind.equals("income") ? "coin" : "other") : c.icon; }
 }
 static String titleOf(Store.Tx t, Map<Long, Store.Cat> cats, Map<Long, Store.Person> people) {
  if (!t.note.isEmpty()) return t.note;
  Store.Person p = people.get(t.person); String who = p == null ? "" : p.name;
  switch (t.kind) { case "transfer": return "Transfer"; case "lent": return "Lent to " + who; case "borrowed": return "Borrowed from " + who; case "repay_in": return who + " paid back"; case "repay_out": return "Paid back " + who; default: Store.Cat c = cats.get(t.cat); return c == null ? Fmt.title(t.kind) : c.name; }
 }
 static String kindName(String k) { switch (k) { case "repay_in": return "Received back"; case "repay_out": return "Paid back"; default: return Fmt.title(k); } }

 static View txRow(MainActivity a, Store.Tx t, Map<Long, Store.Cat> cats, Map<Long, Store.Acc> accs, Map<Long, Store.Person> people, boolean showDate) {
  return txRow(a, t, cats, accs, people, showDate, false, null);
 }

 /** A row that can be ticked, and whose tap can mean something other than opening the entry. */
 static View txRow(MainActivity a, Store.Tx t, Map<Long, Store.Cat> cats, Map<Long, Store.Acc> accs, Map<Long, Store.Person> people, boolean showDate, boolean ticked, Runnable open) {
  LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(9), 0, Ui.dp(9)); r.setTag("txRow");
  Store.Cat c = cats.get(t.cat); int tone = Ui.surface2;
  FrameLayout b = ticked ? Ui.badge(a, "check", 44, Ui.accent, Ui.onAccent) : Ui.badge(a, iconOf(t, cats), 44, t.kind.equals("expense") || t.kind.equals("income") ? tone : Ui.surface2, Ui.ink);
  r.addView(b, Ui.lpm(Ui.dp(44), Ui.dp(44), 0, 0, 14, 0));
  LinearLayout m = Ui.col(a); TextView tt = Ui.text(a, titleOf(t, cats, people), 15, Ui.ink, true); tt.setMaxLines(2); tt.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(tt);
  Store.Acc ac = accs.get(t.account);
  // With no note the row's own title is already the category name, so printing it again here would read "Other · Bank".
  boolean titleIsCat = t.note.isEmpty() && (t.kind.equals("expense") || t.kind.equals("income"));
  String sub = (t.kind.equals("expense") || t.kind.equals("income") ? (c == null || titleIsCat ? "" : c.name + " · ") : kindName(t.kind) + " · ") + (ac == null ? "" : ac.name) + (t.kind.equals("transfer") && accs.get(t.dest) != null ? " to " + accs.get(t.dest).name : "") + (showDate ? " · " + Fmt.shortDate(t.day) : "");
  TextView st = Ui.text(a, sub, 12.5f, Ui.muted, false); st.setPadding(0, Ui.dp(4), 0, 0); st.setSingleLine(true); st.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(st);
  r.addView(m, Ui.weight(1));
  int sign = t.kind.equals("transfer") ? 0 : Store.sign(t.kind); String amt = (sign > 0 ? "+" : sign < 0 ? "-" : "") + Fmt.money(t.amount);
  TextView am = Ui.text(a, amt, 15, sign > 0 ? Ui.pos : Ui.ink, true); am.setPadding(Ui.dp(10), 0, 0, 0); am.setSingleLine(true); r.addView(am);
  Ui.tap(r, open == null ? () -> a.openTx(t) : open); return r;
 }

 static Map<Long, Store.Acc> accMap(Store db) { Map<Long, Store.Acc> m = new HashMap<>(); for (Store.Acc x : db.accounts()) m.put(x.id, x); return m; }
 static Map<Long, Store.Person> peopleMap(Store db) { Map<Long, Store.Person> m = new HashMap<>(); for (Store.Person x : db.people()) m.put(x.id, x); return m; }

 static View empty(MainActivity a, String icon, String head, String body) {
  LinearLayout c = Ui.col(a); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(Ui.dp(24), Ui.dp(28), Ui.dp(24), Ui.dp(28));
  c.addView(Ui.badge(a, icon, 56, Ui.surface2, Ui.ink)); TextView h = Ui.text(a, head, 16, Ui.ink, true); h.setPadding(0, Ui.dp(14), 0, Ui.dp(4)); c.addView(h);
  TextView b = Ui.text(a, body, 13.5f, Ui.muted, false); b.setGravity(Gravity.CENTER); c.addView(b); return c;
 }

 /** Empty state with one next-step button. */
 static View empty(MainActivity a, String icon, String head, String body, String label, Runnable next) {
  LinearLayout c = (LinearLayout) empty(a, icon, head, body);
  TextView b = Ui.button(a, label, true); c.addView(b, Ui.lpm(-2, -2, 0, 16, 0, 0)); Ui.tap(b, next); return c;
 }

 /** Top bar for pushed pages. */
 static View bar(MainActivity a, String title, MainActivity.Layer[] ref, String actionIcon, Runnable action) {
  LinearLayout r = Ui.row(a); r.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(6));
  FrameLayout back = Ui.badge(a, "back", 42, Ui.surface, Ui.ink); r.addView(back, Ui.lp(Ui.dp(42), Ui.dp(42))); Ui.tap(back, () -> a.close(ref[0])); back.setContentDescription(L.t("Back"));
  TextView t = Ui.big(a, title, 22, Ui.ink); t.setPadding(Ui.dp(14), 0, 0, 0); r.addView(t, Ui.weight(1));
  if (actionIcon != null) { FrameLayout f = Ui.badge(a, actionIcon, 42, Ui.accent, Ui.onAccent); r.addView(f, Ui.lp(Ui.dp(42), Ui.dp(42))); Ui.tap(f, action); f.setContentDescription(L.t("Add")); }
  return r;
 }

 /** A bar with the same control set as the chat header: one round action and one overflow. */
 static View bar2(MainActivity a, String title, MainActivity.Layer[] ref, String icon, Runnable action, Runnable more) {
  LinearLayout r = Ui.row(a); r.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(6));
  FrameLayout back = Ui.badge(a, "back", 40, Ui.surface, Ui.ink); r.addView(back, Ui.lp(Ui.dp(40), Ui.dp(40))); Ui.tap(back, () -> a.close(ref[0])); back.setContentDescription(L.t("Back"));
  TextView t = Ui.big(a, title, 19, Ui.ink); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setPadding(Ui.dp(14), 0, Ui.dp(8), 0); r.addView(t, Ui.weight(1));
  FrameLayout f = Ui.badge(a, icon, 34, Ui.surface, Ui.ink); r.addView(f, Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 8, 0)); Ui.tap(f, action); f.setContentDescription(L.t("New chat"));
  TextView m = Ui.text(a, "\u22ee", 20, Ui.ink, true); m.setGravity(android.view.Gravity.CENTER); m.setBackground(Ui.solid(17, Ui.surface)); m.setContentDescription(L.t("More"));
  Ui.tap(m, more); r.addView(m, Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 0, 0));
  return r;
 }

 /** Opens a full page with a back bar and scrolling body built by the filler. */
 static MainActivity.Layer page2(MainActivity a, String title, String icon, Runnable action, Runnable more, java.util.function.Consumer<LinearLayout> fill) {
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  ref[0] = a.open(() -> {
   LinearLayout outer = Ui.col(a); outer.addView(bar2(a, title, ref, icon, action, more));
   ScrollView s = new ScrollView(a); s.setVerticalScrollBarEnabled(false); LinearLayout c = Ui.col(a); c.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(40)); s.addView(c); fill.accept(c); Ui.enter(c); outer.addView(s, Ui.lp(-1, 0)); ((LinearLayout.LayoutParams) s.getLayoutParams()).weight = 1; return outer;
  }, false);
  return ref[0];
 }

 static MainActivity.Layer page(MainActivity a, String title, String actionIcon, Runnable action, java.util.function.Consumer<LinearLayout> fill) {
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  ref[0] = a.open(() -> {
   LinearLayout outer = Ui.col(a); outer.addView(bar(a, title, ref, actionIcon, action));
   ScrollView s = new ScrollView(a); s.setVerticalScrollBarEnabled(false); LinearLayout c = Ui.col(a); c.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(40)); s.addView(c); fill.accept(c); Ui.enter(c); outer.addView(s, Ui.lp(-1, 0)); ((LinearLayout.LayoutParams) s.getLayoutParams()).weight = 1; return outer;
  }, false);
  return ref[0];
 }
}
