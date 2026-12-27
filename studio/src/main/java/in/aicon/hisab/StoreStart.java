/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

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

 /** Shown when the ledger would not open. Nothing was changed, and there are two ways out: restore a backup, or
  *  start over. Starting over keeps the old file on the phone, renamed, so a bad day is not a deletion. Both
  *  languages, because the language setting lives in the ledger itself. */
 static android.view.View failure(Activity a) {
  String en = "Hisab could not open your ledger. Your data was not changed.";
  String ml = L.ML.get(en);
  LinearLayout col = Ui.col(a); col.setPadding(Ui.dp(28), Ui.dp(28), Ui.dp(28), Ui.dp(28)); col.setGravity(Gravity.CENTER);
  TextView t = new TextView(a); t.setText(ml == null ? en : en + "\n\n" + ml); t.setTextSize(16); t.setTextColor(Ui.ink); t.setGravity(Gravity.CENTER); t.setTag("openFailed");
  col.addView(t);
  TextView restore = Ui.button(a, both("Restore a backup"), true);
  col.addView(restore, Ui.lpm(-1, -2, 0, 24, 0, 0));
  TextView fresh = Ui.button(a, both("Start over with an empty ledger"), false);
  col.addView(fresh, Ui.lpm(-1, -2, 0, 12, 0, 0));
  TextView note = new TextView(a); note.setText(both("Starting over keeps the old file on this phone, renamed, in case it can be opened later. Restoring a backup replaces what is in the app now.").replace(" · ", "\n")); note.setTextSize(13); note.setTextColor(Ui.muted); note.setPadding(0, Ui.dp(18), 0, 0);
  col.addView(note);
  Ui.tap(restore, () -> { if (!keepOldAndReset(a)) return; if (a instanceof MainActivity) { MainActivity m = (MainActivity) a; m.getIntent().putExtra("openRestore", true); m.recreate(); } });
  Ui.tap(fresh, () -> { if (keepOldAndReset(a)) a.recreate(); });
  return col;
 }

 /** English and Malayalam together: the language setting lives inside the ledger that would not open. */
 static String both(String en) { String ml = L.ML.get(en); return ml == null ? en : en + " · " + ml; }

 /** Moves a ledger that cannot be opened out of the way and forgets the key that cannot open it. The file itself is
  *  never deleted, and the key is only cleared once the rename has actually happened. */
 static boolean keepOldAndReset(Context c) {
  File f = c.getDatabasePath(Profiles.dbName(c));
  boolean moved = !f.exists() || f.renameTo(new File(f.getPath() + ".unreadable-" + System.currentTimeMillis()));
  if (!moved) { CrashLog.note(c, "StoreStart.keepOldAndReset", new java.io.IOException("could not move " + f)); return false; }
  for (String s : new String[]{"-wal", "-shm", "-journal"}) { File side = new File(f.getPath() + s); if (side.exists()) side.delete(); }
  c.getSharedPreferences("hisab_dbkey", Context.MODE_PRIVATE).edit().remove("k1").commit();
  return true;
 }
}
