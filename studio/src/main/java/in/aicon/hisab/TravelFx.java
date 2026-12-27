/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** The Foreign panel for travel spending: pick a currency, type the foreign amount, and the home
 *  amount fills itself in from the rate for that entry's own date. The rate can be typed over by
 *  hand, and when nothing can be fetched the two manual fields carry the entry.
 *
 *  Nothing about the entry is sent anywhere: only the currency code and the date go out. */
final class TravelFx {
 private TravelFx() {}

 /** What the panel starts from: the entry's date and the rate already stored on it, if any. */
 static final class Seed { LocalDate entry = LocalDate.now(); String code = "", rate = "", day = "", src = ""; }

 /** What the panel hands back, ready to go on the entry row. */
 static final class Pick { long home; String note = "", code = "", rate = "", day = "", src = ""; }

 /** A rate such as 83.5, above 0 and at most 1,000,000; null when it is not usable. */
 static BigDecimal parseRate(String s) {
  if (s == null) return null;
  String t = s.trim().replace(",", "");
  if (!t.matches("\\d{1,7}(\\.\\d{1,6})?")) return null;
  BigDecimal r = new BigDecimal(t);
  return r.signum() > 0 && r.compareTo(new BigDecimal("1000000")) <= 0 ? r : null;
 }

 /** Three letters, upper-cased; null otherwise. */
 static String parseCode(String s) {
  if (s == null) return null;
  String t = s.trim().toUpperCase(Locale.ROOT);
  return t.matches("[A-Z]{3}") ? t : null;
 }

 /** Foreign minor units (cents) to home minor units (paise), rounded to the nearest unit; -1 when it is not usable. */
 static long convert(long foreignMinor, BigDecimal rate) {
  if (foreignMinor <= 0 || rate == null) return -1;
  try { return new BigDecimal(foreignMinor).multiply(rate).setScale(0, RoundingMode.HALF_UP).longValueExact(); } catch (ArithmeticException e) { return -1; }
 }

 /** The line stored in the entry note, e.g. "USD 12.50 @ 83.5", with the rate's own date when that
  *  is not the entry's date, so a stepped-back rate is never read as that day's rate. */
 static String noteText(String code, long foreignMinor, BigDecimal rate, String rateDay, String entryDay) {
  String base = code + " " + Ledger.plain(foreignMinor) + " @ " + rate.stripTrailingZeros().toPlainString();
  if (rateDay == null || rateDay.isEmpty() || rateDay.equals(entryDay)) return base;
  return base + " (" + dayShort(rateDay) + " rate)";
 }

 static String dayShort(String iso) {
  try { LocalDate d = LocalDate.parse(iso); return d.getDayOfMonth() + " " + d.getMonth().getDisplayName(TextStyle.SHORT, L.locale()); }
  catch (Exception e) { return iso; }
 }

 /** The one line under the amount: where the rate stands, and never without its date. */
 static String rateLine(String code, FxRates.Rate r) {
  if (r == null) return "";
  if (FxRates.MANUAL.equals(r.source)) return "1 " + code + " = " + Fmt.symbol + FxRates.plain(r.value, 4) + " · " + FxRates.sourceName(r.source);
  return "1 " + code + " = " + Fmt.symbol + FxRates.plain(r.value, 4) + " · " + dayShort(r.day) + " rate · " + FxRates.sourceName(r.source);
 }

 /** The panel. Runs the lookup for the entry's own date, keeps the last currency as the default,
  *  and calls back with the home amount and the rate that produced it. */
 static void ask(MainActivity a, Store db, Seed seed, Consumer<Pick> done) {
  String home = FxRates.home(db);
  String start = seed.code == null || seed.code.isEmpty() ? db.pref("fxCode", "USD") : seed.code;
  if (start == null || start.length() != 3) start = "USD";
  final String[] code = {start.toUpperCase(Locale.ROOT)};
  final FxRates.Rate[] got = new FxRates.Rate[1];
  final boolean[] typed = {false};   // the rate field was edited by hand
  final boolean[] filling = {false};
  final boolean[] loading = {false};

  LinearLayout c = Sheets.sheetBody(a, "Foreign amount");

  LinearLayout cur = Ui.row(a);
  cur.setBackground(Ui.outline(Ui.surface2, Ui.line, 18, 1));
  cur.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
  cur.setMinimumHeight(Ui.dp(52));
  cur.addView(Ui.badge(a, "globe", 34, Ui.accent, Ui.onAccent), Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 12, 0));
  LinearLayout curText = Ui.col(a);
  TextView codeTv = Ui.text(a, code[0], 16, Ui.ink, true);
  TextView nameTv = Ui.text(a, nameOf(db, code[0]), 12.5f, Ui.muted, false);
  curText.addView(codeTv); curText.addView(nameTv);
  cur.addView(curText, Ui.weight(1));
  cur.addView(Ui.icon(a, "right", 18, Ui.muted));
  c.addView(cur, Ui.lpm(-1, -2, 0, 12, 0, 0));

