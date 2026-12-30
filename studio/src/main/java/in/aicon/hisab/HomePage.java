/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.time.*;
import java.util.*;

final class HomePage {
 private HomePage() {}

 /** Over the photo background the muted grey reads as ghost text in the light theme, so use ink there. */
 static int overBg() { return Ui.onBg(); }

 static View build(MainActivity a) {
  Store db = a.db; ScrollView[] sv = new ScrollView[1]; LinearLayout c = Kit.column(a, sv, true);
  LocalDate today = LocalDate.now(); YearMonth ym = YearMonth.from(today);
  Map<Long, Store.Cat> cats = db.categoryMap(); Map<Long, Store.Acc> accs = Kit.accMap(db); Map<Long, Store.Person> people = Kit.peopleMap(db);
  Map<Long, Long> budget = db.budgets(), byCat = db.expenseByCat(Fmt.from(ym), Fmt.to(ym));
  long[] totals = db.kindTotals(Fmt.from(ym), Fmt.to(ym)); long income = totals[0], spent = totals[1], budgeted = 0;
  for (Map.Entry<Long, Long> e : byCat.entrySet()) if (budget.containsKey(e.getKey())) budgeted += e.getValue();
  long totalBudget = 0; for (long k : budget.keySet()) totalBudget += db.effectiveLimit(k, ym);
  Profile.syncGooglePhoto(a);
  c.addView(greeting(a, today));

  boolean secHero = HomeCustom.on(db, "hero");
  LinearLayout hero = Ui.col(a); hero.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14));
  hero.setBackground(Ui.card(24)); hero.setTag("heroCard");
  int daysLeft = ym.lengthOfMonth() - today.getDayOfMonth() + 1; long left = totalBudget - budgeted;
  String lab; long big; String sub;
  if (totalBudget > 0) {
   if (left >= 0) { lab = "Safe to spend today"; big = left / daysLeft / 100 * 100; sub = L.isMl()?Fmt.money(totalBudget)+" ൽ "+Fmt.money(left)+" ബാക്കി · "+daysLeft+" ദിവസം":Fmt.money(left) + " left of " + Fmt.money(totalBudget) + " · " + daysLeft + (daysLeft == 1 ? " day" : " days") + " to go"; }
   else { lab = "Over budget by"; big = -left; sub = "Budgets total " + Fmt.money(totalBudget) + " this month"; }
  } else { lab = "Spent this month"; big = spent; sub = "Set budgets to see a daily safe amount"; }
  TextView l1 = Ui.text(a, lab, 13, overBg(), true); hero.addView(l1);
  TextView amt = Ui.big(a, Fmt.money(big), 46, Ui.ink); amt.setPadding(0, Ui.dp(8), 0, Ui.dp(6)); amt.setTag("heroAmount");
  /* Hidden touch: a double tap on the big number hides or shows the amounts, for when someone is looking over
     your shoulder. No setting to find, nothing moves on the screen until you do it. */
  final long[] lastTap = {0};
  amt.setOnClickListener(v -> {
   long now = System.currentTimeMillis();
   if (now - lastTap[0] < 400) { lastTap[0] = 0; boolean hid = a.db.flag("hideAll", false);
    a.db.setPref("hideAll", hid ? "0" : "1"); a.toast(hid ? "Amounts shown" : "Amounts hidden", null); a.refresh(); }
   else lastTap[0] = now;
  });
  hero.addView(amt);
  hero.addView(Ui.text(a, sub, 13.5f, overBg(), false));
  if (totalBudget > 0) { Charts.Pace p = new Charts.Pace(a, Math.max(0f, budgeted / (float) totalBudget), (today.getDayOfMonth() - 1f) / ym.lengthOfMonth(), Ui.ink, Ui.line); hero.addView(p, Ui.lpm(-1, Ui.dp(26), 0, 12, 0, 0));  }
  LinearLayout stats = Ui.row(a); stats.setPadding(0, Ui.dp(16), 0, 0);
  View[] st = {stat(a, "Income", Fmt.money(income)), stat(a, "Spent", Fmt.money(spent)), stat(a, "Net", Fmt.money(income - spent))};
  /* Tapping any of the three opens the month it comes from: the number is the door to the detail behind it. */
  for (View v : st) { v.setTag("statTap"); Ui.tap(v, () -> { a.tab = 3; a.refresh(); }); stats.addView(v, Ui.weight(1)); }
  hero.addView(stats);
  hero.addView(Speech.button(a, "Read out today", () -> Speech.say(a, Speech.todayLine(db, today) + " " + Speech.monthLine(db, ym))), Ui.lpm(-1, -2, 0, 12, 0, 0));
  /* Last seven days, read-only: what went out, what came in, and what that is a day. */
  {
   LocalDate weekAgo = today.minusDays(6);
   long[] wk = db.kindTotals(weekAgo.toString(), today.toString());
   long wkSpent = wk[1], wkIncome = wk[0];
   if (wkSpent > 0 || wkIncome > 0) {
    String line = L.t("Last 7 days") + ": " + Fmt.money(wkSpent) + " " + L.t("spent") + " · " + Fmt.money(wkSpent / 7) + " " + L.t("a day");
    TextView wkLine = Ui.text(a, line, 12.5f, overBg(), false); wkLine.setTag("weekLine");
    Ui.tap(wkLine, () -> { a.tab = 3; a.refresh(); });
    hero.addView(wkLine, Ui.lpm(-1, -2, 0, 10, 0, 0));
   }
  }
  long pace = Forecast.monthEnd(db, today);
  if (pace > 0) hero.addView(Ui.text(a, L.t("Pace") + ": ~" + Fmt.money(pace / 100 * 100) + " " + L.t("by month end"), 12.5f, overBg(), false), Ui.lpm(-1, -2, 0, 10, 0, 0));
  String goalLine = Habits.goalLine(db, today); if (goalLine != null) hero.addView(Ui.text(a, goalLine, 12.5f, overBg(), false), Ui.lpm(-1, -2, 0, 6, 0, 0));
  if (Profiles.hasSecond(a)) {
   int act = Profiles.active(a), nxt = Profiles.step(a, 1);
   TextView chip = Ui.text(a, profileChipText(a, act, nxt), 12.5f, overBg(), true);
   chip.setContentDescription(L.t("Switch profile")); chip.setTag("profileChip"); chip.setPadding(Ui.dp(2), Ui.dp(8), Ui.dp(10), Ui.dp(8));
   Ui.tap(chip, () -> a.switchProfile(Profiles.step(a, 1)));
   hero.addView(chip, Ui.lpm(-2, -2, 0, 2, 0, 0));
  }
  int streak = Habits.streak(db, today);
  if (streak >= 2) { TextView sp = Ui.text(a, streak + "d streak", 11.5f, Ui.ink, true); sp.setPadding(Ui.dp(10), Ui.dp(4), Ui.dp(10), Ui.dp(4)); sp.setBackground(Ui.solid(14, Ui.accent)); sp.setTag("streakPill"); hero.addView(sp, Ui.lpm(-2, -2, 0, 8, 0, 0)); }
  if (secHero) { c.addView(hero); c.addView(Ui.divider(a), Ui.lpm(-1, 1, 0, 10, 0, 6)); }

  long dailyLimit = 0; try { dailyLimit = Long.parseLong(db.pref("dailyLimit", "0")); } catch (Exception e) {}
  if (dailyLimit > 0 && HomeCustom.on(db, "leftToday")) {
   long todaySpent = db.expenseSum(today.toString(), today.toString());
   long leftToday = dailyLimit - todaySpent;
   LinearLayout dl = Ui.card(a); dl.setPadding(Ui.dp(18), Ui.dp(14), Ui.dp(18), Ui.dp(16));
   LinearLayout dlr = Ui.row(a); dlr.addView(Ui.text(a, "Left today", 13, Ui.muted, true), Ui.weight(1));
   dlr.addView(Ui.big(a, (leftToday < 0 ? "Over by " : "") + Fmt.money(leftToday < 0 ? -leftToday : leftToday), 20, leftToday < 0 ? Ui.neg : Ui.ink)); dl.addView(dlr);
   dl.addView(Ui.text(a, "Spent " + Fmt.money(todaySpent) + " of " + Fmt.money(dailyLimit) + " today", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 4, 0, 0));
   dl.addView(new Charts.Pace(a, Math.max(0f, todaySpent / (float) dailyLimit), -1f, leftToday < 0 ? Ui.neg : Ui.accent, Ui.surface2), Ui.lpm(-1, Ui.dp(16), 0, 10, 0, 0));
   c.addView(dl, Ui.lpm(-1, -2, 0, 12, 0, 0));
  }

  if(Privacy.backupDue(db)){TextView backup=Ui.button(a,"Keep a backup of your entries",false);c.addView(backup,Ui.lpm(-1,-2,0,12,0,0));Ui.tap(backup,()->Backup.password(a,true));}
  if (HomeCustom.on(db, "quickAdd")) c.addView(quickAdd(a), Ui.lpm(-1, -2, 0, 14, 0, 0));
  { AiPill ai = new AiPill(a, L.t("Hisab AI"), L.t("Ask about your money. Runs on this phone.")); Ui.tap(ai, () -> ChatPage.open(a)); c.addView(ai, Ui.lpm(-1, -2, 0, 10, 0, 0)); }
  LinearLayout kinds = Ui.row(a); kinds.setPadding(0, Ui.dp(12), 0, 0);
  String[][] ks = {{"expense", "up", "Spent"}, {"income", "download", "Income"}, {"lent", "lent", "Lent"}, {"borrowed", "borrowed", "Borrowed"}, {"transfer", "swap", "Move"}};
  for (String[] k : ks) { LinearLayout cell = Ui.col(a); cell.setGravity(Gravity.CENTER_HORIZONTAL); cell.addView(Ui.badge(a, k[1], 54, Ui.surface, Ui.ink)); TextView t = Ui.text(a, k[2], 12, overBg(), true); t.setPadding(0, Ui.dp(7), 0, 0); t.setGravity(Gravity.CENTER);cell.addView(t); kinds.addView(cell, Ui.weight(1)); Ui.tap(cell, () -> a.openEntry(k[0], null)); ((LinearLayout) cell).setContentDescription(L.t(k[2])); }
  if (HomeCustom.on(db, "kinds")) c.addView(kinds);

  List<Store.Rec> due = new ArrayList<>(); for (Store.Rec r : db.recurring()) if (r.active && Fmt.dateOr(r.next, today.plusYears(20)).isBefore(today.plusDays(8))) due.add(r);
  if (!due.isEmpty() && HomeCustom.on(db, "comingUp")) {
   final List<Store.Rec> dueF = due; c.addView(Speech.button(a, "Read out", () -> Speech.say(a, Speech.dueLine(dueF, today))), Ui.lpm(-1, -2, 0, 0, 0, 10));
   long dueSum = 0; for (Store.Rec r : due) dueSum += r.amount;
   View head = Kit.sectionHead(a, "Coming up", "All", () -> Pages.recurring(a));
   LinearLayout hr = (LinearLayout) head; TextView tot = Ui.text(a, Fmt.money(dueSum) + " " + L.t("in 7 days"), 12, Ui.muted, true); tot.setTag("dueTotal");
   hr.addView(tot, Ui.lpm(-2, -2, 8, 0, 8, 0));
   c.addView(head);
   LinearLayout card = Ui.card(a);
   for (int i = 0; i < due.size() && i < 3; i++) { Store.Rec r = due.get(i); if (i > 0) card.addView(Ui.divider(a)); card.addView(dueRow(a, r, today)); }
   c.addView(card);
  }

  boolean secAcc = HomeCustom.on(db, "accounts");
  if (secAcc) c.addView(Kit.sectionHead(a, "Accounts", "Manage", () -> Pages.accounts(a)));
  if (secAcc) {
  TextView hide=Ui.pill(a,db.flag("hideAll",false)?"Show balances":"Hide balances",db.flag("hideAll",false));hide.setTag("balanceToggle");c.addView(hide,Ui.lpm(-2,-2,0,0,0,12));Ui.tap(hide,()->{db.setPref("hideAll",db.flag("hideAll",false)?"0":"1");a.refresh();});
  HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout row = Ui.row(a); long total = 0;
  for (Store.Acc x : db.accounts()) { long bal = db.balance(x); total += bal; LinearLayout card = Ui.col(a); { android.graphics.drawable.Drawable d = Ui.card(22); card.setBackground(d); } card.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(18), Ui.dp(14)); card.addView(Ui.badge(a, x.kind.equals("cash") ? "cash" : x.kind.equals("bank") ? "bank" : x.kind.equals("card") ? "card" : "wallet", 36, Ui.surface2, Ui.ink)); TextView n = Ui.text(a, x.name, 13, Ui.muted, true); n.setPadding(0, Ui.dp(12), 0, Ui.dp(4)); card.addView(n); card.addView(Ui.big(a, Privacy.amount(db,x,bal), 19, bal < 0 ? Ui.neg : Ui.ink)); String sms=BankSms.display(db,x.id);if(sms!=null)card.addView(Ui.text(a,sms,11,Ui.muted,false),Ui.lpm(-1,-2,0,6,0,0)); row.addView(card, Ui.lpm(Ui.dp(170), -2, 0, 0, 10, 0)); }
  hs.addView(row); c.addView(hs);
  c.addView(Ui.text(a, L.t("Total across accounts")+"  " + (Privacy.anyHidden(db)?"••••":Fmt.money(total)), 12.5f, overBg(), true), Ui.lpm(-2, -2, 2, 12, 0, 0));
  }

  if (!budget.isEmpty() && HomeCustom.on(db, "budgets")) {
   c.addView(Kit.sectionHead(a, "Budgets", "Edit", () -> Pages.budgets(a)));
   HorizontalScrollView bs = new HorizontalScrollView(a); bs.setHorizontalScrollBarEnabled(false); LinearLayout br = Ui.row(a);
   int n = 0; for (Map.Entry<Long, Long> e : budget.entrySet()) { if (n++ >= 6) break; Store.Cat ct = cats.get(e.getKey()); if (ct == null) continue; long used = byCat.getOrDefault(e.getKey(), 0L); float f = used / (float) e.getValue(); LinearLayout cell = Ui.col(a); cell.setGravity(Gravity.CENTER_HORIZONTAL); { android.graphics.drawable.Drawable d = Ui.card(22); cell.setBackground(d); } cell.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(12));
    cell.addView(new Charts.Ring(a, Math.min(f, 1f), f > 1f ? Ui.neg : (Ui.dark ? Ui.accent : Ui.ink), ct.icon), Ui.lp(Ui.dp(72), Ui.dp(72))); TextView nm = Ui.text(a, ct.name, 13, Ui.ink, true); nm.setPadding(0, Ui.dp(10), 0, Ui.dp(3)); cell.addView(nm); cell.addView(Ui.text(a, f > 1f ? "Over by " + Fmt.compact(used - e.getValue()) : Fmt.compact(Math.max(0, e.getValue() - used)) + " left", 12, f > 1f ? Ui.neg : Ui.muted, false));
    br.addView(cell, Ui.lpm(Ui.dp(116), -2, 0, 0, 10, 0)); Ui.tap(cell, () -> Pages.budgets(a)); }
   bs.addView(br); c.addView(bs);
  }

  if (HomeCustom.on(db, "week")) {
  c.addView(Kit.sectionHead(a, "Last 7 days", null, null));
  final int[] back = {0}; // whole weeks back from the current one; swipe left goes as far back as there is history
  LinearLayout wc = Ui.card(a); FrameLayout holder = new FrameLayout(a); wc.addView(holder, Ui.lpm(-1, -2, 0, 0, 0, 0));
  final int[] lastBack = {0};
  final Runnable[] drawWeekRef = new Runnable[1];
  Runnable drawWeek = drawWeekRef[0] = () -> {
   int dir = Integer.compare(back[0], lastBack[0]); lastBack[0] = back[0];
   holder.removeAllViews();
   LocalDate end = today.minusDays(7L * back[0]), start = end.minusDays(6);
   long[] v = new long[7]; String[] lb = new String[7]; Map<String, Long> wk = db.expenseByDay(start.toString(), end.toString());
   for (int i = 0; i < 7; i++) { LocalDate d = start.plusDays(i); lb[i] = d.getDayOfWeek().getDisplayName(java.time.format.TextStyle.NARROW, L.locale()); Long dv = wk.get(d.toString()); if (dv != null) v[i] = dv; }
   long sum = 0; for (long x : v) sum += x;
   LinearLayout inner = Ui.col(a);
   LinearLayout hd = Ui.row(a); LinearLayout tt = Ui.col(a);
   tt.addView(Ui.big(a, Fmt.money(sum), 24, Ui.ink));
   TextView rng = Ui.text(a, Fmt.shortDate(start.toString()) + " - " + Fmt.shortDate(end.toString()) + (back[0] > 0 ? " · swipe left for newer, right for older" : " · swipe right for earlier"), 11.5f, Ui.muted, false); rng.setPadding(0, Ui.dp(3), 0, 0); tt.addView(rng);
   hd.addView(tt, Ui.weight(1)); hd.addView(Ui.text(a, "avg " + Fmt.money(sum / 7 / 100 * 100) + " a day", 12.5f, Ui.muted, true));
   inner.addView(hd);
   if (sum == 0) { TextView none = Ui.text(a, "No spending in these 7 days", 13, Ui.muted, false); none.setGravity(Gravity.CENTER); inner.addView(none, Ui.lpm(-1, Ui.dp(72), 0, 6, 0, 6)); }
   else inner.addView(new Charts.Bars(a, v, lb, back[0] == 0 ? 6 : -1, true), Ui.lpm(-1, Ui.dp(150), 0, 12, 0, 0));
   holder.addView(inner);
   if (Ui.motion(holder) && dir != 0) { inner.setTranslationX(dir * Ui.dp(36)); inner.setAlpha(0f); inner.animate().translationX(0).alpha(1f).setDuration(180).start(); }
  };
  drawWeek.run();
  if (Ui.motion(holder) && !db.flag("weekSwipeHint", false)) { db.setPref("weekSwipeHint", "1"); holder.postDelayed(() -> { if (back[0] == 0) holder.animate().translationX(Ui.dp(26)).setDuration(280).withEndAction(() -> holder.animate().translationX(0).setDuration(380).start()).start(); }, 900); }
  final float[] downX = {0, 0}; final boolean[] drag = {false};
  final int slop = android.view.ViewConfiguration.get(a).getScaledTouchSlop();
  wc.setOnTouchListener((vv, e) -> {
   int ac = e.getActionMasked();
   if (ac == android.view.MotionEvent.ACTION_DOWN) { downX[0] = e.getX(); downX[1] = e.getY(); drag[0] = false; return true; }
   float dx = e.getX() - downX[0], dy = e.getY() - downX[1];
   if (ac == android.view.MotionEvent.ACTION_MOVE) {
    if (!drag[0] && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.3f) { drag[0] = true; if (vv.getParent() != null) vv.getParent().requestDisallowInterceptTouchEvent(true); }
    if (drag[0]) holder.setTranslationX(back[0] == 0 && dx < 0 ? dx * .25f : dx * .6f);
    return true;
   }
   if (ac == android.view.MotionEvent.ACTION_UP || ac == android.view.MotionEvent.ACTION_CANCEL) {
    if (Ui.motion(holder)) holder.animate().translationX(0).setDuration(160).start(); else holder.setTranslationX(0);
    if (ac == android.view.MotionEvent.ACTION_UP && drag[0]) {
     if (dx > Ui.dp(48)) { Ui.buzzTick(vv); back[0]++; drawWeek.run(); }        // swipe right: earlier 7 days, no limit
     else if (dx < -Ui.dp(48) && back[0] > 0) { Ui.buzzTick(vv); back[0]--; drawWeek.run(); } // swipe left: towards this week
    }
    drag[0] = false;
   }
   return true;
  });
  c.addView(wc);
  }

  View insight = spendingInsight(a, db, today, ym);
  if (insight != null && HomeCustom.on(db, "budgets")) c.addView(insight, Ui.lpm(-1, -2, 0, 12, 0, 0));

  long owed = 0, owe = 0; for (Store.Person p : db.people()) { long nn = db.net(p.id); if (nn > 0) owed += nn; else owe -= nn; }
  if ((owed > 0 || owe > 0) && HomeCustom.on(db, "people")) {
   c.addView(Kit.sectionHead(a, "People", "Open", () -> a.showTab(4, true)));
   LinearLayout pr = Ui.row(a); pr.addView(pill(a, "They owe you", Fmt.money(owed), Ui.pos), Ui.lpm(0, -2, 0, 0, 5, 0)); ((LinearLayout.LayoutParams) pr.getChildAt(0).getLayoutParams()).weight = 1; pr.addView(pill(a, "You owe", Fmt.money(owe), Ui.neg), Ui.lpm(0, -2, 5, 0, 0, 0)); ((LinearLayout.LayoutParams) pr.getChildAt(1).getLayoutParams()).weight = 1; c.addView(pr);
  }

  if (HomeCustom.on(db, "recent")) {
  c.addView(Kit.sectionHead(a, "Recent", "See all", () -> a.showTab(1, true)));
  List<Store.Tx> rec = db.recent(6); LinearLayout rc = Ui.card(a); rc.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(8));
  if (rec.isEmpty()) rc.addView(Kit.empty(a, "ledger", "Nothing yet", "Tap the plus button to add your first entry.", "Add an entry", () -> a.openEntry(Store.KINDS[0], null)));
  for (int i = 0; i < rec.size(); i++) { if (i > 0) rc.addView(Ui.divider(a)); rc.addView(Kit.txRow(a, rec.get(i), cats, accs, people, true)); }
  c.addView(rc);
  }
  Ui.enter(c);
  return sv[0];
 }

 /** Header: date, big hello with the person's name (Google given name when no name was set), and a time-of-day greeting under it. */
 static View greeting(MainActivity a, LocalDate today) {
  Store db = a.db;
  String name = db.pref("name", "You");
  if (name.equals("You") || name.trim().isEmpty()) {
   try { String g = in.aicon.hisab.platform.Platform.backup().givenName(a); if (g != null && !g.trim().isEmpty()) name = g.trim(); } catch (Throwable ignored) {}
  }
  LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(6), 0, Ui.dp(18));
  LinearLayout t = Ui.col(a);
  int labelTone = overBg();
  t.addView(Ui.text(a, today.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, L.locale()) + ", " + Fmt.shortDate(today.toString()), 13, labelTone, true));
  TextView h = Ui.big(a, "Hello, " + name, 32, Ui.ink); h.setPadding(0, Ui.dp(5), 0, Ui.dp(3)); t.addView(h);
  t.addView(Ui.text(a, L.t(greet(java.time.LocalTime.now().getHour())), 13.5f, labelTone, false));
  r.addView(t, Ui.weight(1));
  r.addView(profileAvatar(a), Ui.lp(Ui.dp(48), Ui.dp(48)));
  return r;
 }
 /** The round picture on Home, with no gear on it. Tap opens the profile list, so switching lives where the face is, and Settings is one row inside that list. Swipe up for the next profile, down for the previous one, as before. */
 static View profileAvatar(MainActivity a) {
  android.widget.FrameLayout f = new android.widget.FrameLayout(a); f.setTag("profileAvatar");
  f.addView(Profile.avatar(a, 44), new android.widget.FrameLayout.LayoutParams(Ui.dp(44), Ui.dp(44), android.view.Gravity.START | android.view.Gravity.TOP));
  f.setContentDescription(L.t("Switch profile"));
  f.setOnClickListener(v -> Profiles.open(a));
  Ui.pressable(f);
  f.setOnTouchListener(avatarTouch(a));
  return f;
 }

 private static View.OnTouchListener avatarTouch(MainActivity a) {
  final float[] y0 = new float[1]; final int slop = android.view.ViewConfiguration.get(a).getScaledTouchSlop();
  return (v, e) -> {
   if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) { y0[0] = e.getY(); if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true); return false; }
   if (e.getActionMasked() != android.view.MotionEvent.ACTION_UP) return false;
   float dy = e.getY() - y0[0];
   if (Math.abs(dy) <= Math.max(slop * 2, Ui.dp(24))) return false;
   v.setPressed(false); if (Profiles.count(a) > 1) a.switchProfile(Profiles.step(a, dy < 0 ? 1 : -1));
   return true;
  };
 }
 static String greet(int hour) { return hour >= 5 && hour < 12 ? "Good morning" : hour >= 12 && hour < 17 ? "Good afternoon" : hour >= 17 && hour < 21 ? "Good evening" : "Good night"; }

 /** Small budget analysis: this month so far against the same days last month. Null when there is nothing to compare. */
 static View spendingInsight(MainActivity a, Store db, LocalDate today, YearMonth ym) {
  YearMonth last = ym.minusMonths(1);
  int days = Math.min(today.getDayOfMonth(), last.lengthOfMonth());
  long thisMtd = 0, lastSame = 0;
  thisMtd += db.expenseSum(Fmt.from(ym), today.toString());
  lastSame += db.expenseSum(Fmt.from(last), last.atDay(days).toString());
  if (thisMtd == 0 && lastSame == 0) return null;
  LinearLayout card = Ui.card(a); card.setPadding(Ui.dp(18), Ui.dp(14), Ui.dp(18), Ui.dp(14));
  long diff = thisMtd - lastSame;
  String line1 = "This month so far: " + Fmt.money(thisMtd) + "  ·  same " + days + (days == 1 ? " day" : " days") + " last month: " + Fmt.money(lastSame);
  card.addView(Ui.text(a, line1, 13.5f, Ui.ink, true));
  if (lastSame > 0) {
   String line2 = diff == 0 ? "Exactly the same as last month" : Fmt.money(Math.abs(diff)) + (diff > 0 ? " more than last month" : " less than last month");
   TextView t2 = Ui.text(a, line2, 13, diff > 0 ? Ui.neg : Ui.pos, true); t2.setPadding(0, Ui.dp(5), 0, 0); card.addView(t2);
  }
  return card;
 }

 static View stat(MainActivity a, String k, String v) { LinearLayout l = Ui.col(a); l.addView(Ui.text(a, k, 12, overBg(), true)); TextView t = Ui.text(a, v, 14.5f, Ui.ink, true); t.setPadding(0, Ui.dp(4), 0, 0); l.addView(t); return l; }
 static View pill(MainActivity a, String k, String v, int color) { LinearLayout l = Ui.col(a); { android.graphics.drawable.Drawable d = Ui.card(22); l.setBackground(d); } l.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14)); l.addView(Ui.text(a, k, 12.5f, Ui.muted, true)); TextView t = Ui.big(a, v, 21, color); t.setPadding(0, Ui.dp(6), 0, 0); l.addView(t); return l; }

 static View dueRow(MainActivity a, Store.Rec r, LocalDate today) {
  LinearLayout row = Ui.row(a); row.setPadding(0, Ui.dp(9), 0, Ui.dp(9)); row.addView(Ui.badge(a, "repeat", 40, Ui.surface2, Ui.ink), Ui.lpm(Ui.dp(40), Ui.dp(40), 0, 0, 12, 0));
  long days = java.time.temporal.ChronoUnit.DAYS.between(today, Fmt.dateOr(r.next, today)); String when = days < 0 ? "Overdue" : days == 0 ? "Today" : days == 1 ? "Tomorrow" : L.isMl()?days+" ദിവസത്തിൽ":"In " + days + " days";
  LinearLayout m = Ui.col(a); m.addView(Ui.text(a, r.title, 15, Ui.ink, true)); TextView s = Ui.text(a, L.t(when) + " · " + Fmt.money(r.amount), 12.5f, days < 0 ? Ui.neg : Ui.muted, false); s.setPadding(0, Ui.dp(3), 0, 0); m.addView(s); row.addView(m, Ui.weight(1));
  TextView add = Ui.text(a, "Add", 13, Ui.onAccent, true); add.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(8)); add.setBackground(Ui.solid(18, Ui.accent)); row.addView(add); Ui.tap(add, () -> { a.db.confirm(r); a.refresh(); a.toast(r.title + " added", null); });
  return row;
 }

 /** Says which profile is open now and which one a tap opens. An unnamed profile gets a hint to name it. */
 static String profileChipText(MainActivity a, int act, int nxt) {
  String now = Profiles.name(a, act), next = Profiles.name(a, nxt);
  String line = "\u21C4  " + L.t("Now in") + " " + now + "  \u00B7  " + L.t("Tap for") + " " + next;
  return now.equals(Profiles.defaultName(act)) && act > 1 ? line + "\n" + L.t("Name this profile in Settings, Profiles") : line;
 }

 static View quickAdd(MainActivity a) {
  LinearLayout r = Ui.row(a); { android.graphics.drawable.Drawable d = Ui.card(28); r.setBackground(d); } r.setPadding(Ui.dp(18), Ui.dp(4), Ui.dp(6), Ui.dp(4));
  EditText e = new EditText(a); e.setHint(L.t("Type it: tea 40")); e.setHintTextColor(Ui.withAlpha(Ui.ink, 0xA6)); e.setTextColor(Ui.ink); e.setTextSize(15); e.setTypeface(Ui.body); e.setBackground(null); e.setSingleLine(true); e.setImeOptions(EditorInfo.IME_ACTION_DONE); e.setInputType(InputType.TYPE_CLASS_TEXT); e.setTag("quickEntry");
  animateHint(e);
  r.addView(e, Ui.weight(1));
  MicButton mic = new MicButton(a); r.addView(mic, Ui.lp(Ui.dp(50), Ui.dp(50)));
  FrameLayout go = Ui.badge(a, "check", 42, Ui.dark ? Ui.accent : Ui.ink, Ui.dark ? Ui.onAccent : 0xFFFFFFFF); r.addView(go, Ui.lp(Ui.dp(42), Ui.dp(42))); go.setContentDescription(L.t("Add typed entry"));
  final boolean[] viaVoice = {false};
  VoicePill vp = new VoicePill(a);
  r.addView(vp, 1, Ui.weight(1));
  Ui.tap(mic, () -> { mic.setListening(true); Voice.tap(a, v -> { viaVoice[0] = true; e.setText(v); e.setSelection(v.length()); }, on -> a.runOnUiThread(() -> { mic.setListening(on); if (on) { e.setVisibility(View.GONE); go.setVisibility(View.GONE); vp.start(); } else { vp.stop(); e.setVisibility(View.VISIBLE); go.setVisibility(View.VISIBLE); } })); });
  Runnable submit = () -> { String s = e.getText().toString().trim(); if (s.isEmpty()) return; Store.Tx t = parse(a.db, s); if (t == null) { a.toast(L.t("Include an amount, like tea 40") + " (" + L.t("Heard") + ": " + s + ")", null); return; } long id = a.db.save(t); if(id<0){a.toast("Entry could not be saved",null);return;} e.setText(L.t("")); View focus=a.getCurrentFocus();if(focus!=null)((android.view.inputmethod.InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(),0); a.refresh(); if (viaVoice[0]) { viaVoice[0] = false; Speech.heard(a, t.amount, a.db.categoryMap().get(t.cat) != null ? a.db.categoryMap().get(t.cat).name : null); } else Speech.saved(a, "Added", t.amount, a.db.categoryMap().get(t.cat) != null ? a.db.categoryMap().get(t.cat).name : null); a.toast("Added " + Fmt.money(t.amount) + (a.db.categoryMap().get(t.cat) != null ? " · " + a.db.categoryMap().get(t.cat).name : ""), () -> { a.db.deleteTx(id); a.refresh(); }); };
  Ui.tap(go, submit); e.setOnEditorActionListener((v, id, ev) -> { if(id==EditorInfo.IME_ACTION_DONE || (ev!=null && ev.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER && ev.getAction()==android.view.KeyEvent.ACTION_DOWN)){submit.run();return true;}return false; });
  return r;
 }

 /** Slowly types the example into the empty, unfocused quick-add bar, erases it, and starts again. Stops for good once the person types or focuses the field. */
 static void animateHint(EditText e) {
  final String full = L.t("Type it: tea 40").toString();
  final int[] pos = {0}; final boolean[] del = {false}; final boolean[] done = {false};
  Runnable tick = new Runnable() {
   @Override public void run() {
    if (done[0] || !e.isAttachedToWindow()) return;
    if (e.hasFocus() || e.getText().length() > 0) { done[0] = true; e.setHint(full); return; }
    if (!del[0]) {
     pos[0]++; e.setHint(full.substring(0, pos[0]));
     if (pos[0] >= full.length()) { del[0] = true; e.postDelayed(this, 2200); } else e.postDelayed(this, 65);
    } else {
     pos[0] -= 3; if (pos[0] <= 0) { pos[0] = 0; del[0] = false; e.setHint(""); e.postDelayed(this, 700); } else { e.setHint(full.substring(0, pos[0])); e.postDelayed(this, 26); }
    }
   }
  };
  e.postDelayed(tick, 1200);
 }

 static final String[][] WORDS = {
  {"Food", "tea coffee lunch dinner breakfast snack snacks food biryani juice meal chai chaya chaaya kaapi kattan kanji oonu bhakshanam sadya"}, {"Groceries", "milk vegetables fruits groceries grocery rice eggs paal mutta pazham pachakkari ari"}, {"Transport", "auto bus metro cab taxi uber ola train ticket parking yathra"},
  {"Fuel", "petrol diesel fuel"}, {"Bills", "recharge bill electricity wifi internet rent water gas"}, {"Health", "medicine pharmacy doctor hospital marunnu asupatri"}, {"Fun", "movie game netflix show cinema padam sinima"}, {"Education", "book books fees course exam pustakam"}, {"Shopping", "shirt shoes clothes dress shopping uduppu"}};
 static Store.Tx parse(Store db, String s) {
  if(s==null||s.trim().isEmpty())return null;
  String value=s.trim();LocalDate day=LocalDate.now();
  { StringBuilder nb = new StringBuilder(value); for (int i = 0; i < nb.length(); i++) { char ch = nb.charAt(i); if (ch >= '\u0D66' && ch <= '\u0D6F') nb.setCharAt(i, (char) ('0' + ch - '\u0D66')); } value = nb.toString(); }
  java.util.regex.Matcher date=java.util.regex.Pattern.compile("\\b(20[0-9]{2}-[0-9]{2}-[0-9]{2})\\b").matcher(value);
  if(date.find()){try{day=LocalDate.parse(date.group(1));}catch(Exception e){return null;}value=value.replace(date.group(1),"");}
  else if(value.toLowerCase(Locale.ROOT).matches("(?s).*\\byesterday\\b.*")||value.toLowerCase(Locale.ROOT).matches("(?s).*\\binnale\\b.*"))day=day.minusDays(1);
  value=value.replaceAll("(?i)\\b(yesterday|today|innale|innu)\\b", " ").replaceAll("(?i)\\b(?:rs\\.?|inr)\\s*", "").replace("₹","");
  java.util.regex.Matcher amount=java.util.regex.Pattern.compile("(?<![a-zA-Z0-9.-])([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?![0-9.])").matcher(value);
  if(!amount.find()){SpokenNumber.Hit said=SpokenNumber.find(value);if(said==null)return null;value=said.rest+" "+said.amount;amount=java.util.regex.Pattern.compile("(?<![a-zA-Z0-9.-])([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?![0-9.])").matcher(value);if(!amount.find())return null;}String token=amount.group(1);long amt=Ledger.parse(token.replace(",",""));int st=amount.start(),en=amount.end();if(amt<=0||amount.find())return null;
  String note=(value.substring(0,st)+" "+value.substring(en)).trim().replaceAll("\\s+"," ");String lower=note.toLowerCase(Locale.ROOT);boolean income=lower.matches("(?s).*\\b(salary|received|got|income|shambalam|sambalam|ശമ്പളം|വരുമാനം)\\b.*");String catName=null;
  for(String w:lower.split("\\s+"))for(String[] group:WORDS)if(Arrays.asList(group[1].split(" ")).contains(w))catName=group[0];
  if(catName==null)catName=CategoryIcons.existingCategory(CategoryIcons.suggest(note));
  List<Store.Acc> accs=db.accounts();if(accs.isEmpty())return null;Store.Tx t=new Store.Tx();t.kind=income?"income":"expense";t.amount=amt;t.day=day.toString();t.note=note.isEmpty()?(income?"Income":"Expense"):Fmt.title(note);t.account=accs.get(0).id;
  for(Store.Acc ac:accs)if((""+ac.id).equals(db.pref("lastAcc","0")))t.account=ac.id;
  for(Store.Cat c:db.categories(t.kind))if((income&&c.name.equals("Salary"))||(!income&&c.name.equals(catName)))t.cat=c.id;
  for(Store.Cat c:db.categories(t.kind))if(!c.name.isEmpty() && lower.equals(c.name.toLowerCase(Locale.ROOT)))t.cat=c.id;
  if(t.cat==0)for(Store.Cat c:db.categories(t.kind))if(c.name.toLowerCase(Locale.ROOT).startsWith("other"))t.cat=c.id;
  return t;
 }
}
