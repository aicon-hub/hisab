/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.*;
import android.os.*;
import android.provider.ContactsContract;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import java.util.function.*;

public class MainActivity extends Activity {
 Store db;
 FrameLayout root, tabHost, layerHost;
 FrameLayout dock; Glass.FrostView dockFrost; View dockCap; final android.graphics.Rect capFrom = new android.graphics.Rect();
 /** Fade over the status bar area, so scrolled section headers do not run into the clock. Sits under the dock and any open page. */
 View topScrim;
 /** Entries ticked in selection mode, in the order they were ticked. Empty means not selecting. */
 final java.util.LinkedHashSet<Long> sel = new java.util.LinkedHashSet<>();
 FrameLayout selBar;
 /** The one-line hint that teaches the long press on plus, while it is showing. */
 View hintStrip;
 /** The plus in the dock, and the ring of four actions it opens on a long press. */
 View dockPlus; FrameLayout quickWheel;
 int ledgerShow = LedgerPage.PAGE; String ledgerKey = ""; int tab = 0, topInset = 0, bottomInset = 0, keyboardInset = 0, ownKb = 0, lastIme = 0;
 int nextRequestCode = 100;
 YearMonth ledgerMonth = YearMonth.now(), insightMonth = YearMonth.now();
 /** What to run once the microphone permission is granted (the mic tap that asked for it). */
 Runnable afterMic;
 String ledgerFilter = "all", ledgerQuery = "", ledgerFrom = "", ledgerTo = ""; int ledgerDay = 0; long ledgerCat = 0, ledgerMin = 0, ledgerMax = 0, ledgerGrp = 0; boolean ledgerCalendar = false; String settingsSection = ""; int reportYear = java.time.Year.now().getValue();
 final List<Layer> layers = new ArrayList<>();
 final Map<Integer, Consumer<Intent>> results = new HashMap<>();
 final Map<Integer, Runnable> cancels = new HashMap<>();
 View toastView; boolean launching; volatile boolean ready; View splashView; long splashAt;

 static final class Layer { float[] morph; FrameLayout holder; FrameLayout panel; Supplier<View> build; boolean sheet; Runnable onClose; View content; Glass.FrostView frost; EntrySheet.S draft; }

 @Override protected void onCreate(Bundle b) {
  super.onCreate(b); in.aicon.hisab.Flavors.install(); CrashLog.install(this);
  db = new Store(this);
  splashAt = android.os.SystemClock.elapsedRealtime();
  splashView = StoreStart.run(this, db, () -> finishCreate(b));
 }

 /** The rest of start-up. Runs only once the ledger is open, so nothing here can reach a closed Store. */
 private void finishCreate(Bundle b) {
  restoreUi(b);
  ready = true; sealPhotosInBackground(); Undo.purgeExpired(this, System.currentTimeMillis()); in.aicon.hisab.platform.Platform.backup().clearCache(this); Ui.haptics = db.flag("haptics", true); Ui.reduce = Ui.reduceFrom(db, Ui.lowRam(this)); Glass.ui = db.flag("glassUi", false); Glass.manualSimple = db.pref("glassDetail", "Full").equals("Simple"); Glass.debug = db.flag("glassDebug", false); Ui.initVib(this);
  if (!db.hasData() && db.pref("sample", "").isEmpty()) { Sample.seed(db); }
  if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
  else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  applyTheme();
  root = new FrameLayout(this);
  setContentView(root);
  /* The failure screen's Restore button comes back through here, once there is a ledger to restore into. */
  if (getIntent().getBooleanExtra("openRestore", false)) { getIntent().removeExtra("openRestore"); root.post(() -> Backup.password(this, false)); }
  root.getViewTreeObserver().addOnPreDrawListener(() -> { frostTick(); return true; });
  root.setOnApplyWindowInsetsListener((v, ins) -> {
   if (Build.VERSION.SDK_INT >= 30) {
    android.graphics.Insets bars = ins.getInsets(WindowInsets.Type.systemBars());
    lastIme = ins.getInsets(WindowInsets.Type.ime()).bottom;
    updateInsets(bars.top, bars.bottom, lastIme);
   } else {
    // On older Android adjustResize shrinks the window above the keyboard.
    updateInsets(ins.getStableInsetTop(), ins.getStableInsetBottom(), 0);
   }
   return ins;
  });
  /* Some phones also shrink the window for the keyboard. When the window height changes, work out again how much of the
     keyboard is left to make room for, so the composer lands on the keyboard instead of floating or jumping up. */
  root.addOnLayoutChangeListener((v, gl, gt, gr, gb, gol, got, gor, gob) -> { if ((gb - gt) != (gob - got)) updateInsets(topInset, bottomInset, lastIme); });
  if (b != null) {
   int[] codes = b.getIntArray("reqCodes"); String[] kinds = b.getStringArray("reqKinds");
   if (codes != null && kinds != null) for (int i = 0; i < codes.length && i < kinds.length; i++) pendingKind.put(codes[i], kinds[i]);
  }
  if (getIntent().getBooleanExtra("profileFade", false)) {
   getIntent().removeExtra("profileFade");
   if (Ui.motion(root)) { root.setAlpha(0f); root.setScaleX(1.04f); root.setScaleY(1.04f); root.post(() -> root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(360).setInterpolator(new DecelerateInterpolator(2f)).start()); }
  }
  launching = b == null && Ui.motion(root) && !getIntent().getBooleanExtra("noLaunch", false);
  long t0 = System.currentTimeMillis(); build(); db.setPref("startScreenMs", "" + (System.currentTimeMillis() - t0));
  if (launching) showLaunch(); else splashView = null;
  StoreStart.remember(this);
  LauncherIcons.apply(this); UpiNotif.syncGate(this, db);
  Reminders.schedule(this, db);
  AutoRemind.schedule(this, db);
  Diary.monthlyCheck(this, db, java.time.LocalDate.now());
  QuickAddNotif.apply(this, db);
  db.normalisePhones();
  BankSms.autoCatchUp(this);
  if (b != null) pendingDraft = b.getString("uiEntryDraft");
  Trash.purge(this); if (Lock.enabled(db) && !Lock.unlocked) showLock();
  root.post(this::openPendingDraft);
  Onboard.maybeShow(this);
  handleQuick(getIntent());
 }

 /** Launcher shortcuts and the quick-settings tile land here. */
 void handleQuick(Intent i) {
  if (i == null) return;
  final String quick = i.getStringExtra("quick");
  if (quick == null) return;
  root.post(() -> { if (lockLayer == null && !launching) openEntry(quick, null); else root.postDelayed(() -> { if (lockLayer == null) openEntry(quick, null); }, 1000); });
 }

