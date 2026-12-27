/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Live exchange rates for the Foreign panel.
 *
 *  One HTTPS GET per currency and date, no key, no ads, no analytics. The only things that leave
 *  the phone are the currency code and the date: never an amount, a note or a tag.
 *
 *  Frankfurter is asked first; when it has nothing for that day the fawazahmed0 dataset is used,
 *  stepping back up to a week to the newest file it published, and the date that file carries is
 *  the one reported. A looked-up rate is cached per currency and date, so a second entry on the
 *  same day costs no network call. */
final class FxRates {
 private FxRates() {}

 static final String FRANKFURTER = "frankfurter", FAWAZ = "fawazahmed0", MANUAL = "manual";
 /** How many days the fallback dataset may step back to find a published file. */
 static final int MAX_BACK_DAYS = 7;
 private static final int CONNECT_MS = 6000, READ_MS = 8000, MAX_BYTES = 262144, MAX_CALLS = 10;
 private static final String UA = "Hisab/1.0 (Android)";

 /** One rate: how many of the ledger's currency one unit of {@code code} is worth, and where that came from. */
 static final class Rate {
  final String code, day, source; final BigDecimal value;
  Rate(String code, BigDecimal value, String day, String source) { this.code = code; this.value = value; this.day = day; this.source = source; }
 }

 /** Gulf and common currencies first in the picker, in this order. */
 static final String[] PREFERRED = {"USD", "SAR", "AED", "QAR", "KWD", "OMR", "BHD", "GBP", "EUR", "MYR", "SGD", "CAD", "AUD", "JPY", "CNY", "KRW", "TRY", "EGP", "PKR", "BDT", "LKR", "NPR"};

 /** Names for the picker when the full list has never been fetched. */
 private static final String[][] BUILTIN = {
  {"USD", "US dollar"}, {"SAR", "Saudi riyal"}, {"AED", "UAE dirham"}, {"QAR", "Qatari riyal"}, {"KWD", "Kuwaiti dinar"},
  {"OMR", "Omani rial"}, {"BHD", "Bahraini dinar"}, {"GBP", "British pound"}, {"EUR", "Euro"}, {"MYR", "Malaysian ringgit"},
  {"SGD", "Singapore dollar"}, {"CAD", "Canadian dollar"}, {"AUD", "Australian dollar"}, {"JPY", "Japanese yen"}, {"CNY", "Chinese yuan"},
  {"KRW", "South Korean won"}, {"TRY", "Turkish lira"}, {"EGP", "Egyptian pound"}, {"PKR", "Pakistani rupee"}, {"BDT", "Bangladeshi taka"},
  {"LKR", "Sri Lankan rupee"}, {"NPR", "Nepalese rupee"}, {"CHF", "Swiss franc"}, {"THB", "Thai baht"}, {"NZD", "New Zealand dollar"},
  {"HKD", "Hong Kong dollar"}, {"IDR", "Indonesian rupiah"}, {"PHP", "Philippine peso"}, {"ZAR", "South African rand"}, {"KES", "Kenyan shilling"},
  {"NGN", "Nigerian naira"}, {"JOD", "Jordanian dinar"}, {"ILS", "Israeli shekel"}, {"RUB", "Russian rouble"}, {"BRL", "Brazilian real"}
};

 /** The ledger's own currency: the foreign amount is converted into this one. */
 static String home(Store db) {
  String h = db.pref("currency", "INR");
  return h == null || h.trim().isEmpty() ? "INR" : h.trim().toUpperCase(Locale.ROOT);
 }

 /** A rate already looked up for this currency and date, or null. Never touches the network. */
 static Rate cached(Store db, String code, String day) {
  String[] row = db.fxRate(code, day);
  if (row == null) return null;
  try { return new Rate(code, new BigDecimal(row[0]), row[1], row[2]); } catch (Exception e) { return null; }
 }