  TextView amtLabel = Ui.label(a, "Amount in " + code[0]);
  amtLabel.setPadding(Ui.dp(4), Ui.dp(16), 0, Ui.dp(6)); c.addView(amtLabel);
  EditText amt = Sheets.field(a, "Amount in " + code[0], "", Sheets.NUMBER);
  amt.setTextSize(20); c.addView(amt);

  final TextView[] optInRef = new TextView[1];
  TextView line = Ui.text(a, "", 12.5f, Ui.muted, false);
  line.setPadding(Ui.dp(4), Ui.dp(10), 0, 0); c.addView(line);

  TextView rateLabel = Ui.label(a, "Rate: 1 " + code[0] + " = how many " + home);
  rateLabel.setPadding(Ui.dp(4), Ui.dp(14), 0, Ui.dp(6)); c.addView(rateLabel);
  EditText rate = Sheets.field(a, "Rate: 1 " + code[0] + " = how many " + home, "", Sheets.NUMBER);
  c.addView(rate);

  TextView shown = Ui.big(a, "", 24, Ui.ink);
  shown.setPadding(Ui.dp(4), Ui.dp(18), 0, 0); c.addView(shown);

  TextView ok = Ui.button(a, "Use it", true);
  c.addView(ok, Ui.lpm(-1, -2, 0, 16, 0, 0));
  TextView hint = Ui.text(a, "Only the currency code and the date are looked up. Your amount, note and tags stay on this phone.", 11.5f, Ui.muted, false);
  hint.setPadding(Ui.dp(4), Ui.dp(12), 0, 0); c.addView(hint);
  TextView optIn = Ui.text(a, L.t("Turn on rate lookups"), 12.5f, Ui.accent, true);
  optIn.setPadding(Ui.dp(4), Ui.dp(10), 0, 0); optIn.setVisibility(View.GONE); c.addView(optIn); optInRef[0] = optIn;

  final MainActivity.Layer[] ref = new MainActivity.Layer[1];

  Runnable[] paint = new Runnable[1];
  paint[0] = () -> {
   BigDecimal r = !typed[0] && got[0] != null ? got[0].value : parseRate(rate.getText().toString());
   long f = Ledger.parse(amt.getText().toString().trim().isEmpty() ? "x" : amt.getText().toString().trim());
   long homeMinor = f > 0 ? convert(f, r) : -1;
   if (homeMinor > 0) {
    shown.setText(Fmt.money(homeMinor)); shown.setTextColor(Ui.ink);
    ok.setText("Use " + Fmt.money(homeMinor));
   } else {
    shown.setText(" "); shown.setTextColor(Ui.muted);
    ok.setText(r == null ? (loading[0] ? "Looking up..." : "Type the rate") : "Type the amount");
   }
  };

  Runnable load = () -> {
   /* Off unless the user turned it on: the lookup sends the currency code and the date to a third party, and the
      app says everywhere that nothing else uses the internet. Typing the rate always works. */
   if (!db.flag("fxRates", false)) {
    got[0] = null; loading[0] = false;
    line.setText(L.t("Exchange rates are off. Type the rate yourself, or turn lookups on below."));
    if (optInRef[0] != null) optInRef[0].setVisibility(View.VISIBLE);
    paint[0].run(); return;
   }
   got[0] = null; typed[0] = false;
   loading[0] = true;
   line.setText("Looking up the " + dayShort(seed.entry.toString()) + " rate...");
   final String want = code[0], day = seed.entry.toString();
   new Thread(() -> {
    FxRates.Rate r = FxRates.find(db, want, day);
    a.runOnUiThread(() -> {
     if (!want.equals(code[0])) return;   // the currency changed while this was in flight
     got[0] = r;
     loading[0] = false;
     if (r == null) { line.setText("Rate could not be fetched. Type the rate yourself."); paint[0].run(); return; }
     filling[0] = true; rate.setText(FxRates.plain(r.value, 4)); filling[0] = false;
     line.setText(rateLine(want, r));
     paint[0].run();
    });
   }, "hisab-fx").start();
  };

  TextWatcher watch = new TextWatcher() {
   public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
   public void onTextChanged(CharSequence s, int i, int j, int k) { if (!filling[0]) paint[0].run(); }
   public void afterTextChanged(Editable e) {}
  };
  amt.addTextChangedListener(watch);
  rate.addTextChangedListener(watch);
  rate.addTextChangedListener(new TextWatcher() {
   public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
   public void onTextChanged(CharSequence s, int i, int j, int k) { if (!filling[0]) typed[0] = true; }
   public void afterTextChanged(Editable e) {}
  });

  Ui.tap(cur, () -> pickCurrency(a, db, code[0], chosen -> {
   code[0] = chosen[0]; codeTv.setText(chosen[0]); nameTv.setText(chosen[1]);
   amtLabel.setText("Amount in " + chosen[0]);
   rateLabel.setText("Rate: 1 " + chosen[0] + " = how many " + home);
   rate.setText(""); load.run();
  }));

