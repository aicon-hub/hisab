/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.view.animation.*;
import android.widget.*;

/** Theme colours, fonts and small view helpers. Everything is drawn in code. */
final class Ui {
 private Ui() {}
 static float density = 3f;
 static float scale = 1f;
 static int customHex = 0xFFC7F23A;
 static boolean dark;
 static int bg, surface, surface2, ink, muted, line, accent, onAccent, onAccentSub, onAccentFaint, onAccentTrack, accentOnDark, onAccentOnDark, pos, neg, scrim;
 static Typeface body, bodyBold, display, displayBold;

 static final String[] ACCENT_NAMES = {"Lime", "Sky", "Lilac", "Mint", "Rose", "Sand", "Peach", "Teal", "Periwinkle", "Coral", "Aqua", "Lavender", "Butter", "Sage", "Apricot", "Ice", "Black and White", "Wallpaper"};
 static final int[] ACCENTS = {0xFFC7F23A, 0xFF8ACBFF, 0xFFBDA9FF, 0xFF62E3B8, 0xFFFF93B5, 0xFFF0D17C, 0xFFFFC49B, 0xFF6CD4C5, 0xFFA7B6FF, 0xFFFFACAB, 0xFF83E5EE, 0xFFD6B8FF, 0xFFF8E78F, 0xFFB6D3A0, 0xFFF2BC8D, 0xFFC1E4F9, 0, 0};

 /** Text that sits straight on the photo background: the muted grey reads as ghost text in the light theme, so use ink there. */
 static int onBg() { return dark ? muted : ink; }

 static String initial(String name) {
  String n = name == null ? "" : name.trim();
  return n.isEmpty() ? "?" : n.substring(0, n.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT);
 }
 static int dp(float v) { return Math.round(v * density); }

 static int accentFor(Context c, String name) {
  for (int i = 0; i < ACCENT_NAMES.length; i++) if (ACCENT_NAMES[i].equals(name)) {
   if (name.equals("Black and White")) return dark ? 0xFFF2F0EA : 0xFF15161A;
   if (ACCENTS[i] != 0) return ACCENTS[i];
   if (Build.VERSION.SDK_INT >= 31) try { return c.getColor(android.R.color.system_accent1_200); } catch (Exception ignored) {}
   return ACCENTS[0];
  }
  return ACCENTS[0];
 }

 static void theme(Context c, boolean isDark, boolean pureBlack, String accentName, String font) { theme(c, isDark, pureBlack, accentName, font, 1f, customHex); }

 static void theme(Context c, boolean isDark, boolean pureBlack, String accentName, String font, float textScale, int customAccent) { theme(c, isDark, pureBlack, accentName, font, textScale, customAccent, Palettes.DEFAULT, null); }

 static void theme(Context c, boolean isDark, boolean pureBlack, String accentName, String font, float textScale, int customAccent, String palette, int[] overrides) {
  density = c.getResources().getDisplayMetrics().density;
  scale = textScale <= 0 ? 1f : textScale;
  customHex = customAccent;
  dark = isDark;
  accent = accentName.equals("Custom") ? customAccent : accentFor(c, accentName);
  onAccent = onAccentFor(accent);
  onAccentSub = withAlpha(onAccent, 0xCC); onAccentFaint = withAlpha(onAccent, 0x99); onAccentTrack = withAlpha(onAccent, 0x2E);
  accentOnDark = accentOnDarkFor(accent);
  onAccentOnDark = onAccentFor(accentOnDark);
  if (isDark) {
   bg = pureBlack ? 0xFF000000 : 0xFF0D0E11; surface = pureBlack ? 0xFF111214 : 0xFF17181D; surface2 = pureBlack ? 0xFF1B1C20 : 0xFF202229;
   ink = 0xFFF2F0EA; muted = 0xFF8F919A; line = 0xFF282B33; pos = 0xFF4FDDA0; neg = 0xFFFF7B83; scrim = 0xB0000000;
  } else {
   bg = 0xFFF4F0E8; surface = 0xFFFFFFFF; surface2 = 0xFFECE7DC;
   ink = 0xFF15161A; muted = 0xFF625E56; line = 0xFFE3DDCF; pos = 0xFF0E6B44; neg = 0xFFB3202A; scrim = 0x8C101114;
  }
  Palettes.paint(palette, isDark, pureBlack, overrides);
  Typeface inter = load(c, "inter", 400), interB = load(c, "inter", 650), lora = load(c, "lora", 500), loraB = load(c, "lora", 650), pop = load(c, "poppins", 400), popB = load(c, "poppins", 600);
  Typeface sys = Typeface.create("sans-serif", Typeface.NORMAL), sysB = Typeface.create("sans-serif-medium", Typeface.NORMAL);
  switch (font) {
   case "System": body = sys; bodyBold = sysB; display = sysB; displayBold = sysB; break;
   case "Lora": body = lora; bodyBold = loraB; display = loraB; displayBold = loraB; break;
   case "Poppins": body = pop; bodyBold = popB; display = popB; displayBold = popB; break;
   default: body = inter; bodyBold = interB; display = lora; displayBold = loraB;
  }
  if(L.isMl()){ body=Typeface.create("sans-serif",Typeface.NORMAL);bodyBold=Typeface.create("sans-serif",Typeface.BOLD);display=body;displayBold=bodyBold; }
 }

