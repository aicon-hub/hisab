/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.io.*;

/** Backgrounds behind the whole app: 22 built-in images plus one photo the user picks from
 *  their own storage. The chosen one is kept as a small pref, the photo is copied into the
 *  app's private storage and sealed with the same phone-held key as the attachments, so it is
 *  never left lying in the clear and never needs a photo-library permission at run time.
 *  A scrim is drawn over the image so text and cards stay readable on any photo. */
final class Bg {
 private Bg() {}

 static final int COUNT = 22;
 static final String DEFAULT = "default", PHOTO = "photo";
 static final String DEFAULT_SLOT = "bg03";

 private static Context ctx;
 private static String id = DEFAULT;
 static Bitmap image;          // the chosen built-in or photo, decoded once
 static int imageFor = -1;     // which id the cached bitmap belongs to
 static Bitmap scene;          // downscaled copy the glass shader samples

 static String id(Store db) { String v = db.pref("bg", DEFAULT); return v == null || v.isEmpty() ? DEFAULT : v; }
 /** The out-of-the-box background is plain: no image at all. A wallpaper is shown only once someone picks one. */
 static String current(Store db) { return id(db); }
 static boolean isPhoto(Store db) { return PHOTO.equals(id(db)); }
 static boolean isDefault(Store db) { return DEFAULT.equals(id(db)); }

 /** English name for a slot, also used as the picker caption. */
 static String name(String slot) {
  int i = index(slot);
  if (i < 0) return "";
  return NAMES[i];
 }
 private static final String[] NAMES = {
  "Lime Eclipse", "Mint Glass", "Deep Ribbon", "Paper Dunes", "Forest Dunes", "Lime Halo",
  "Indigo Dunes", "Blue Glass", "Plum Orbit", "Blue Topo", "Charcoal Ribbon", "Sand Arch",
  "Olive Topo", "Graphite Grid", "Teal Ripple", "Jaali Shade", "Carbon Weave", "Marble Orb",
  "Slate Dunes", "Dune Horizon", "Obsidian Arch", "Sand Ripple"
 };

 static String slot(int index) { return String.format(java.util.Locale.ROOT, "bg%02d", index + 1); }
 static int index(String slot) {
  if (slot == null || !slot.startsWith("bg") || slot.length() != 4) return -1;
  try { int n = Integer.parseInt(slot.substring(2)); return n >= 1 && n <= COUNT ? n - 1 : -1; } catch (Exception e) { return -1; }
 }

 static File photoFile(Context c) { return new File(c.getFilesDir(), "bg-photo.bin"); }

 /** Called once the ledger is open: remembers the context and loads the current choice. */
 static void sync(Context c, Store db) {
  ctx = c.getApplicationContext();
  String want = current(db);
  if (want.equals(id) && image != null) return;
  if (want.equals(id) && !want.equals(DEFAULT)) return;
  id = want;
  image = null; scene = null;
  if (id.equals(DEFAULT)) return;
  try {
   if (id.equals(PHOTO)) {
    File f = photoFile(ctx);
    if (f.isFile() && f.length() > 0) image = BitmapFactory.decodeByteArray(PhotoVault.read(ctx, f), 0, (int) f.length());
   } else {
    image = asset(ctx, id);
   }
  } catch (Throwable t) { CrashLog.note(ctx, "Bg.sync", t); image = null; }
 }

 /** Decodes assets/bg/bgNN.webp, or .png when the WebP has not been dropped in yet. */
 static Bitmap asset(Context c, String slot) {
  for (String ext : new String[]{".webp", ".png"}) {
   try (InputStream in = c.getAssets().open("bg/" + slot + ext)) {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inPreferredConfig = Bitmap.Config.RGB_565;
    Bitmap b = BitmapFactory.decodeStream(in, null, o);
    if (b != null) return b;
   } catch (Throwable ignored) { }
  }
  return null;
 }

 /** Small square-ish thumbnail for the picker grid, decoded at a fraction of the size. */
 static Bitmap thumb(Context c, String slot) {
  for (String ext : new String[]{".webp", ".png"}) {
   try (InputStream in = c.getAssets().open("bg/" + slot + ext)) {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    BitmapFactory.decodeStream(in, null, o);
    int s = 1; while (o.outWidth / (s * 2) >= 220) s *= 2;
    BitmapFactory.Options d = new BitmapFactory.Options();
    d.inSampleSize = s;
    d.inPreferredConfig = Bitmap.Config.RGB_565;
    try (InputStream in2 = c.getAssets().open("bg/" + slot + ext)) { return BitmapFactory.decodeStream(in2, null, d); }
   } catch (Throwable ignored) { }
  }
  return null;
 }

