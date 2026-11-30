package in.aicon.hisab;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Opens the ledger off the main thread. The first open can unlock the key, move an old file into the encrypted one and add indexes, which takes a while on a big ledger. The AiCoN launch screen shows meanwhile and no screen is built until the Store is ready. */
final class StoreStart {
 private StoreStart() {}

 /** Opens and prepares the Store, then runs ready on the main thread. On a computer (unit tests) it runs at once. */
 static View run(MainActivity a, Store db, Runnable ready) {
  if (!Sql.PHONE) { warm(db); ready.run(); return null; }
  View shown = a.launchSplash(); a.setContentView(shown);
  new Thread(() -> {
   Throwable failed = null;
   long t0 = System.currentTimeMillis(); try { warm(db); db.setPref("startOpenMs", "" + (System.currentTimeMillis() - t0)); } catch (Throwable t) { failed = t; CrashLog.note(a, "StoreStart.warm", t); }
   final Throwable err = failed;
   a.runOnUiThread(() -> { if (a.isDestroyed() || a.isFinishing()) return; if (err == null) ready.run(); else a.setContentView(failure(a)); });
  }, "hisab-open-store").start();
  return shown;
 }

 /** Colours and the motion setting of the last run, kept in a small plain file so the launch screen can look right before the ledger is open. No entries or names are stored here. */
 static void remember(Context c) {
  c.getSharedPreferences("launch", 0).edit().putInt("bg", Ui.bg).putInt("ink", Ui.ink).putInt("accent", Ui.accent).putInt("onAccent", Ui.onAccent).putBoolean("reduce", Ui.reduce).apply();
 }

 /** Applies the remembered look. On the very first start it follows the phone's dark or light setting. */
 static void restoreLook(Context c) {
  Ui.density = c.getResources().getDisplayMetrics().density;
  android.content.SharedPreferences p = c.getSharedPreferences("launch", 0);
  boolean dark = (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
  Ui.bg = p.getInt("bg", dark ? 0xFF000000 : 0xFFF5F1EA); Ui.ink = p.getInt("ink", dark ? 0xFFFFFFFF : 0xFF111111);
  Ui.accent = p.getInt("accent", 0xFFC7F23A); Ui.onAccent = p.getInt("onAccent", 0xFF111111);
  Ui.reduce = p.getBoolean("reduce", false);
 }

 /** Everything that must happen before the first screen: open, key, upgrade, first categories and accounts. */
 static void warm(Store db) { db.getWritableDatabase(); db.seedBasics(); }

 /** Shown when the ledger would not open. Nothing was changed. Both languages, because the language setting lives in the ledger itself. */
 static android.view.View failure(Activity a) {
  String en = "Hisab could not open your ledger. Your data was not changed. Close the app and try again.";
  String ml = L.ML.get(en);
  TextView t = new TextView(a); t.setText(ml == null ? en : en + "\n\n" + ml); t.setTextSize(16); t.setPadding(48, 48, 48, 48); t.setGravity(Gravity.CENTER); t.setTag("openFailed");
  return t;
 }
}