 /** Rough relative luminance, 0..1. */
 static float lum(int color) { return (0.299f * ((color >> 16) & 0xFF) + 0.587f * ((color >> 8) & 0xFF) + 0.114f * (color & 0xFF)) / 255f; }
 /** Readable text on top of the accent: dark ink on light accents, off-white on dark ones (Black and White in light mode, dark custom colours). */
 static int onAccentFor(int accentColor) { return lum(accentColor) > 0.55f ? 0xFF14151A : 0xFFF2F0EA; }
 /** Accent elements sitting on always-dark surfaces (the dock, toasts): a dark accent would vanish there, so swap it for off-white. */
 static int accentOnDarkFor(int accentColor) { return lum(accentColor) <= 0.35f ? 0xFFF2F0EA : accentColor; }
 static int withAlpha(int color, int alpha) { return (color & 0xFFFFFF) | (alpha << 24); }

 private static Typeface load(Context c, String name, int weight) {
  try {
   Typeface.Builder b = new Typeface.Builder(c.getAssets(), "fonts/" + name + ".ttf");
   b.setWeight(weight);
   if (!name.equals("poppins")) b.setFontVariationSettings("'wght' " + weight);
   Typeface t = b.build();
   if (t != null) return t;
  } catch (Exception ignored) {}
  return Typeface.create("sans-serif", Typeface.NORMAL);
 }