 /** The rate for one unit of {@code code} on {@code day}: cache, then Frankfurter, then the fallback
  *  dataset. Null when no rate could be had, which the caller shows as "type the rate yourself". */
 static Rate find(Store db, String code, String day) {
  if (code == null) return null;
  code = code.trim().toUpperCase(Locale.ROOT);
  if (code.length() != 3) return null;
  if (code.equals(home(db))) return new Rate(code, BigDecimal.ONE, day, MANUAL);
  Rate hit = cached(db, code, day);
  if (hit != null) return hit;
  LocalDate want;
  try { want = LocalDate.parse(day); } catch (Exception e) { return null; }
  if (want.isAfter(LocalDate.now())) return null;   // no rate exists for a day that has not happened
  int[] calls = {0};
  Rate got = null;
  try { got = frankfurter(db, code, want, calls); } catch (Exception e) { got = null; }
  if (got == null) { try { got = fawaz(db, code, want, calls); } catch (Exception e) { got = null; } }
  if (got == null) return null;
  db.fxRemember(code, day, got.value.toPlainString(), got.day, got.source);
  return got;
 }

 /** The full picker list, Gulf and common first, then everything else by code. */
 static List<String[]> picker(Store db) {
  Map<String, String> names = new LinkedHashMap<>();
  for (String[] row : saved(db)) names.put(row[0], row[1]);
  if (names.isEmpty()) for (String[] b : BUILTIN) names.put(b[0], b[1]);
  List<String[]> out = new ArrayList<>();
  for (String p : PREFERRED) { String n = names.remove(p); out.add(new String[]{p, n == null ? builtinName(p) : n}); }
  List<String> rest = new ArrayList<>(names.keySet());
  Collections.sort(rest);
  for (String r : rest) out.add(new String[]{r, names.get(r)});
  return out;
 }

 /** True while the picker is running on the built-in shortlist rather than the full list. */
 static boolean listIsShort(Store db) { return saved(db).isEmpty(); }

