package in.aicon.hisab;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Opens the ledger off the main thread. The first open can unlock the key, move an old file into the encrypted one and add indexes, which takes a while on a big ledger. A plain splash shows meanwhile and no screen is built until the Store is ready. */
final class StoreStart {
 private StoreStart() {}

 /** Opens and prepares the Store, then runs ready on the main thread. On a computer (unit tests) it runs at once. */
 static void run(Activity a, Store db, Runnable ready) {
  if (!Sql.PHONE) { warm(db); ready.run(); return; }
  a.setContentView(splash(a));
  new Thread(() -> {
   Throwable failed = null;
   long t0 = System.currentTimeMillis(); try { warm(db); db.setPref("startOpenMs", "" + (System.currentTimeMillis() - t0)); } catch (Throwable t) { failed = t; CrashLog.note(a, "StoreStart.warm", t); }
   final Throwable err = failed;
   a.runOnUiThread(() -> { if (a.isDestroyed() || a.isFinishing()) return; if (err == null) ready.run(); else a.setContentView(failure(a)); });
  }, "hisab-open-store").start();
 }

 /** Everything that must happen before the first screen: open, key, upgrade, first categories and accounts. */
 static void warm(Store db) { db.getWritableDatabase(); db.seedBasics(); }

 static android.view.View splash(Activity a) {
  boolean dark = (a.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
  FrameLayout f = new FrameLayout(a); f.setBackgroundColor(dark ? Color.BLACK : Color.WHITE); f.setTag("splash");
  TextView n = new TextView(a); n.setText("Hisab"); n.setTextSize(26); n.setTextColor(dark ? Color.WHITE : Color.BLACK); n.setGravity(Gravity.CENTER);
  f.addView(n, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
  ProgressBar p = new ProgressBar(a); f.addView(p, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM));
  p.setPadding(0, 0, 0, 160);
  return f;
 }

 /** Shown when the ledger would not open. Nothing was changed. Both languages, because the language setting lives in the ledger itself. */
 static android.view.View failure(Activity a) {
  String en = "Hisab could not open your ledger. Your data was not changed. Close the app and try again.";
  String ml = L.ML.get(en);
  TextView t = new TextView(a); t.setText(ml == null ? en : en + "\n\n" + ml); t.setTextSize(16); t.setPadding(48, 48, 48, 48); t.setGravity(Gravity.CENTER); t.setTag("openFailed");
  return t;
 }
}