  Ui.tap(ok, () -> {
   BigDecimal r = !typed[0] && got[0] != null ? got[0].value : parseRate(rate.getText().toString());
   long f = Ledger.parse(amt.getText().toString().trim());
   if (f <= 0) { a.toast("Type the amount in " + code[0], null); return; }
   if (r == null) { a.toast(loading[0] ? "Still looking up the rate" : "Type the rate, or pick the currency again", null); return; }
   long homeMinor = convert(f, r);
   if (homeMinor <= 0) { a.toast("That amount is too large", null); return; }
   boolean hand = typed[0] || got[0] == null;
   Pick p = new Pick();
   p.home = homeMinor; p.code = code[0]; p.rate = r.toPlainString();
   p.day = hand ? seed.entry.toString() : got[0].day;
   p.src = hand ? FxRates.MANUAL : got[0].source;
   p.note = noteText(code[0], f, r, p.day, seed.entry.toString());
   db.setPref("fxCode", code[0]);
   a.close(ref[0]);
   done.accept(p);
  });

  Ui.tap(optIn, () -> { db.setPref("fxRates", "1"); optIn.setVisibility(View.GONE); load.run(); });

  // An entry that already carries a rate keeps it: editing an old entry must not re-price it.
  if (seed.rate != null && !seed.rate.isEmpty()) {
   BigDecimal kept = parseRate(seed.rate);
   if (kept != null) {
    got[0] = new FxRates.Rate(code[0], kept, seed.day == null || seed.day.isEmpty() ? seed.entry.toString() : seed.day, seed.src == null || seed.src.isEmpty() ? FxRates.MANUAL : seed.src);
    filling[0] = true; rate.setText(FxRates.plain(kept, 4)); filling[0] = false;
    line.setText(rateLine(code[0], got[0]) + " · kept on this entry");
   } else load.run();
  } else load.run();

  paint[0].run();
  ref[0] = Sheets.show(a, c);
 }

 /** The picker: Gulf and common currencies first, then the full list, searchable by code or name. */
 static void pickCurrency(MainActivity a, Store db, String selected, Consumer<String[]> done) {
  LinearLayout c = Sheets.sheetBody(a, "Currency");
  EditText q = Sheets.field(a, "Search by code or name", "", Sheets.TEXT);
  q.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
  c.addView(q, Ui.lpm(-1, -2, 0, 4, 0, 10));
  LinearLayout list = Ui.col(a);
  ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false); sv.addView(list);
  c.addView(sv, new LinearLayout.LayoutParams(-1, Ui.dp(400)));
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  final List<String[]> all = new ArrayList<>(FxRates.picker(db));
  final Runnable[] fill = new Runnable[1];
  fill[0] = () -> {
   list.removeAllViews();
   String query = q.getText().toString().trim().toUpperCase(Locale.ROOT);
   boolean exact = false;
   for (String[] row : all) if (row[0].equals(query)) exact = true;
   if (query.matches("[A-Z]{3}") && !exact) {
    final String typedCode = query;
    list.addView(row(a, typedCode, "Use this code", false, () -> { a.close(ref[0]); done.accept(new String[]{typedCode, typedCode}); }));
   }
   int shown = 0;
   for (String[] row : all) {
    if (!query.isEmpty() && !row[0].contains(query) && !row[1].toUpperCase(Locale.ROOT).contains(query)) continue;
    final String[] pick = row;
    list.addView(row(a, row[0], row[1], row[0].equals(selected), () -> { a.close(ref[0]); done.accept(pick); }));
    if (++shown >= 200) break;
   }
   if (list.getChildCount() == 0) list.addView(row(a, "—", "Nothing matches that", false, () -> {}));
  };
  q.addTextChangedListener(new TextWatcher() {
   public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
   public void onTextChanged(CharSequence s, int i, int j, int k) { fill[0].run(); }
   public void afterTextChanged(Editable e) {}
  });
  fill[0].run();
  ref[0] = Sheets.show(a, c);
  // First run on this phone: the shortlist is shown now and the full list replaces it when it lands.
  if (FxRates.listIsShort(db)) new Thread(() -> {
   try {
    FxRates.refreshList(db);
    List<String[]> fresh = new ArrayList<>(FxRates.picker(db));
    a.runOnUiThread(() -> { all.clear(); all.addAll(fresh); fill[0].run(); });
   } catch (Exception ignored) { }
  }, "hisab-fx-list").start();
 }

 private static View row(MainActivity a, String code, String name, boolean selected, Runnable tap) {
  LinearLayout r = Ui.row(a);
  r.setPadding(Ui.dp(14), Ui.dp(11), Ui.dp(14), Ui.dp(11));
  if (selected) r.setBackground(Ui.shape(Ui.surface2, 18));
  LinearLayout col = Ui.col(a);
  col.addView(Ui.text(a, code, 16, Ui.ink, true));
  col.addView(Ui.text(a, name, 12.5f, Ui.muted, false));
  r.addView(col, Ui.weight(1));
  if (selected) r.addView(Ui.icon(a, "check", 20, Ui.ink));
  Ui.tap(r, tap);
  return r;
 }

 /** The English name for a code, from the fetched list or the built-in shortlist. */
 static String nameOf(Store db, String code) {
  for (String[] row : FxRates.picker(db)) if (row[0].equals(code)) return row[1];
  return code;
 }
}
