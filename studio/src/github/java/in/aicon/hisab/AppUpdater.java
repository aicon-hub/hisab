/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Self-update from Hisab's own GitHub releases, github build only.
 * Reads the newest release, downloads its APK, checks the file against the SHA-256 published beside it,
 * and hands it to Android's installer. Nothing installs without a matching checksum.
 */
final class AppUpdater implements in.aicon.hisab.platform.AppUpdateProvider {
 static final String LATEST = "https://api.github.com/repos/aicon-hub/hisab/releases/latest";
 public boolean canUpdate() { return true; }

 static final class Rel {
  String tag, apkName, apkUrl, shaUrl, sha; long size;
 }

 public void checkAndOffer(MainActivity a) {
  a.toast("Checking for updates…", null);
  new Thread(() -> {
   String msg = null; Rel r = null;
   try { r = latest(a); } catch (Exception e) { msg = e.getMessage() == null ? "Could not reach GitHub" : e.getMessage(); }
   final Rel found = r; final String err = msg;
   a.runOnUiThread(() -> {
    if (err != null) { a.toast(err, null); return; }
    if (found == null) { a.toast("No release found on GitHub", null); return; }
    String now = Settings.versionName(a);
    if (!newer(found.tag, now)) { a.toast("This is the newest build (" + now + ")", null); return; }
    Sheets.confirm(a, "Update to " + clean(found.tag) + "?", AiModels.mb(found.size) + " download. Hisab checks the file against the SHA-256 published with the release before Android's installer opens.", "Download", () -> download(a, found));
   });
  }, "hisab-update-check").start();
 }

 static String clean(String tag) { return tag.startsWith("v") ? tag.substring(1) : tag; }

 /** Compares the numbers at the start of each name: 1.0.66 beats 1.0.65. */
 static boolean newer(String tag, String now) {
  int[] x = nums(clean(tag)), y = nums(now);
  for (int i = 0; i < Math.max(x.length, y.length); i++) {
   int p = i < x.length ? x[i] : 0, q = i < y.length ? y[i] : 0;
   if (p != q) return p > q;
  }
  return false;
 }
 static int[] nums(String s) {
  String[] parts = s.split("[^0-9]+");
  java.util.List<Integer> out = new java.util.ArrayList<>();
  for (String p : parts) { if (p.isEmpty()) continue; if (out.size() >= 4) break; try { out.add(Integer.parseInt(p)); } catch (Exception e) { break; } }
  int[] r = new int[out.size()]; for (int i = 0; i < r.length; i++) r[i] = out.get(i); return r;
 }

 static Rel latest(MainActivity a) throws Exception {
  HttpURLConnection h = (HttpURLConnection) new URL(LATEST).openConnection();
  h.setConnectTimeout(15000); h.setReadTimeout(20000);
  h.setRequestProperty("Accept", "application/vnd.github+json");
  h.setRequestProperty("User-Agent", "Hisab/" + BuildConfig.VERSION_NAME);
  int code = h.getResponseCode();
  if (code != 200) throw new IOException("GitHub answered " + code);
  String body = read(h.getInputStream());
  h.disconnect();
  JSONObject o = new JSONObject(body);
  if (o.optBoolean("draft")) return null;
  Rel r = new Rel(); r.tag = o.optString("tag_name", "");
  if (r.tag.isEmpty()) return null;
  JSONArray assets = o.optJSONArray("assets");
  if (assets == null) return null;
  JSONObject best = null;
  for (int i = 0; i < assets.length(); i++) {
   JSONObject x = assets.optJSONObject(i); if (x == null) continue;
   String name = x.optString("name", "");
   if (!name.endsWith(".apk")) continue;
   if (best == null) best = x;
   else if (name.contains("github") && !best.optString("name", "").contains("github")) best = x;
  }
  if (best == null) return null;
  r.apkName = best.optString("name"); r.apkUrl = best.optString("browser_download_url"); r.size = best.optLong("size");
  String base = r.apkName.substring(0, r.apkName.length() - 4);
  for (int i = 0; i < assets.length(); i++) {
   JSONObject x = assets.optJSONObject(i); if (x == null) continue;
   String name = x.optString("name", "");
   if (!name.endsWith(".sha256")) continue;
   if (!name.startsWith(base)) continue;
   r.shaUrl = x.optString("browser_download_url");
   /* With timeouts: a checksum fetch that never answers used to leave "Checking for updates" on screen for ever. */
   HttpURLConnection sh = (HttpURLConnection) new URL(r.shaUrl).openConnection();
   sh.setConnectTimeout(15000); sh.setReadTimeout(20000);
   String line = read(sh.getInputStream()).trim();
   int sp = line.indexOf(' ');
   String hex = sp > 0 ? line.substring(0, sp) : line;
   if (hex.matches("[0-9a-fA-F]{64}")) r.sha = hex.toLowerCase(java.util.Locale.ROOT);
  }
  if (r.sha == null) throw new IOException("This release has no checksum file, so Hisab will not install it");
  return r;
 }