 /** Fetches every real currency Frankfurter knows and keeps the list for the picker. Crypto and
  *  metal tickers are dropped: the picker must never offer AAVE or XAU as a travel currency. */
 static void refreshList(Store db) throws IOException {
  JSONArray rows;
  try { rows = new JSONArray(get("https://api.frankfurter.dev/v2/currencies")); }
  catch (Exception e) { throw new IOException("currency list unreadable"); }
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < rows.length(); i++) {
   JSONObject o = rows.optJSONObject(i);
   if (o == null) continue;
   if (!"currency".equals(o.optString("type"))) continue;
   String code = o.optString("iso_code", "").toUpperCase(Locale.ROOT);
   String name = o.optString("name", "").trim();
   if (code.length() != 3 || name.isEmpty()) continue;
   if (b.length() > 0) b.append('\n');
   b.append(code).append('|').append(name.replace('|', ' ').replace('\n', ' '));
  }
  if (b.length() > 0) db.setPref("fxList", b.toString());
 }

 /** "Frankfurter", "fawazahmed0" or "set by you", for the lines that name the source. */
 static String sourceName(String src) {
  if (FRANKFURTER.equals(src)) return "Frankfurter";
  if (FAWAZ.equals(src)) return "fawazahmed0";
  return "set by you";
 }

 /** A rate with a fixed number of decimals and no trailing zeros, for showing. */
 static String plain(BigDecimal v, int scale) {
  if (v == null) return "";
  return v.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
 }

 // ---- sources ---------------------------------------------------------------------------------

 private static Rate frankfurter(Store db, String code, LocalDate day, int[] calls) throws IOException {
  String body = call("https://api.frankfurter.dev/v2/rates?base=" + home(db) + "&quotes=" + code + "&date=" + day, calls);
  if (body == null) return null;
  JSONArray rows;
  try { rows = new JSONArray(body); } catch (Exception e) { return null; }
  for (int i = 0; i < rows.length(); i++) {
   JSONObject o = rows.optJSONObject(i);
   if (o == null || !code.equalsIgnoreCase(o.optString("quote"))) continue;
   double per = o.optDouble("rate", 0);
   if (!(per > 0)) continue;                                     // empty array means "no rate for that day"
   BigDecimal value = BigDecimal.ONE.divide(BigDecimal.valueOf(per), 12, RoundingMode.HALF_UP);
   String got = o.optString("date", "");
   return new Rate(code, value, got.isEmpty() ? day.toString() : got, FRANKFURTER);
  }
  return null;
 }

 /** The fallback dataset: static JSON per day, and it has gaps. A missing day steps back one day at
  *  a time, and the date the file carries is what gets reported. */
 private static Rate fawaz(Store db, String code, LocalDate want, int[] calls) {
  String base = home(db).toLowerCase(Locale.ROOT), lower = code.toLowerCase(Locale.ROOT);
  String[] hosts = {"https://", ".currency-api.pages.dev/v1/currencies/" + base + ".min.json",
                    "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@", "/v1/currencies/" + base + ".min.json"};
  for (int back = 0; back <= MAX_BACK_DAYS; back++) {
   LocalDate d = want.minusDays(back);
   for (int h = 0; h < 2; h++) {
    String url = h == 0 ? hosts[0] + d + hosts[1] : hosts[2] + d + hosts[3];
    String body;
    try { body = call(url, calls); } catch (IOException e) { continue; }   // try the other host
    if (body == null) break;                                              // that day is missing on both hosts
    try {
     JSONObject o = new JSONObject(body);
     JSONObject table = o.optJSONObject(base);
     if (table == null) continue;
     double per = table.optDouble(lower, 0);
     if (!(per > 0)) continue;
     BigDecimal value = BigDecimal.ONE.divide(BigDecimal.valueOf(per), 12, RoundingMode.HALF_UP);
     String got = o.optString("date", "");
     return new Rate(code, value, got.isEmpty() ? d.toString() : got, FAWAZ);
    } catch (Exception e) { continue; }
   }
  }
  return null;
 }

 /** One HTTPS GET. Null when the server says that file does not exist; throws for anything else. */
 private static String call(String url, int[] calls) throws IOException {
  if (!url.startsWith("https://")) throw new IOException("not https");
  if (calls != null && ++calls[0] > MAX_CALLS) throw new IOException("too many calls");
  HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
  try {
   h.setConnectTimeout(CONNECT_MS); h.setReadTimeout(READ_MS); h.setInstanceFollowRedirects(true); h.setUseCaches(false);
   h.setRequestProperty("Accept", "application/json"); h.setRequestProperty("User-Agent", UA);
   int code = h.getResponseCode();
   if (code == 404) return null;
   if (code != 200) throw new IOException("HTTP " + code);
   if (!"https".equalsIgnoreCase(h.getURL().getProtocol())) throw new IOException("not https after redirect");
   try (InputStream in = h.getInputStream()) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n, total = 0;
    while ((n = in.read(buf)) > 0) { total += n; if (total > MAX_BYTES) throw new IOException("too big"); out.write(buf, 0, n); }
    return out.toString("UTF-8");
   }
  } finally { h.disconnect(); }
 }

 private static String get(String url) throws IOException { return call(url, null); }

 private static List<String[]> saved(Store db) {
  List<String[]> l = new ArrayList<>();
  String v = db.pref("fxList", "");
  if (v == null || v.isEmpty()) return l;
  for (String row : v.split("\n")) {
   int i = row.indexOf('|');
   if (i <= 0 || i == row.length() - 1) continue;
   l.add(new String[]{row.substring(0, i), row.substring(i + 1)});
  }
  return l;
 }

 private static String builtinName(String code) {
  for (String[] b : BUILTIN) if (b[0].equals(code)) return b[1];
  return code;
}
}
