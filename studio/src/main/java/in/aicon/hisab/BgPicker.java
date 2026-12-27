/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.InputStream;

/** Pick a background: 22 built in, or one photo from the user's own storage. */
final class BgPicker {
 private BgPicker() {}

 static void open(MainActivity a) {
  Kit.page(a, "Background", null, null, c -> {
   c.addView(Ui.text(a, "Pick what sits behind your entries. A soft scrim is drawn over the image so text and cards stay readable.", 13.5f, Ui.muted, false), Ui.lpm(-1, -2, 2, 0, 0, 12));

   String cur = Bg.id(a.db);
   LinearLayout row = null;
   for (int i = 0; i < Bg.COUNT; i++) {
    if (i % 3 == 0) { row = Ui.row(a); c.addView(row, Ui.lpm(-1, -2, 0, 0, 0, 10)); }
    final String slot = Bg.slot(i);
    LinearLayout cell = Ui.col(a); cell.setTag("bg:" + slot);
    FrameLayout frame = new FrameLayout(a);
    frame.setBackground(Ui.outline(Ui.surface2, Ui.line, 16, 1));
    frame.setClipToOutline(true);
    ImageView iv = new ImageView(a);
    Bitmap th = Bg.thumb(a, slot);
    if (th != null) { iv.setImageBitmap(th); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); }
    else { iv.setBackground(Ui.shape(Ui.surface2, 16)); }
    frame.addView(iv, new FrameLayout.LayoutParams(-1, -1));
    if (slot.equals(cur)) {
     View dot = new View(a);
     dot.setBackground(Ui.shape(Ui.accent, 10));
     FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(Ui.dp(18), Ui.dp(18), Gravity.TOP | Gravity.END);
     dp.setMargins(0, Ui.dp(6), Ui.dp(6), 0);
     frame.addView(dot, dp);
    }
    cell.addView(frame, Ui.lp(-1, Ui.dp(104)));
    TextView name = Ui.text(a, L.t(Bg.name(slot)), 12, slot.equals(cur) ? Ui.ink : Ui.muted, slot.equals(cur));
    name.setGravity(Gravity.CENTER); name.setPadding(0, Ui.dp(6), 0, 0);
    cell.addView(name);
    Ui.tap(cell, () -> { Bg.choose(a, a.db, slot); a.restyle(); a.refresh(); a.toast(L.t("Background set"), null); });
    row.addView(cell, Ui.weight(1));
    if (i % 3 != 2) row.addView(Ui.hspace(a, 10));
   }

   LinearLayout k = Ui.card(a);
   k.addView(Settings.item(a, "camera", "Use a photo from my phone", Bg.isPhoto(a.db) ? L.t("In use") : null, () -> pickPhoto(a)));
   k.addView(Ui.divider(a));
   k.addView(Settings.item(a, "bin", "Reset to the default background", Bg.isDefault(a.db) ? L.t("In use") : null, () -> {
    Bg.reset(a, a.db); a.restyle(); a.refresh(); a.toast(L.t("Default background restored"), null);
   }));
   c.addView(k, Ui.lpm(-1, -2, 0, 16, 0, 0));
   c.addView(Ui.text(a, "A photo is copied into Hisab's own storage, sealed with the same key as your attachments, and never uploaded. Hisab reads it once when you pick it, so it needs no photo-library permission.", 12, Ui.muted, false), Ui.lpm(-1, -2, 2, 12, 0, 0));
  });
 }

 /** Photo picker: the system file picker, so nothing is read except the one file the user chooses. */
 static void pickPhoto(MainActivity a) {
  Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
  a.request(i, d -> {
   Uri u = d == null ? null : d.getData();
   if (u == null) return;
   new Thread(() -> {
    Bitmap b = null;
    try {
     BitmapFactory.Options o = new BitmapFactory.Options();
     o.inJustDecodeBounds = true;
     try (InputStream in = a.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, o); }
     int s = 1; while (o.outWidth / (s * 2) >= 1080) s *= 2;
     BitmapFactory.Options r = new BitmapFactory.Options();
     r.inSampleSize = s;
     try (InputStream in = a.getContentResolver().openInputStream(u)) { b = BitmapFactory.decodeStream(in, null, r); }
    } catch (Throwable t) { CrashLog.note(a, "BgPicker.pick", t); }
    final Bitmap got = b;
    a.runOnUiThread(() -> {
     if (got == null) { a.toast(L.t("That image could not be read"), null); return; }
     if (Bg.setPhoto(a, a.db, got)) { a.restyle(); a.refresh(); a.toast(L.t("Background set"), null); }
     else a.toast(L.t("That image could not be used"), null);
    });
   }, "hisab-bg-pick").start();
  }, () -> a.toast(L.t("No image picked"), null));
 }

 /** Glass on or off, and how much of it. Off is the 1.0.63 flat look, which is also what older phones get. */
 static void glass(MainActivity a) {
  Kit.page(a, "Glass", null, null, c -> {
   boolean on = a.db.flag("glassUi", false);
   LinearLayout k = Ui.card(a);
   Privacy.toggle(a, k, "Glass surfaces", "glassUi", false, () -> { Glass.ui = a.db.flag("glassUi", false); a.restyle(); a.refresh(); });
   c.addView(k);
   c.addView(Ui.text(a, "The dock and sheets are real glass: they bend the background behind them and catch a light line along the edge. Off gives the flat surfaces of 1.0.63.", 13, Ui.muted, false), Ui.lpm(-1, -2, 2, 10, 0, 14));
   LinearLayout d = Ui.card(a);
   d.addView(Settings.item(a, "glasses", "Detail", a.db.pref("glassDetail", "Full"), () -> Sheets.pick(a, "Glass detail", java.util.Arrays.asList("Full", "Simple"), null, a.db.pref("glassDetail", "Full").equals("Simple") ? 1 : 0, i -> {
    a.db.setPref("glassDetail", i == 1 ? "Simple" : "Full");
    Glass.setManualSimple(i == 1);
    a.restyle(); a.refresh();
   })));
   c.addView(d);
   c.addView(Ui.text(a, "Simple draws the glass without bending the background, for phones that stutter. Hisab also drops to Simple on its own if a phone cannot keep up.", 13, Ui.muted, false), Ui.lpm(-1, -2, 2, 10, 0, 0));
  });
 }
}