 static GradientDrawable shape(int color, float radiusDp) {
  GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radiusDp)); return g;
 }
 static GradientDrawable outline(int fill, int stroke, float radiusDp, float strokeDp) {
  GradientDrawable g = shape(fill, radiusDp); g.setStroke(Math.max(1, dp(strokeDp)), stroke); return g;
 }

 /** Tabular figures, so amounts line up in a column instead of shifting as the digits change. Lora and Inter both carry the feature; Poppins does not and ignores it. */
 static final String NUM = "tnum";
 static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
  TextView t = new TextView(c); t.setText(L.t(s)); t.setTextSize(sp * scale); t.setTextColor(color);
  t.setTypeface(bold ? bodyBold : body); t.setIncludeFontPadding(L.isMl()); t.setFontFeatureSettings(NUM); return t;
 }
 /** For text that is already final (styled spans, model output): same look as text(), but no translation pass. */
 static TextView styled(Context c, CharSequence s, float sp, int color, boolean bold) {
  TextView t = new TextView(c); t.setText(s); t.setTextSize(sp * scale); t.setTextColor(color);
  t.setTypeface(bold ? bodyBold : body); t.setIncludeFontPadding(L.isMl()); t.setFontFeatureSettings(NUM); return t;
 }
 static TextView big(Context c, CharSequence s, float sp, int color) {
  TextView t = new TextView(c); t.setText(L.t(s)); t.setTextSize(sp * scale); t.setTextColor(color);
  t.setTypeface(displayBold); t.setIncludeFontPadding(L.isMl()); t.setFontFeatureSettings(NUM); return t;
 }
 static TextView label(Context c, CharSequence s) {
  TextView t = text(c, s.toString().toUpperCase(java.util.Locale.ROOT), 11, muted, true); t.setLetterSpacing(0.09f); return t;
 }

 static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
 static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

 static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
 static LinearLayout.LayoutParams lpm(int w, int h, float l, float t, float r, float b) {
  LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.setMargins(dp(l), dp(t), dp(r), dp(b)); return p;
 }
 static LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, -2, w); }

 static View space(Context c, float h) { View v = new View(c); v.setLayoutParams(lp(1, dp(h))); return v; }
 static View hspace(Context c, float w) { View v = new View(c); v.setLayoutParams(lp(dp(w), 1)); return v; }
 static View divider(Context c) { View v = new View(c); v.setBackgroundColor(line); v.setLayoutParams(lp(-1, Math.max(1, dp(0.6f)))); return v; }

 /** A switch tinted to the theme accent instead of the platform default teal. */
 /** A switch sitting in a plain row next to its label: tapping anywhere on the row flips it, not only the small switch. A row that already does something when tapped is left alone. */
 private static final View.OnAttachStateChangeListener ROW_TAP = new View.OnAttachStateChangeListener() {
  @Override public void onViewAttachedToWindow(View v) {
   if (!(v.getParent() instanceof LinearLayout)) return; LinearLayout p = (LinearLayout) v.getParent();
   if (p.getOrientation() != LinearLayout.HORIZONTAL || p.isClickable() || p.hasOnClickListeners() || p.getChildCount() < 2) return;
   p.setOnClickListener(x -> ((Switch) v).toggle());
  }
  @Override public void onViewDetachedFromWindow(View v) {}
 };
 static Switch toggle(Context c) {
  Switch s = new Switch(c); s.addOnAttachStateChangeListener(ROW_TAP);
  s.setOnTouchListener((x, e) -> { if (e.getActionMasked() == MotionEvent.ACTION_UP) buzz(x, android.view.HapticFeedbackConstants.CLOCK_TICK); return false; });
  int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
  s.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{accent, dark ? muted : 0xFFFFFFFF}));
  s.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{withAlpha(accent, 0x59), withAlpha(muted, 0x33)}));
  return s;
 }

 static LinearLayout card(Context c) {
  LinearLayout l = col(c); { android.graphics.drawable.Drawable d = card(24); l.setBackground(d); } l.setElevation(dp(5)); l.setPadding(dp(18), dp(16), dp(18), dp(16)); return l;
 }

 static ImageView icon(Context c, String name, float sizeDp, int color) {
  ImageView v = new ImageView(c); v.setImageDrawable(name.equals("google") ? Icons.google() : name.equals("whatsapp") ? Icons.brand(c,name) : new Icons.Draw(name, color)); v.setLayoutParams(lp(dp(sizeDp), dp(sizeDp))); return v;
 }

 /** Circular icon badge. */
 static FrameLayout badge(Context c, String icon, float sizeDp, int fill, int fg) {
  FrameLayout f = new FrameLayout(c); android.graphics.drawable.Drawable d = shape(fill, sizeDp / 2); f.setBackground(d); ImageView i = icon(c, icon, sizeDp * 0.5f, fg); FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(sizeDp * 0.5f), dp(sizeDp * 0.5f), Gravity.CENTER); f.addView(i, p);
  f.setLayoutParams(lp(dp(sizeDp), dp(sizeDp))); return f;
 }

 /** Click handling with a small press scale. */
 /** Whether Hisab adds its own touch feedback. Still follows the phone's touch vibration setting. */
 static boolean haptics = true;
 static android.os.Vibrator vib;
 static void initVib(Context c) { try { vib = (android.os.Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); } catch (Throwable t) { vib = null; } }
 private static void v(View v, long[] pattern, int[] amp, int fallback) {
  if (!haptics) return;
  boolean done = false;
  try {
   if (vib != null && vib.hasVibrator()) {
    android.os.VibrationEffect e = pattern.length == 2 ? android.os.VibrationEffect.createOneShot(pattern[1], android.os.VibrationEffect.DEFAULT_AMPLITUDE) : android.os.VibrationEffect.createWaveform(pattern, -1);
    // Alarm usage so the phone's "touch vibration" switch does not mute it
    vib.vibrate(e, new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
    done = true;
   }
  } catch (Throwable t) { }
  if (!done) { try { if (v != null) v.performHapticFeedback(fallback, android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING); } catch (Throwable t) { } }
 }
 static void buzz(View v, int kind) { v(v, new long[]{0, 30}, null, kind); }
 static void buzzTick(View v) { v(v, new long[]{0, 28}, null, android.view.HapticFeedbackConstants.KEYBOARD_TAP); }
 static void buzzOk(View v) { v(v, new long[]{0, 35, 50, 45}, null, android.view.HapticFeedbackConstants.LONG_PRESS); }
 static void buzzNo(View v) { v(v, new long[]{0, 80, 70, 80}, null, android.view.HapticFeedbackConstants.LONG_PRESS); }
 /** Speaks a tappable tile or row for TalkBack: its own description if it has one, else the text inside it, announced as a button. */
 static final android.view.View.AccessibilityDelegate SPEAK = new android.view.View.AccessibilityDelegate() {
  @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
   super.onInitializeAccessibilityNodeInfo(host, info);
   info.setClassName(android.widget.Button.class.getName()); info.setClickable(true);
   if (host.getContentDescription() == null && (info.getText() == null || info.getText().length() == 0)) { String t = spoken(host); if (!t.isEmpty()) info.setContentDescription(t); }
  }
 };
 /** All visible text inside a view, in reading order, short enough to listen to. */
 static String spoken(View v) {
  StringBuilder b = new StringBuilder(); gather(v, b, 0); String t = b.toString().trim(); return t.length() > 160 ? t.substring(0, 160) : t;
 }
 private static void gather(View v, StringBuilder b, int depth) {
  if (v == null || v.getVisibility() != View.VISIBLE || depth > 6) return;
  if (v instanceof android.widget.TextView) { CharSequence c = ((android.widget.TextView) v).getText(); if (c != null && c.length() > 0) { if (b.length() > 0) b.append(". "); b.append(c); } return; }
  if (v.getContentDescription() != null && depth > 0) { if (b.length() > 0) b.append(". "); b.append(v.getContentDescription()); return; }
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) gather(((ViewGroup) v).getChildAt(i), b, depth + 1);
 }

 /** With animations off a press still has to look pressed, so the tile dims at once, with no animation, and returns when the finger lifts. */
 static final float PRESSED_ALPHA = 0.6f;
 /** How far a pressed tile shrinks. Big enough to feel, small enough that a row of icons does not jump. */
 static final float PRESS_SCALE = 0.94f;
 /** How a press shows when motion is off: a dim, no movement, and the view's own alpha is put back after. */
 static void tap(View v, Runnable r) {
  v.setClickable(true); v.setAccessibilityDelegate(SPEAK); TouchPad.ensure(v);
  v.setOnClickListener(x -> r.run());
  press(v, null);
 }

 /** The same press feel for a view that already has its own click listener: everything under an icon moves when
  *  it is touched, whether or not the tap goes through Ui.tap. */
 static void pressable(View v) { press(v, null); }

 private static void press(final View v, final Runnable extra) {
  final float[] base = {1f};
  v.setOnTouchListener((x, e) -> {
   int a = e.getActionMasked();
   if (a == MotionEvent.ACTION_DOWN) {
    buzzTick(x);
    if (motion(x)) x.animate().scaleX(PRESS_SCALE).scaleY(PRESS_SCALE).setDuration(70).start();
    else { base[0] = x.getAlpha(); x.setAlpha(PRESSED_ALPHA); }   // animations off: a dim, never a shrink
   } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
    if (a == MotionEvent.ACTION_UP) Motion.noteTap(x);
    if (motion(x)) x.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new OvershootInterpolator(2.6f)).start();
    else { x.setAlpha(base[0]); x.setScaleX(1f); x.setScaleY(1f); }
   }
   return false;
  });
 }

 static TextView pill(Context c, String s, boolean selected) {
  TextView t = text(c, s, 13, selected ? onAccent : ink, true);
  t.setPadding(dp(14), dp(9), dp(14), dp(9)); t.setGravity(Gravity.CENTER); t.setMinHeight(dp(44));
  { android.graphics.drawable.Drawable d = (selected ? shape(accent, 20) : outline(0, line, 20, 1)); t.setBackground(d); } return t;
 }

 static TextView button(Context c, String s, boolean primary) {
  TextView t = text(c, s, 15, primary ? (dark ? onAccent : 0xFFFFFFFF) : ink, true);
  t.setGravity(Gravity.CENTER); t.setPadding(dp(20), dp(15), dp(20), dp(15));
  { android.graphics.drawable.Drawable d = (primary ? shape(dark ? accent : ink, 26) : outline(0, line, 26, 1.2f)); t.setBackground(d); } return t;
 }

 static void enter(ViewGroup g) {
  if (!motion(g)) return;
  int n = Math.min(g.getChildCount(), 10);
  for (int i = 0; i < n; i++) {
   View v = g.getChildAt(i); v.setAlpha(0); v.setTranslationY(dp(14));
   v.animate().alpha(1).translationY(0).setStartDelay(i * 28L).setDuration(300).setInterpolator(new DecelerateInterpolator(1.6f)).start();
  }
 }
 /** Set from Settings "Reduce motion". Starts on for low-memory phones when the person never chose. */
 static boolean reduce = false;
 static boolean lowRam(Context c) { try { return ((android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).isLowRamDevice(); } catch (Exception e) { return false; } }
 static boolean reduceFrom(Store db, boolean lowRam) { String v = db.pref("reduceMotion", ""); return v.isEmpty() ? lowRam : v.equals("1"); }
 static boolean motion(View v) {
  if (reduce) return false;
  try { return ValueAnimator.areAnimatorsEnabled(); } catch (Throwable t) { return true; }
 }

 // ----- flat surfaces (the glass look is gone; these are plain shapes) -----

 /** A flat card: solid surface with one hairline border. */
 static android.graphics.drawable.Drawable card(float radiusDp) { return outline(surface, line, radiusDp, 1); }

 /** A flat filled shape: solid colour, no border, no sheen. */
 static android.graphics.drawable.Drawable solid(float radiusDp, int color) { return shape(color, radiusDp); }

 /** A flat capsule for bars and pills. */
 static android.graphics.drawable.Drawable capsule(float radiusDp) { return outline(surface, line, radiusDp, 1); }

 /** Hairline colour for flat shapes. */
 static int edge() { return line; }

 /** Flat capsule fill with a hairline, used by the small custom controls. */
 static void shadeRect(android.graphics.Canvas c, float l, float t, float r, float b, float radius) {
  android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  p.setColor(surface);
  c.drawRoundRect(new android.graphics.RectF(l, t, r, b), radius, radius, p);
  p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(Math.max(1, dp(1))); p.setColor(line);
  c.drawRoundRect(new android.graphics.RectF(l, t, r, b), radius, radius, p);
 }

 /** Page backdrop: the theme background with soft colour washes. Kept: it is the app's palette, not a glass effect. */
 static android.graphics.drawable.Drawable backdrop() { return new Wash(); }

 static final class Wash extends android.graphics.drawable.Drawable {
  private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  @Override public void draw(android.graphics.Canvas c) {
   android.graphics.Rect b = getBounds(); c.drawColor(bg);
   float w = b.width(), h = b.height(); if (w <= 0 || h <= 0) return;
   int accent = Ui.accent, sky = 0xFF7AC0FF, peach = 0xFFFFB38A;
   int aA = dark ? 0x59 : 0x47, aB = dark ? 0x33 : 0x2E, aC = dark ? 0x3A : 0x33;
   float[][] pos = {{0.12f, 0.05f, 0.60f}, {0.95f, 0.28f, 0.48f}, {0.08f, 0.52f, 0.44f}, {0.92f, 0.76f, 0.52f}, {0.45f, 1.0f, 0.42f}};
   int[] cols = {accent, sky, peach, accent, sky};
   int[] al = {aA, aB, aC, aB, aC};
   for (int i = 0; i < pos.length; i++) {
    p.setShader(new android.graphics.RadialGradient(w * pos[i][0], h * pos[i][1], w * pos[i][2], withAlpha(cols[i], al[i]), 0x00000000, android.graphics.Shader.TileMode.CLAMP));
    c.drawRect(b, p);
   }
   p.setShader(null);
  }
  @Override public void setAlpha(int a) { }
  @Override public void setColorFilter(android.graphics.ColorFilter f) { }
  @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
 }

 /** Plain blobs for the small custom controls: solid circles, no shader and no gooey merge. */
 static final class Blobs {
  final float[] x = new float[4], y = new float[4], r = new float[4];
  int n; float k;
  private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  void draw(android.graphics.Canvas c, int w, int h) {
   p.setColor(surface);
   for (int i = 0; i < n && i < 4; i++) if (r[i] > 0f) c.drawCircle(x[i], y[i], r[i], p);
  }
 }
}