 /** Saves a picked photo: scaled to the phone's screen width, sealed, and remembered as the choice. */
 static boolean setPhoto(Context c, Store db, Bitmap picked) {
  try {
   int w = Math.min(1080, Math.max(720, picked.getWidth()));
   int h = Math.round(picked.getHeight() * (w / (float) picked.getWidth()));
   Bitmap scaled = Bitmap.createScaledBitmap(picked, w, h, true);
   ByteArrayOutputStream o = new ByteArrayOutputStream();
   scaled.compress(Bitmap.CompressFormat.JPEG, 82, o);
   PhotoVault.write(c, photoFile(c), o.toByteArray());
   db.setPref("bg", PHOTO);
   id = ""; sync(c, db);
   return image != null;
  } catch (Throwable t) { CrashLog.note(c, "Bg.setPhoto", t); return false; }
 }

 static void choose(Context c, Store db, String slot) {
  db.setPref("bg", slot);
  id = "";
  sync(c, db);
 }

 static void reset(Context c, Store db) {
  db.setPref("bg", DEFAULT);
  id = "";
  sync(c, db);
 }

 /** Scrim strength over a photo or a built-in image, so ink and cards stay readable. */
 static int scrim(boolean dark) { return dark ? 0xB3080A0D : 0x8CFFFFFF; }

 /** Downscaled copy of what is behind the app, for the glass shader to bend. */
 static Bitmap scene(int w, int h) {
  if (image == null) return null;
  if (scene != null && scene.getWidth() == w && scene.getHeight() == h) return scene;
  try {
   Bitmap s = Bitmap.createScaledBitmap(image, Math.max(1, w), Math.max(1, h), true);
   scene = s;
   return s;
  } catch (Throwable t) { return null; }
 }

 /** Page backdrop: the chosen image (or the theme wash), then the scrim, then the accent glow kept from 1.0.63. */
 static Drawable drawable() {
  return new Back();
 }

 static final class Back extends Drawable {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final Paint wash = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Rect src = new Rect();
  private final RectF dst = new RectF();

  @Override public void draw(Canvas c) {
   Rect b = getBounds();
   c.drawColor(Ui.bg);
   if (b.width() <= 0 || b.height() <= 0) return;
   Bitmap img = image;
   if (img != null) {
    // cover crop
    float sw = img.getWidth(), sh = img.getHeight();
    float scale = Math.max(b.width() / sw, b.height() / sh);
    float dw = sw * scale, dh = sh * scale;
    float left = b.left + (b.width() - dw) / 2f, top = b.top + (b.height() - dh) / 2f;
    dst.set(left, top, left + dw, top + dh);
    src.set(0, 0, img.getWidth(), img.getHeight());
    c.drawBitmap(img, src, dst, p);
    int sc = scrim(Ui.dark);
    int topA = (sc >>> 24);
    wash.setShader(new LinearGradient(0, b.top, 0, b.bottom, Ui.withAlpha(sc & 0xFFFFFF, (int) (topA * 0.55f)), sc, Shader.TileMode.CLAMP));
    c.drawRect(b, wash);
   }
   // the theme's colour glow, so the app still reads as Hisab over a photo. A plain background stays flat.
   if (image == null) return;
   int accent = Ui.accent, sky = 0xFF7AC0FF;
   int aA = (Ui.dark ? 0x3A : 0x2A);
   wash.setShader(new RadialGradient(b.width() * 0.12f, b.height() * 0.05f, b.width() * 0.6f, Ui.withAlpha(accent, aA), 0x00000000, Shader.TileMode.CLAMP));
   c.drawRect(b, wash);
   wash.setShader(new RadialGradient(b.width() * 0.92f, b.height() * 0.76f, b.width() * 0.52f, Ui.withAlpha(sky, aA), 0x00000000, Shader.TileMode.CLAMP));
   c.drawRect(b, wash);
   wash.setShader(null);
  }

  @Override public void setAlpha(int a) { }
  @Override public void setColorFilter(ColorFilter cf) { }
  @Override public int getOpacity() { return PixelFormat.OPAQUE; }
 }
}