 @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); if (ready) handleQuick(i); }

 FrameLayout lockLayer;
 /** What each pending request was for, so a photo he picked can still be used if Android rebuilt the app while the
  * picker was in front. Without it the result arrives at a fresh activity that has no callback and the photo is lost. */
 final java.util.Map<Integer, String> pendingKind = new java.util.HashMap<>();
 /** Set when he leaves the app and comes back, so the lock goes up again; our own pickers do not count. */
 private boolean lockOnReturn;
 /** How many activities this app has sent him to. While one is open, leaving Hisab is not him walking away from it. */
 int awayDepth;
 /** A half-typed entry the system took away with the activity, kept until the PIN is open. Never saved on its own. */
 String pendingDraft;

 /** Opens the entry the system interrupted, once the ledger is unlocked. Without a PIN it opens straight away. */
 void openPendingDraft() {
  if (pendingDraft == null || db == null || root == null) return;
  if (Lock.enabled(db) && !Lock.unlocked) return;
  String d = pendingDraft; pendingDraft = null;
  EntrySheet.resume(this, d);
 }

 /** Full-screen PIN gate. Nothing behind it can be reached until unlocked. */
 void showLock() {
  if (lockLayer != null) return;
  lockLayer = new FrameLayout(this); lockLayer.setBackgroundColor(Ui.bg); lockLayer.setElevation(Ui.dp(96)); lockLayer.setTag("lockLayer");
  LinearLayout col = Ui.col(this); col.setGravity(Gravity.CENTER_HORIZONTAL); col.setPadding(Ui.dp(26), 0, Ui.dp(26), Ui.dp(22));

  /* The wordmark, the mark, one instruction, the pad, then the quieter ways in. The pad keeps one fixed place, so a
     wrong PIN changes the line under the dots and never moves the keys under his thumb. */
  col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));
  TextView brand = Ui.big(this, "Hisab", 21, Ui.ink); brand.setTag("lockBrand"); brand.setGravity(Gravity.CENTER); col.addView(brand, new LinearLayout.LayoutParams(-1, -2));
  LinearLayout badgeRow = Ui.row(this); badgeRow.setGravity(Gravity.CENTER);
  badgeRow.addView(Ui.badge(this, "lock", 62, Ui.surface2, Ui.ink), Ui.lpm(Ui.dp(62), Ui.dp(62), 0, 16, 0, 0));
  col.addView(badgeRow, new LinearLayout.LayoutParams(-1, Ui.dp(78)));
  TextView h = Ui.big(this, "Hisab is locked", 22, Ui.ink); h.setTag("lockTitle"); h.setGravity(Gravity.CENTER); h.setPadding(0, Ui.dp(14), 0, Ui.dp(3)); col.addView(h, new LinearLayout.LayoutParams(-1, -2));
  TextView sub = Ui.text(this, "Enter your PIN to open your ledger", 13.5f, Ui.muted, false); sub.setTag("lockSub"); sub.setGravity(Gravity.CENTER); col.addView(sub, new LinearLayout.LayoutParams(-1, -2));

  PinPad pad = new PinPad(this, (pin, done) -> Lock.verifyAsync(db, pin, ok -> {
   if (!ok) { done.accept(false); return; }
   Lock.rememberLength(db, pin);
   Lock.unlocked = true; Ui.buzzOk(root); root.removeView(lockLayer); lockLayer = null; refresh(); openPendingDraft(); done.accept(true);
  }), true);
  pad.fixed = Lock.length(db); pad.refreshDots();
  col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 0.5f));
  col.addView(pad.view, Ui.lpm(PinPad.width(this), -2, 0, 0, 0, 0));

  /* The fingerprint is a control he taps, not something that fires at him half a second after the screen appears. */
  if (Build.VERSION.SDK_INT >= 28 && Lock.bio(db) && Bio.available(this)) {
   TextView finger = Ui.button(this, "Unlock with fingerprint", false); finger.setTag("lockBio");
   Ui.tap(finger, () -> Bio.unlock(this, () -> { if (lockLayer != null) { Lock.unlocked = true; root.removeView(lockLayer); lockLayer = null; refresh(); openPendingDraft(); } }));
   col.addView(finger, Ui.lpm(-1, -2, 0, 6, 0, 0));
  }

  if (!Lock.hint(db).isEmpty()) {
   TextView hv = Ui.text(this, "Show my PIN hint", 13.5f, Ui.muted, true); hv.setGravity(Gravity.CENTER); hv.setPadding(0, Ui.dp(14), 0, Ui.dp(2)); hv.setTag("pinHint");
   Ui.tap(hv, () -> hv.setText(L.t("Hint: ") + Lock.hint(db)));
   col.addView(hv, new LinearLayout.LayoutParams(-1, -2));
  }
  if (Lock.phoneLockSet(this)) {
   TextView fg = Ui.text(this, "Forgot PIN? Use your phone lock", 13.5f, Ui.muted, true); fg.setGravity(Gravity.CENTER); fg.setPadding(0, Ui.dp(14), 0, Ui.dp(6)); fg.setTag("forgotPin");
   Ui.tap(fg, () -> Sheets.confirm(this, "Open with your phone lock?", "Android will ask for your phone's PIN, pattern, password or fingerprint. If it is right, Hisab's app lock is turned off and all your entries stay. Then set a new PIN in Settings.", "Continue", () -> {
    android.content.Intent ci = Lock.phoneLockIntent(this); if (ci == null) { toast("This phone has no screen lock set", null); return; }
    request(ci, d -> { Lock.clear(db); if (lockLayer != null) { root.removeView(lockLayer); lockLayer = null; } refresh(); toast("App lock is off. Set a new PIN in Settings.", null); }, () -> toast("Phone lock was not confirmed. Hisab stays locked.", null));
   }));
   col.addView(fg, new LinearLayout.LayoutParams(-1, -2));
  }
  col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));
  lockLayer.addView(col, new FrameLayout.LayoutParams(-1, -1));
  root.addView(lockLayer, new FrameLayout.LayoutParams(-1, -1));
 }

 float textScale() { String s = db.pref("textScale", "Standard"); return s.equals("Compact") ? 0.9f : s.equals("Large") ? 1.14f : 1f; }
 static int parseHex(String s) { try { return (int) (Long.parseLong(s.replace("#", ""), 16) & 0xFFFFFF) | 0xFF000000; } catch (Exception e) { return 0xFFC7F23A; } }
 static String hexOf(int color) { return String.format(java.util.Locale.US, "#%06X", color & 0xFFFFFF); }

 void applyTheme() {
  L.language = db.pref("language", "English");
  Glass.manualSimple = db.pref("glassDetail", "Full").equals("Simple"); Glass.debug = db.flag("glassDebug", false);
  Privacy.apply(this);
  Fmt.currency(db.pref("currency", "INR")); Fmt.grouping = db.pref("grouping", "Indian"); Fmt.dateStyle = db.pref("dateStyle", "DMY");
  String mode = db.pref("appearance", "Light"); // the app opens light: dark is a choice
  boolean sysDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
  boolean dark = mode.equals("Dark") || (mode.equals("System") && sysDark);
  Ui.theme(this, dark, db.flag("pureBlack", false), db.pref("accent", "Lime"), db.pref("font", "Inter"), textScale(), parseHex(db.pref("accentHex", "")), db.pref("palette", Palettes.DEFAULT), Palettes.overrides(db, db.pref("palette", Palettes.DEFAULT), dark));
  Bg.sync(this, db);
  if(root!=null)LauncherIcons.apply(this);
  StoreStart.remember(this);
  Window w = getWindow(); w.getDecorView().setBackgroundColor(Ui.bg);
  int flags = w.getDecorView().getSystemUiVisibility();
  w.getDecorView().setSystemUiVisibility(dark ? flags & ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 16) : flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 16);
 }

 /** Update geometry in place. Never replace a focused field when the IME opens. */
 void updateInsets(int top, int bottom, int ime) {
  int dt = top - topInset, dbottom = bottom - bottomInset, wasKb = keyboardInset;
  topInset = top; bottomInset = bottom; keyboardInset = Math.max(0, ime - bottom);
  if (tabHost == null || layerHost == null) return;
  if (tabHost.getChildCount() > 0) {
   View page = tabHost.getChildAt(0);
   if (page instanceof ScrollView && ((ScrollView) page).getChildCount() > 0) {
    View col = ((ScrollView) page).getChildAt(0);
    col.setPadding(col.getPaddingLeft(), col.getPaddingTop() + dt, col.getPaddingRight(), col.getPaddingBottom() + dbottom);
   }
  }
  if (topScrim != null) { FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) topScrim.getLayoutParams(); sp.height = topInset; topScrim.setLayoutParams(sp); }
  if (dock != null) {
   FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) dock.getLayoutParams();
   lp.bottomMargin = Ui.dp(14) + bottomInset; dock.setLayoutParams(lp);
  }
  FrameLayout.LayoutParams hp = (FrameLayout.LayoutParams) layerHost.getLayoutParams();
  int kbm = Math.max(keyboardInset, Math.max(0, ownKb - bottomInset));
  /* If the window itself was already shortened for the keyboard, only the part that is left over is applied here. */
  if (Build.VERSION.SDK_INT >= 30 && root != null && root.getHeight() > 0) {
   int full = 0;
   try { full = getWindowManager().getCurrentWindowMetrics().getBounds().height(); } catch (Throwable ignored) { }
   if (full > 0) kbm = Math.max(0, kbm - Math.max(0, full - root.getHeight()));
  }
  hp.bottomMargin = kbm; layerHost.setLayoutParams(hp);
  FrameLayout.LayoutParams tp = (FrameLayout.LayoutParams) tabHost.getLayoutParams(); tp.bottomMargin = Math.max(0, ownKb); tabHost.setLayoutParams(tp);
  for (Layer l : layers) { l.panel.setPadding(0, l.sheet ? 0 : topInset, 0, bottomInset); if (l.sheet) { FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) l.panel.getLayoutParams(); if (sp.topMargin != topInset) { sp.topMargin = topInset; l.panel.setLayoutParams(sp); } } }
  /* The keyboard can interrupt a page's open animation and leave the page squashed and shifted, which on the chat page
     puts the composer at the top of the screen. When the keyboard opens, put the page in front back to its resting place. */
  if (wasKb == 0 && keyboardInset > 0 && !layers.isEmpty()) {
   View pn = layers.get(layers.size() - 1).panel;
   if (pn.getScaleX() != 1f || pn.getScaleY() != 1f || pn.getTranslationX() != 0f || pn.getTranslationY() != 0f || pn.getAlpha() != 1f) {
    pn.animate().cancel(); pn.setScaleX(1f); pn.setScaleY(1f); pn.setTranslationX(0f); pn.setTranslationY(0f); pn.setAlpha(1f); pn.setClipToOutline(false);
   }
  }
 }

 /** Full rebuild only for an explicit theme change. */
 void build() {
  List<Layer> keep = new ArrayList<>(layers);
  root.removeAllViews(); root.setBackground(Glass.backdrop());
  /* The old root took its hint strip and any open ring with it; the new one gets its own below. */
  hintStrip = null; quickWheel = null;
  tabHost = new FrameLayout(this); root.addView(tabHost, new FrameLayout.LayoutParams(-1, -1));
  /* The dock floats over the page, so the page's viewport ends where the dock begins: content scrolls up to that
     edge instead of sliding underneath it, and nothing is ever bisected by the bar. */
  tabHost.setClipToPadding(true);
  tabHost.setPadding(0, 0, 0, Ui.dp(96) + bottomInset);
  topScrim = new View(this); topScrim.setTag("topScrim"); topScrim.setClickable(false); topScrim.setFocusable(false); topScrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  topScrim.setBackground(topFade()); topScrim.setAlpha(0f);
  root.addView(topScrim, new FrameLayout.LayoutParams(-1, topInset));
  buildDock();
  selBar = new FrameLayout(this); selBar.setTag("selBar"); selBar.setVisibility(View.GONE);
  selBar.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
  FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  slp.bottomMargin = Ui.dp(14) + bottomInset;
  root.addView(selBar, slp);
  layerHost = new FrameLayout(this); layerHost.setElevation(Ui.dp(24)); root.addView(layerHost, new FrameLayout.LayoutParams(-1, -1));
  for (Layer l : keep) {
   ViewParent parent = l.holder.getParent();
   if (parent instanceof ViewGroup) ((ViewGroup) parent).removeView(l.holder);
   layerHost.addView(l.holder);
  }
  updateInsets(topInset, bottomInset, keyboardInset + bottomInset);
  showTab(tab, false);
  if (!sel.isEmpty()) syncSel();
  Hints.showPlus(this);
 }

 /** Encrypts photos saved by older builds. Runs once per start on a phone and does nothing when all are sealed. */
 private void sealPhotosInBackground() {
  if (!Sql.PHONE) return;
  final Store s = db; new Thread(() -> PhotoVault.sealAll(s), "hisab-seal-photos").start();
 }

 /** The theme background fading out downwards. Over a photo it is a soft wash rather than a flat bar, because the backdrop behind it is an image. */
 private android.graphics.drawable.Drawable topFade() {
  return new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Ui.bg, Ui.withAlpha(Ui.bg, 0)});
 }

 /** Shows the status bar fade only once the page has scrolled, so a page at rest keeps its clean top edge. */
 void bindTopScrim(View page) {
  if (topScrim == null) return;
  if (!(page instanceof ScrollView)) { topScrim.setAlpha(0f); return; }
  final ScrollView s = (ScrollView) page;
  s.setOnScrollChangeListener((vv, x, y, ox, oy) -> scrimAlpha(y));
  scrimAlpha(s.getScrollY());
 }
 void scrimAlpha(int y) {
  if (topScrim == null) return;
  topScrim.setAlpha(Math.max(0f, Math.min(1f, y / (float) Ui.dp(10))));
 }

 /** Space a scroll screen leaves at its bottom so nothing hides under the dock (added to the bottom inset): dock height plus its margin plus a gap, never under 150 dp. */
 int dockClearance() {
  int h = dock == null ? 0 : Math.max(dock.getMeasuredHeight(), dock.getHeight());
  int clear = Math.max(Ui.dp(150), h + Ui.dp(38));
  /* The first-run hint is a row in the page, so the page has to end below it as well as below the dock: the clearance
     follows the strip's own height instead of a fixed number, and nothing can slide under the dock. */
  if (hintStrip != null) { int sh = Math.max(hintStrip.getMeasuredHeight(), hintStrip.getHeight()); clear += (sh > 0 ? sh : Ui.dp(46)) + Ui.dp(16); }
  /* The selection bar takes the dock's place and is taller than it, so a page leaves room for whichever is there. */
  return selecting() ? Math.max(clear, Ui.dp(210)) : clear;
 }

 private long lastFrost;
 /** Refresh the dock's frost snapshot at most 20 times a second, hooked to the draw clock so scrolling, typing and page changes all keep it live. */
 void frostTick() {
  long now = android.os.SystemClock.uptimeMillis();
  if (now - lastFrost < 50) return;
  lastFrost = now;
  try { pageTick(); } catch (Throwable t) { Glass.pageSnap = null; Glass.pageSnapBlur = null; Glass.noteSampleFail("snapshot", t); }
  if (dockFrost == null) return;
  try { frostDock(); } catch (Throwable t) { dropDockFrost(); }
 }

 /** Shared snapshot of the visible page that every glass panel samples and bends. Refreshed on the draw clock; failures drop back to flat glass shading. */
 void pageTick() {
  if (!Glass.samplingOn() || tabHost == null || tabHost.getWidth() <= 0 || tabHost.getHeight() <= 0) return;
  long t0 = android.os.SystemClock.uptimeMillis();
  int[] tl = new int[2]; tabHost.getLocationOnScreen(tl);
  Glass.pageOx = tl[0]; Glass.pageOy = tl[1];
  Glass.pageSnap = Frost.snapshot(tabHost, new android.graphics.Rect(0, 0, tabHost.getWidth(), tabHost.getHeight()), Glass.pageDown, Glass.snapBuf);
  Glass.snapBuf = Glass.pageSnap;
  if (Glass.pageSnap == null) { Glass.pageSnapBlur = null; Glass.noteSampleFail("snapshot-null", null); return; }
  int w = Glass.pageSnap.getWidth(), h = Glass.pageSnap.getHeight();
  if (Glass.blurBuf == null || Glass.blurBuf.getWidth() != w || Glass.blurBuf.getHeight() != h) Glass.blurBuf = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
  if (Glass.pxBuf == null || Glass.pxBuf.length != w * h) Glass.pxBuf = new int[w * h];
  Glass.pageSnap.getPixels(Glass.pxBuf, 0, w, 0, 0, w, h);
  boolean changed = Glass.shouldRepaint(Glass.snapSum(Glass.pageSnap));
  if (changed || Glass.blurBuf == null) { Frost.stackBlur(Glass.pxBuf, w, h, 6); Glass.blurBuf.setPixels(Glass.pxBuf, 0, w, 0, 0, w, h); }
  Glass.pageSnapBlur = Glass.blurBuf;
  Glass.snapAt = t0; Glass.lastTickMs = (int) (android.os.SystemClock.uptimeMillis() - t0);
  Glass.noteSampleOk();
  if (changed) {
   Glass.refreshTracked();
   android.view.View d = root == null ? null : root.findViewWithTag("glassDiag");
   if (d instanceof android.widget.TextView) ((android.widget.TextView) d).setText(Glass.debugLine());
  }
 }

 /** Frost failed on this phone: swap the glass dock for the plain pill and stop the draw-clock ticks. */
 void dropDockFrost() {
  if (dock == null) return;
  if (dockFrost != null) dock.removeView(dockFrost);
  dockFrost = null;
  dock.setBackground(Ui.outline(Ui.dark ? Ui.surface2 : Ui.ink, Ui.dark ? Ui.line : Ui.ink, 34, 1));
  dock.setClipToOutline(false);
 }

 /** Snapshot the part of the current page that sits under the dock and hand it to the frost view. */
 void frostDock() {
  if (dockFrost == null || dock == null || tabHost == null) return;
  if (dock.getWidth() <= 0 || dock.getHeight() <= 0 || tabHost.getWidth() <= 0) return;
  int[] dl = new int[2], cl = new int[2];
  dock.getLocationOnScreen(dl); tabHost.getLocationOnScreen(cl);
  android.graphics.Rect behind = new android.graphics.Rect(dl[0] - cl[0], dl[1] - cl[1], dl[0] - cl[0] + dock.getWidth(), dl[1] - cl[1] + dock.getHeight());
  dockFrost.setSnapshot(Frost.snapshot(tabHost, behind, 4));
 }

 /** Snapshot what a frost sheet floats over: the topmost page or layer below it. */
 void captureSheet(Layer l) {
  if (l.frost == null || l.panel.getWidth() <= 0 || l.panel.getHeight() <= 0) return;
  try { captureSheetUnsafe(l); } catch (Throwable t) { dropSheetFrost(l); }
 }

 void captureSheetUnsafe(Layer l) {
  View src = tabHost;
  for (Layer o : layers) if (o != l && o.panel != null) src = o.panel;
  if (src == null || src.getWidth() <= 0) return;
  int[] pl = new int[2], cl = new int[2];
  l.panel.getLocationOnScreen(pl); src.getLocationOnScreen(cl);
  android.graphics.Rect behind = new android.graphics.Rect(pl[0] - cl[0], pl[1] - cl[1], pl[0] - cl[0] + l.panel.getWidth(), pl[1] - cl[1] + l.panel.getHeight());
  l.frost.setSnapshot(Frost.snapshot(src, behind, 4));
 }

 /** Frost failed for this sheet: restore the flat rounded panel and drop the frost view. */
 void dropSheetFrost(Layer l) {
  if (l.frost != null) l.panel.removeView(l.frost);
  l.frost = null;
  l.panel.setBackground(topRounded(Ui.surface, 30));
 }

 void buildDock() {
  FrameLayout frame = Glass.frostHost(this);
  int ft = Glass.ui ? Frost.tier(this) : Frost.TIER_OFF;
  Glass.FrostView frost = null;
  if (ft != Frost.TIER_OFF) {
   frost = new Glass.FrostView(this, ft, 34, false, false);
   frame.addView(frost, new FrameLayout.LayoutParams(-1, -1));
   frame.setOutlineProvider(new android.view.ViewOutlineProvider() { @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.dp(34)); } });
   frame.setClipToOutline(true);
  } else {
   frame.setBackground(Ui.outline(Ui.dark ? Ui.surface2 : Ui.surface, Ui.line, 34, 1)); // no glass: the bar follows the theme instead of going near-black on a light screen
  }
  View cap = new View(this);
  cap.setBackground(Glass.ui ? Glass.tinted(24, Ui.accentOnDark, true) : Ui.shape(Ui.accentOnDark, 24));
  // not tracked for page sampling: the capsule floats on the frost dock, outside the page snapshot, so sampling would clamp to the snapshot edge and streak

  cap.setTag(capFrom.isEmpty() ? "dockCap" : "dockCapHold");
  frame.addView(cap, new FrameLayout.LayoutParams(1, 1));
  dockCap = cap;
  LinearLayout row = Ui.row(this); row.setGravity(Gravity.CENTER);
  row.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
  String[] icons = {"home", "ledger", "plus", "chart", "people"}, names = {"Home", "Ledger", "", "Insights", "People"};
  int idle = Glass.ui && !Ui.dark ? 0xB3FFFFFF : Ui.muted; // the pale icons are for the dark glass bar; a flat bar takes the theme tone
  for (int i = 0; i < 5; i++) {
   final int idx = i;
   if (i == 2) {
    FrameLayout plus = Ui.badge(this, "plus", 52, Ui.accentOnDark, Ui.onAccentOnDark); LinearLayout.LayoutParams p = Ui.lpm(Ui.dp(52), Ui.dp(52), 6, 0, 6, 0); row.addView(plus, p);
    Ui.tap(plus, () -> openEntry(Store.KINDS[0], null));
    /* Tap adds an entry. The long press is the four ways that are not typing, and the hint says so once. */
    dockPlus = plus;
    plus.setOnLongClickListener(v -> { Ui.buzzTick(v); QuickActions.open(this); return true; });
    plus.setContentDescription(L.t("Add entry")); continue;
   }
   LinearLayout item = Ui.row(this); item.setGravity(Gravity.CENTER); boolean on = tab == i;
   item.setPadding(Ui.dp(on ? 14 : 12), Ui.dp(12), Ui.dp(on ? 16 : 12), Ui.dp(12));
   if (on) item.setTag("dockOn");
   item.addView(Ui.icon(this, icons[i], 22, on ? Ui.onAccentOnDark : idle));
   if (on) { TextView t = Ui.text(this, names[i], 13, Ui.onAccentOnDark, true); t.setPadding(Ui.dp(7), 0, 0, 0); item.addView(t); }
   item.setContentDescription(L.t(names[i]));
   Ui.tap(item, () -> { if (tab != idx) showTab(idx, true); });
   row.addView(item, Ui.lp(-2, -2));
  }
  frame.addView(row, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
  frame.setElevation(Ui.dp(10));
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); lp.bottomMargin = Ui.dp(14) + bottomInset;
  root.addView(frame, lp);
  dock = frame; dockFrost = frost;
  if (layerHost != null) layerHost.bringToFront();
  if (frost != null) frame.post(this::frostDock);
  frame.post(() -> slideDockCap(frame));
  root.post(() -> { try { pageTick(); } catch (Throwable t) { Glass.pageSnap = null; Glass.pageSnapBlur = null; } });
 }

 /** Slides the dock's selection capsule from its previous on-screen spot to the new active tab. Without a previous spot the layout pass places it directly. */
 void slideDockCap(final FrameLayout frame) {
  final View cap = dockCap; if (cap == null) return;
  if (capFrom.isEmpty()) {
   if ("dockCapHold".equals(cap.getTag())) { cap.setTag("dockCap"); frame.requestLayout(); }
   return;
  }
  int[] fl = new int[2]; frame.getLocationOnScreen(fl);
  final android.graphics.Rect from = new android.graphics.Rect(capFrom); from.offset(-fl[0], -fl[1]); capFrom.setEmpty();
  final android.graphics.Rect to = Glass.capTarget(frame);
  if (to == null) { cap.setTag("dockCap"); frame.requestLayout(); return; }
  cap.layout(from.left, from.top, from.right, from.bottom);
  android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
  a.setDuration(280); a.setInterpolator(new OvershootInterpolator(1.3f));
  a.addUpdateListener(x -> {
   float f = (Float) x.getAnimatedValue();
   cap.layout(from.left + (int) ((to.left - from.left) * f), from.top + (int) ((to.top - from.top) * f),
    from.right + (int) ((to.right - from.right) * f), from.bottom + (int) ((to.bottom - from.bottom) * f));
  });
  a.addListener(new android.animation.AnimatorListenerAdapter() {
   @Override public void onAnimationEnd(android.animation.Animator anim) { cap.setTag("dockCap"); frame.requestLayout(); }
  });
  a.start();
 }

 void showTab(int i, boolean animate) {
  boolean change = tab != i;
  /* Ticked entries belong to the page they were ticked on. Another tab starts clean. */
  if (change && !sel.isEmpty()) { sel.clear(); if (selBar != null) { selBar.removeAllViews(); selBar.setVisibility(View.GONE); } }
  if (change && animate && dock != null && dockCap != null && Ui.motion(root)) {
   FrameLayout.LayoutParams cp = (FrameLayout.LayoutParams) dockCap.getLayoutParams();
   if (cp.width > 0) {
    int[] dl = new int[2]; dock.getLocationOnScreen(dl);
    capFrom.set(cp.leftMargin + dl[0], cp.topMargin + dl[1], cp.leftMargin + dl[0] + cp.width, cp.topMargin + dl[1] + cp.height);
   }
  }
  tab = i;
  tabHost.removeAllViews();
  View v;
  switch (i) { case 1: v = LedgerPage.build(this); break; case 3: v = InsightsPage.build(this); break; case 4: v = PeoplePage.build(this); break; default: v = HomePage.build(this); }
  tabHost.addView(v, new FrameLayout.LayoutParams(-1, -1));
  bindTopScrim(v);
  if (animate && change && Ui.motion(root)) { v.setAlpha(0); v.setTranslationY(Ui.dp(10)); v.animate().alpha(1).translationY(0).setDuration(220).setInterpolator(new DecelerateInterpolator(2f)).start(); Motion.stagger(v, 40); }

  root.removeView(dock); buildDock();
 }

 /** One rebuild after a look change (theme, accent, font, pure black, date style): colours, tab, dock and open screens, each built once. */
 void restyle() { applyTheme(); build(); refreshLayers(); recolourLayers(); }

 /** Open screens keep the colours they were opened with, so a look change must repaint their panel and scrim too. */
 void recolourLayers() {
  for (Layer l : layers) {
   l.panel.setBackground(l.sheet ? (l.frost != null ? null : topRounded(Ui.surface, 30)) : Glass.backdrop());
   if (l.holder.getChildCount() > 0) l.holder.getChildAt(0).setBackgroundColor(Ui.scrim);
  }
 }

 /** Puts a rebuilt page back at its old scroll position before its first frame is drawn, so it never shows one frame at the top. */
 static void keepScroll(View v, int y) {
  if (!(v instanceof ScrollView) || y <= 0) return;
  v.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
   @Override public boolean onPreDraw() { v.getViewTreeObserver().removeOnPreDrawListener(this); v.scrollTo(0, y); return false; }
  });
 }

 /** Rebuild the visible tab and any open layers after data changes. */
 void refresh() {
  int sy = 0; View cur = tabHost.getChildCount() > 0 ? tabHost.getChildAt(0) : null; if (cur instanceof ScrollView) sy = cur.getScrollY();
  tabHost.removeAllViews(); View v;
  switch (tab) { case 1: v = LedgerPage.build(this); break; case 3: v = InsightsPage.build(this); break; case 4: v = PeoplePage.build(this); break; default: v = HomePage.build(this); }
  tabHost.addView(v, new FrameLayout.LayoutParams(-1, -1)); keepScroll(v, sy);
  bindTopScrim(v);
  refreshLayers();
 }

 /** Rebuild the content of every open layer, in place. */
 void refreshLayers() {
  for (Layer l : new ArrayList<>(layers)) if (l.build != null && l.content != null) {
   int ly = l.content instanceof ScrollView ? l.content.getScrollY() : 0; View n = l.build.get(); int idx = l.panel.indexOfChild(l.content); l.panel.removeView(l.content); l.panel.addView(n, idx, l.sheet ? new FrameLayout.LayoutParams(-1, -2) : new FrameLayout.LayoutParams(-1, -1)); l.content = n; keepScroll(n, ly); if (l.frost != null) l.panel.post(() -> captureSheet(l));
  }
 }

 Layer open(Supplier<View> build, boolean sheet) {
  Layer l = new Layer(); l.build = build; l.sheet = sheet;
  l.holder = new FrameLayout(this); l.holder.setClickable(true);
  View scrim = new View(this); scrim.setBackgroundColor(Ui.scrim); scrim.setContentDescription(L.t("Close")); l.holder.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
  l.panel = Glass.frostHost(this);
  FrameLayout.LayoutParams pp;
  if (sheet) { pp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); pp.topMargin = topInset;
   int ft = Glass.ui ? Frost.tier(this) : Frost.TIER_OFF;
   if (ft != Frost.TIER_OFF) { l.frost = new Glass.FrostView(this, ft, 30, true, true); l.panel.addView(l.frost, new FrameLayout.LayoutParams(-1, -1)); l.panel.post(() -> captureSheet(l)); }
   else l.panel.setBackground(topRounded(Ui.surface, 30));
   scrim.setOnClickListener(x -> close(l)); l.panel.setClickable(true); l.panel.setPadding(0, 0, 0, bottomInset); }
  else { pp = new FrameLayout.LayoutParams(-1, -1); l.panel.setBackground(Glass.backdrop()); l.panel.setPadding(0, topInset, 0, bottomInset); scrim.setVisibility(View.GONE); }
  l.holder.addView(l.panel, pp);
  l.content = build.get(); l.panel.addView(l.content, sheet ? new FrameLayout.LayoutParams(-1, -2) : new FrameLayout.LayoutParams(-1, -1));
  layerHost.addView(l.holder); layers.add(l);
  if (motionOn()) {
   if (sheet) { scrim.setAlpha(0); scrim.animate().alpha(1).setDuration(200).start(); l.panel.setTranslationY(Ui.dp(500)); l.panel.animate().translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator(2f)).start(); }
   else if (Motion.fresh()) { final View pn = l.panel, ct = l.content; pn.setAlpha(0f); pn.post(() -> { l.morph = Motion.morphIn(pn, layerHost.getWidth(), layerHost.getHeight(), null); Motion.stagger(ct, 120); }); }
   else { l.panel.setTranslationX(Ui.dp(120)); l.panel.setAlpha(0); l.panel.animate().translationX(0).alpha(1).setDuration(260).setInterpolator(new DecelerateInterpolator(2f)).start(); Motion.stagger(l.content, 60); }
  }
  return l;
 }
 static GradientDrawable_ topRounded(int color, float r) { GradientDrawable_ g = new GradientDrawable_(); g.setColor(color); float x = Ui.dp(r); g.setCornerRadii(new float[]{x, x, x, x, 0, 0, 0, 0}); return g; }
 static final class GradientDrawable_ extends android.graphics.drawable.GradientDrawable {}

 void close(Layer l) {
  if (!layers.remove(l)) return;
  Runnable end = () -> { layerHost.removeView(l.holder); if (l.onClose != null) l.onClose.run(); };
  if (motionOn() && !l.sheet && l.morph != null) Motion.morphOut(l.panel, layerHost.getWidth(), layerHost.getHeight(), l.morph, end);
  else if (motionOn()) { l.holder.setAlpha(1); l.panel.animate().translationY(l.sheet ? Ui.dp(500) : 0).translationX(l.sheet ? 0 : Ui.dp(120)).alpha(l.sheet ? 1 : 0).setDuration(200).withEndAction(end).start(); l.holder.animate().alpha(0).setDuration(200).start(); }
  else end.run();
  View f = getCurrentFocus(); if (f != null) ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(f.getWindowToken(), 0);
 }
 void closeTop() { if (!layers.isEmpty()) close(layers.get(layers.size() - 1)); }
 /** Switches to the other profile with a fade out and a fade in, so there is no flash or restart feel. */
 void switchProfile(int idx) {
  if (idx == Profiles.active(this) || idx < 0 || idx >= Profiles.count(this)) return;
  Ui.buzzOk(root);
  Runnable go = () -> { Profiles.setActive(this, idx); getIntent().putExtra("profileFade", true); closeAll(); recreate(); };
  if (Ui.motion(root)) root.animate().alpha(0f).scaleX(.96f).scaleY(.96f).setDuration(190).setInterpolator(new AccelerateInterpolator(1.4f)).withEndAction(go).start(); else go.run();
 }

 /** True while a screen is swapped for another one, so nothing slides out and back in. */
 boolean instant;
 boolean motionOn() { return !instant && Ui.motion(root); }

 /** Replaces the open screens with another one in place: no close animation, no extra Back step. */
 void swap(Runnable show) { instant = true; try { closeAll(); show.run(); } finally { instant = false; } }

 void closeAll() { for (Layer l : new ArrayList<>(layers)) close(l); }

 @Override public void onBackPressed() {

  if (lockLayer != null) { moveTaskToBack(true); return; }
  if (quickWheel != null) { QuickActions.close(this); return; }
  if (!layers.isEmpty()) { closeTop(); return; }
  if (selecting()) { clearSelect(); return; }
  if (tab != 0) { showTab(0, true); return; }
  super.onBackPressed();
 }

 void launchExternal(Intent intent) {
  try { startActivity(intent); }
  catch (android.content.ActivityNotFoundException | SecurityException e) { toast("No app available to open this", null); }
 }

 void openEntry(String kind, Store.Tx edit) { EntrySheet.open(this, kind, edit); }
 void openEntryPrefilled(Store.Tx t) { EntrySheet.openPrefilled(this, t); }
 void openTx(Store.Tx t) { Sheets.txDetail(this, t); }

 /* ---- Selection: hold an entry to start, tap to add or remove, then act on all of them at once. ---- */

 boolean selecting() { return !sel.isEmpty(); }
 void select(long id) { if (sel.add(id)) syncSel(); }
 void toggleSelect(long id) { if (!sel.remove(id)) sel.add(id); syncSel(); }
 void clearSelect() { if (sel.isEmpty()) return; sel.clear(); syncSel(); }

 /** Shows or hides the bar and rebuilds the page, so every tick follows the ticked set. */
 void syncSel() {
  if (selBar == null) return;
  selBar.removeAllViews();
  /* The bar takes the dock's place while entries are ticked: no tab to wander off to mid-selection, and one
     row of actions at the bottom instead of two. */
  if (sel.isEmpty()) { selBar.setVisibility(View.GONE); if (dock != null) dock.setVisibility(View.VISIBLE); }
  else { selBar.addView(Selection.bar(this, sel)); selBar.setVisibility(View.VISIBLE); if (dock != null) dock.setVisibility(View.GONE); }
  refresh();
 }

 /** Puts every ticked entry in another account, using the same picker the entry sheet uses. */
 void moveSelected() {
  final List<Long> ids = new ArrayList<>(sel);
  if (ids.isEmpty()) return;
  final List<Store.Acc> accs = db.accounts();
  List<String> n = new ArrayList<>(), ic = new ArrayList<>();
  for (Store.Acc x : accs) { n.add(x.name + "   " + Privacy.amount(db, x, db.balance(x))); ic.add(x.kind.equals("cash") ? "cash" : x.kind.equals("bank") ? "bank" : x.kind.equals("card") ? "card" : "wallet"); }
  Sheets.pick(this, "Move to account", n, ic, -1, i -> {
   db.moveToAccount(ids, accs.get(i).id);
   sel.clear(); syncSel();
   toast((ids.size() == 1 ? L.t("Moved to") : ids.size() + " " + L.t("entries moved to")) + " " + accs.get(i).name, null);
  });
 }

 /** Moves every ticked entry to the Trash, where it can be brought back for thirty days. */
 void deleteSelected() {
  final List<Long> ids = new ArrayList<>(sel);
  if (ids.isEmpty()) return;
  sel.clear(); syncSel();
  db.trashMany(ids, n -> { });
  refresh();
  toast(ids.size() == 1 ? L.t("Moved to the bin") : ids.size() + " " + L.t("entries moved to the bin"), () -> { for (Long id : ids) db.restoreTx(id); refresh(); });
 }

 void toast(String msg, Runnable undo) { showToast(msg, undo, "Undo", false); }

 /** An important error. Stays on screen until the user dismisses it. */
 void alert(String msg) { showToast(msg, this::dismissToast, "Dismiss", true); }

 private void showToast(String msg, Runnable undo, String label, boolean sticky) {
  Ui.buzzOk(root);
  if (toastView != null) layerHostRoot().removeView(toastView);
  LinearLayout t = Ui.row(this); t.setBackground(Ui.shape(Ui.dark ? Ui.surface2 : Ui.ink, 20)); t.setPadding(Ui.dp(18), Ui.dp(12), Ui.dp(10), Ui.dp(12)); t.setElevation(Ui.dp(32));
  int fg = Ui.dark ? Ui.ink : 0xFFFFFFFF; t.addView(Ui.text(this, msg, 14, fg, false), Ui.weight(1));
  if (undo != null) { TextView u = Ui.text(this, label, 14, Ui.accentOnDark, true); u.setPadding(Ui.dp(16), Ui.dp(6), Ui.dp(10), Ui.dp(6)); t.addView(u); Ui.tap(u, () -> { undo.run(); dismissToast(); }); }
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); lp.setMargins(Ui.dp(20), 0, Ui.dp(20), Ui.dp(94) + bottomInset);
  t.setAccessibilityLiveRegion(sticky ? View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE : View.ACCESSIBILITY_LIVE_REGION_POLITE);
  toastView = t; layerHostRoot().addView(t, lp);
  if (Ui.motion(root)) { t.setTranslationY(Ui.dp(30)); t.setAlpha(0); t.animate().translationY(0).alpha(1).setDuration(220).start(); }
  final View mine = t; if (!sticky) t.postDelayed(() -> { if (toastView == mine) dismissToast(); }, 4200);
 }
 FrameLayout layerHostRoot() { return root; }
 void dismissToast() { if (toastView != null) { View v = toastView; toastView = null; if (Ui.motion(v)) v.animate().alpha(0).setDuration(160).withEndAction(() -> root.removeView(v)).start(); else root.removeView(v); } }

 FrameLayout launchView() {
  FrameLayout f = new FrameLayout(this); f.setTag("launchReveal"); f.setElevation(Ui.dp(64)); f.setBackgroundColor(Ui.bg);
  LinearLayout m = Ui.col(this); m.setGravity(Gravity.CENTER_HORIZONTAL);
  Charts.Logo logo = new Charts.Logo(this); logo.setTag("launchLogo"); m.addView(logo, Ui.lp(Ui.dp(112), Ui.dp(112)));
  Wordmark word = new Wordmark(this, Ui.ink); m.addView(word, Ui.lpm(Ui.dp(112), Ui.dp(44), 0, 20, 0, 0));
  m.addView(Brand.byLine(this, Ui.ink), Ui.lpm(-2,-2,0,18,0,0));
  f.addView(m, new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER)); return f;
 }
 /** The launch screen with its logo animation. It is also what shows while the ledger opens, so nothing plain appears before it. */
 FrameLayout launchSplash() {
  StoreStart.restoreLook(this); getWindow().getDecorView().setBackgroundColor(Ui.bg);
  FrameLayout f = launchView(); playLaunch(f); return f;
 }
 private void playLaunch(FrameLayout f) {
  View content = f.getChildAt(0); if (!Ui.motion(f)) { ((Charts.Logo) f.findViewWithTag("launchLogo")).play(); return; }
  content.setAlpha(0); content.setScaleX(.96f); content.setScaleY(.96f);
  content.animate().alpha(1).scaleX(1).scaleY(1).setDuration(420).setInterpolator(new DecelerateInterpolator(1.6f)).start();
  ((Charts.Logo) f.findViewWithTag("launchLogo")).play();
 }
 /** Keeps the launch screen already on screen, so the animation never restarts, and holds it until it has shown for 850 ms. */
 void showLaunch() {
  FrameLayout f; long hold = 850;
  if (splashView instanceof FrameLayout) {
   f = (FrameLayout) splashView;
   if (f.getParent() instanceof ViewGroup) ((ViewGroup) f.getParent()).removeView(f);
   hold = Math.max(0, 850 - (android.os.SystemClock.elapsedRealtime() - splashAt));
  } else { f = launchView(); playLaunch(f); }
  splashView = null;
  root.addView(f, new FrameLayout.LayoutParams(-1, -1));
  f.setClickable(false); f.postDelayed(() -> {
   if (!Ui.motion(f)) { root.removeView(f); launching = false; return; }
   tabHost.setAlpha(0); tabHost.setTranslationY(Ui.dp(8));
   tabHost.animate().alpha(1).translationY(0).setDuration(300).start();
   f.animate().alpha(0).setDuration(300).withEndAction(() -> { root.removeView(f); launching = false; }).start();
  }, hold);
 }

 @Override public void onConfigurationChanged(Configuration c) {
  super.onConfigurationChanged(c); if (ready) restyle();
 }

 void request(Intent i, Consumer<Intent> cb) { request(i, cb, null); }
 /** onCancel runs when the activity returns without an OK result, so callers can tell the user instead of staying silent. */
 void request(Intent i, Consumer<Intent> cb, Runnable onCancel) { request(i, cb, onCancel, null); }
 /** kind names what the request is for, so it can be finished after the app is rebuilt; null means it cannot. */
 void request(Intent i, Consumer<Intent> cb, Runnable onCancel, String kind) {
  while (results.containsKey(nextRequestCode)) nextRequestCode = nextRequestCode >= 65000 ? 100 : nextRequestCode + 1;
  int code = nextRequestCode++; results.put(code, cb); cancels.put(code, onCancel); if (kind != null) pendingKind.put(code, kind);
  try { awayDepth++; startActivityForResult(i, code); }
  /* The counter has to come back down even when nothing opened: left up, onStop never re-arms the PIN again. */
  catch (android.content.ActivityNotFoundException | SecurityException e) { awayDepth = Math.max(0, awayDepth - 1); results.remove(code); cancels.remove(code); pendingKind.remove(code); toast("Not available on this phone", null); }
 }
 @Override protected void onSaveInstanceState(android.os.Bundle out) {
  super.onSaveInstanceState(out);
  int[] codes = new int[pendingKind.size()]; String[] kinds = new String[codes.length]; int i = 0;
  for (java.util.Map.Entry<Integer, String> e : pendingKind.entrySet()) { codes[i] = e.getKey(); kinds[i] = e.getValue(); i++; }
  out.putIntArray("reqCodes", codes); out.putStringArray("reqKinds", kinds);
  /* Where the user was, what they were looking at, and what they had typed in the filter. Android reclaims the
     process on a 4 GB phone with a large ledger, and coming back to Home with the month and the search gone is the
     kind of thing that makes someone stop trusting the app with a half-typed amount. */
  out.putInt("uiTab", tab);
  out.putString("uiLedgerMonth", ledgerMonth.toString());
  out.putString("uiLedgerFilter", ledgerFilter);
  out.putString("uiLedgerQuery", ledgerQuery);
  out.putString("uiLedgerFrom", ledgerFrom);
  out.putString("uiLedgerTo", ledgerTo);
  out.putInt("uiLedgerShow", ledgerShow);
  out.putString("uiLedgerKey", ledgerKey);
  out.putString("uiInsightMonth", insightMonth.toString());
  /* An open entry sheet with something typed in it and nothing saved: the system can reclaim the process here, and
     coming back to an empty ledger is how a half-typed amount gets lost. The sheet comes back as he left it, behind
     the PIN when one is set, and it is still only his own tap that saves it. */
  for (Layer l : layers) if (l.draft != null) { String d = EntrySheet.toJson(l.draft); if (!d.isEmpty()) { out.putString("uiEntryDraft", d); break; } }
 }

 /** Puts back what onSaveInstanceState kept. Only values that parse are used, so a stale bundle cannot break a launch. */
 private void restoreUi(Bundle b) {
  if (b == null) return;
  try { if (b.containsKey("uiLedgerMonth")) ledgerMonth = YearMonth.parse(b.getString("uiLedgerMonth")); } catch (Exception ignored) { }
  try { if (b.containsKey("uiInsightMonth")) insightMonth = YearMonth.parse(b.getString("uiInsightMonth")); } catch (Exception ignored) { }
  if (b.containsKey("uiLedgerFilter")) ledgerFilter = b.getString("uiLedgerFilter");
  if (b.containsKey("uiLedgerQuery")) ledgerQuery = b.getString("uiLedgerQuery");
  if (b.containsKey("uiLedgerFrom")) ledgerFrom = b.getString("uiLedgerFrom");
  if (b.containsKey("uiLedgerTo")) ledgerTo = b.getString("uiLedgerTo");
  if (b.containsKey("uiLedgerShow")) ledgerShow = b.getInt("uiLedgerShow", ledgerShow);
  if (b.containsKey("uiLedgerKey")) ledgerKey = b.getString("uiLedgerKey");
  int t = b.getInt("uiTab", 0);
  if (t >= 0 && t <= 4) tab = t;
 }
 /** Finishes a request the app was rebuilt in the middle of. Only the ones whose whole result is a picked file can be. */
 private void finishPending(int code, Intent data) {
  String kind = pendingKind.remove(code);
  if (kind == null || data == null || data.getData() == null) return;
  android.net.Uri uri = data.getData();
  if (kind.equals("bill-photo")) BillScan.scan(this, uri, null);
  else if (kind.equals("chat-photo")) ChatPage.readPhoto(this, uri);
 }
 @Override protected void onDestroy() {
  ChatPage.release(); ModelChat.release(); ModelsPage.release();
  /* This activity holds its own connection to the encrypted file. A profile switch or a recreate opened another one
     and left this one open with its page cache; every other holder in the app closes its own. */
  ready = false;
  try { if (db != null) db.close(); } catch (Throwable ignored) { }
  super.onDestroy();
 }

 /** The system asking for memory: the page-sized glass buffers are the first thing to give back, since the next tick
  *  rebuilds them. */
 @Override public void onTrimMemory(int level) {
  super.onTrimMemory(level);
  if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) Glass.freeBuffers();
 }
 @Override protected void onStop() {
  super.onStop();
  /* He walked away from the app: the PIN goes back up, unless the app itself sent him out to a picker or a prompt. */
  if (ready && Lock.enabled(db) && Lock.unlocked && awayDepth == 0) { Lock.unlocked = false; lockOnReturn = true; }
  if (!ready) return; try { in.aicon.hisab.platform.Platform.backup().auto(this); } catch (Exception ignored) {} }
 @Override protected void onActivityResult(int code, int res, Intent data) {
  super.onActivityResult(code, res, data); awayDepth = Math.max(0, awayDepth - 1);
  Consumer<Intent> cb = results.remove(code); Runnable onCancel = cancels.remove(code);
  if (res == RESULT_OK) { if (cb != null) cb.accept(data); else finishPending(code, data); }
  else if (onCancel != null) onCancel.run();
  else pendingKind.remove(code);
 }
 /** Contact picker. No contacts permission is needed or requested. */
 void pickContact(BiConsumer<String, String> done) {
  request(new Intent(Intent.ACTION_PICK).setDataAndType(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE), d -> {
   try (Cursor c = getContentResolver().query(d.getData(), new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null)) {
    if (c != null && c.moveToFirst()) {
     String name = c.getString(0), phone = c.getString(1);
     phone = phone == null ? "" : phone.replaceAll("[^+0-9]", "");
     done.accept(name == null || name.trim().isEmpty() ? (phone.isEmpty() ? "Contact" : phone) : name.trim(), phone);
    }
   } catch (Exception e) { toast("Could not read that contact", null); }
  });
 }
 /** Android blocks the SMS permission for apps installed from a file. Say so and open App info, where "Allow restricted settings" lives. */
 void openSmsHelp() {
  toast("Android blocks SMS for apps not from a store. In App info, allow restricted settings, then allow SMS", null);
  try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", getPackageName(), null))); } catch (Exception e) { }
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){super.onRequestPermissionsResult(code,permissions,grants);boolean yes=grants.length>0&&grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED;if(code==71){db.setPref("smsEnabled",yes?"1":"0");closeAll();if(yes)BankSms.finishSetup(this);else BankSms.open(this);if(yes)toast("Bank SMS enabled. Link an account",null);else openSmsHelp();}else if(code==72){if(yes)BankSms.scan(this);else toast("Inbox access not granted",null);}else if(code==75){boolean sms=false;for(int i=0;i<permissions.length;i++)if(permissions[i].equals(android.Manifest.permission.RECEIVE_SMS)&&grants[i]==android.content.pm.PackageManager.PERMISSION_GRANTED)sms=true;if(sms){db.setPref("smsEnabled","1");toast("Live bank SMS is on",null);}else{db.setPref("smsLive","0");db.setPref("smsAutoLink","0");db.setPref("smsNotify","0");openSmsHelp();}closeAll();BankSms.open(this);}else if(code==73){toast(yes?"SMS reminders will be sent by your phone":"SMS permission not granted. Reminders arrive as notifications instead",null);}else if(code==6){Runnable go=afterMic;afterMic=null;if(yes&&go!=null)go.run();else toast(yes?"Mic is on. Tap the mic to speak":"Mic permission not granted",null);}}
 @Override protected void onResume() {
  super.onResume();
  if (ready && db != null && root != null) Privacy.apply(this);
  if (ready && db != null && root != null && lockOnReturn && Lock.enabled(db) && !Lock.unlocked) { lockOnReturn = false; showLock(); return; }
  if(ready && db!=null && root!=null){ if(tabHost!=null && !launching){refresh(); root.postDelayed(() -> { if (!launching) NotifPrompt.maybeShow(this); }, 900);}} }
}