 static String read(InputStream in) throws Exception {
  try (InputStream i = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
   byte[] buf = new byte[8192]; int n; while ((n = i.read(buf)) > 0) out.write(buf, 0, n);
   return out.toString("UTF-8");
  }
 }

 static File dir(android.content.Context c) { File d = new File(c.getCacheDir(), "updates"); d.mkdirs(); return d; }

 void download(MainActivity a, Rel r) {
  LinearLayout c = Sheets.sheetBody(a, "Downloading " + clean(r.tag));
  DlBar bar = new DlBar(a); bar.set(0, true); c.addView(bar, Ui.lpm(-1, -2, 0, 10, 0, 0));
  TextView st = Ui.text(a, "0%", 12.5f, Ui.ink, true); c.addView(st, Ui.lpm(-1, -2, 0, 6, 0, 0));
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  ref[0] = Sheets.show(a, c);
  new Thread(() -> {
   String err = null;
   try {
    File out = new File(dir(a), "hisab-update.apk");
    HttpURLConnection h = (HttpURLConnection) new URL(r.apkUrl).openConnection();
    h.setConnectTimeout(20000); h.setReadTimeout(30000); h.setInstanceFollowRedirects(true);
    h.setRequestProperty("User-Agent", "Hisab/" + BuildConfig.VERSION_NAME);
    long done = 0, total = r.size > 0 ? r.size : 1, last = 0;
    try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(out)) {
     byte[] buf = new byte[1 << 16]; int n;
     while ((n = in.read(buf)) > 0) {
      o.write(buf, 0, n); done += n;
      if (done - last > 200000) { last = done; final long d = done; a.runOnUiThread(() -> { bar.set(d / (float) total, true); st.setText((int) Math.min(100, d * 100 / total) + "%  " + AiModels.mb(d) + " of " + AiModels.mb(total)); }); }
     }
    }
    if (!AiModels.sha256(out).equals(r.sha)) { out.delete(); throw new IOException("The download did not match its checksum and was discarded. Try again"); }
    final File apk = out;
    a.runOnUiThread(() -> { a.close(ref[0]); install(a, apk); });
   } catch (Exception e) { err = e.getMessage() == null ? "Download failed" : e.getMessage(); }
   final String fe = err;
   if (fe != null) a.runOnUiThread(() -> { a.close(ref[0]); a.toast(fe, null); });
  }, "hisab-update-download").start();
 }

 static void install(MainActivity a, File apk) {
  if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
   a.toast("Allow Hisab to install updates, then tap Check for updates again", null);
   try { a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); } catch (Exception ignored) { }
   return;
  }
  try {
   Uri u = androidx.core.content.FileProvider.getUriForFile(a, "in.aicon.hisab.pro.fileprovider", apk);
   Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   a.startActivity(i);
  } catch (Exception e) { a.toast("Could not open the installer", null); }
 }
}
