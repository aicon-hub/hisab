/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs a downloaded model on this phone. The engine library (llama.cpp, MIT licence) is an optional download so the app stays small.
 * Nothing leaves the phone: the model and your questions stay in this process.
 */
final class AiEngine {
 private AiEngine() {}
 static final String REL = "https://github.com/aicon-hub/hisab/releases/download/v1.0.43-pro-test/";
 /** Engine builds: generic, with dot-product CPU code, and with int8 matrix code. The phone picks the best one it supports. */
 static final String[] VARIANTS = {"base", "dotprod", "i8mm"};
 static final String[] ASSET = {"libhisabllm-arm64.so", "libhisabllm-arm64-dotprod.so", "libhisabllm-arm64-i8mm.so"};
 static final long[] SIZES = {6948272L, 6972192L, 6984944L};
 static final String[] SHAS = {"b9a773533740e1efeea2a96664d4af7696057e4c463eb39eb80375ab52b45821", "f48e17eb92e67bf7c9951daf4eca2b134abffec7180a73e8a555d67dda61d8aa", "435a7bc0867c081ab2aa608fd9045c1ae18e7d3a0c721000edeb15b1a7a37649"};
 static int forced = -1;
 static String features = null;
 /** Reads the CPU feature list the kernel shows every app. */
 static String cpuFeatures() {
  if (features != null) return features;
  StringBuilder b = new StringBuilder();
  try (BufferedReader r = new BufferedReader(new FileReader("/proc/cpuinfo"))) { String l; while ((l = r.readLine()) != null) if (l.startsWith("Features")) { b.append(l).append(' '); } } catch (Exception e) { }
  return features = b.toString();
 }
 static int pick(String f) {
  boolean dot = f.contains(" asimddp"), i8 = f.contains(" i8mm");
  return dot && i8 ? 2 : dot ? 1 : 0;
 }
 static int variant() { return forced >= 0 ? forced : pick(" " + cpuFeatures()); }
 static String url() { return REL + ASSET[variant()]; }
 static long size() { return SIZES[variant()]; }
 static final int CTX = 3072;

 /** What the engine needs from native code, so tests can swap in a fake. */
 interface Backend {
  int load(String path, int nCtx, int threads); String chatPrompt(String[] roles, String[] texts); int begin(String prompt, float temp);
  byte[] next(); void stop(); void unload();
 }
 static final Backend JNI = new Backend() {
  public int load(String p, int n, int t) { return LlamaJni.load(p, n, t); }
  public String chatPrompt(String[] r, String[] t) { return LlamaJni.chatPrompt(r, t); }
  public int begin(String p, float t) { return LlamaJni.begin(p, t); }
  public byte[] next() { return LlamaJni.next(); }
  public void stop() { LlamaJni.stop(); }
  public void unload() { LlamaJni.unload(); }
 };
 static Backend backend = JNI; static boolean nativeReady;

 private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
 static File file(android.content.Context c) { File d = new File(c.getFilesDir(), "ai-engine"); d.mkdirs(); return new File(d, "libhisabllm-" + VARIANTS[variant()] + ".so"); }
 static boolean installed(android.content.Context c) { return backend != JNI || (file(c).isFile() && new File(file(c).getPath() + ".ok").isFile()); }
 /** Writes the "ready" marker for an engine file that has already passed its checksum. A marker failure must never throw it away. */
 static void mark(android.content.Context c) { try { new File(file(c).getPath() + ".ok").createNewFile(); } catch (Throwable ignored) { } }
 /** A finished engine file whose marker is missing, for example because the app was closed between saving and marking it. */
 static boolean stranded(android.content.Context c) { return file(c).isFile() && !new File(file(c).getPath() + ".ok").isFile(); }
 /** Adopts a finished engine file after one checksum check, instead of downloading it again. True when it was adopted. */
 static boolean adopt(android.content.Context c) {
  if (!stranded(c)) return false;
  if (AiModels.hasher.apply(file(c)).equals(SHAS[variant()])) { mark(c); return true; }
  file(c).delete(); return false;
 }

 // ---- engine download ----
 static volatile boolean dl; static volatile long done; static volatile String dlError;
 static void download(android.content.Context c, Runnable progress, java.util.function.Consumer<String> end) {
  if (dl) return; dl = true; dlError = null; done = 0;
  POOL.execute(() -> {
   String err = null;
   try {
    /* The working engine stays where it is until the new file has passed its checksum: deleting it first meant a
       failed or interrupted download left the phone with no engine at all. */
    File out = file(c), part = new File(out.getPath() + ".part"), keep = new File(out.getPath() + ".old");
    if (c.getFilesDir().getUsableSpace() < size() + 100_000_000L) throw new IOException("Not enough free storage. It needs " + AiModels.mb(size() + 100_000_000L) + ".");
    part.delete();
    HttpURLConnection h = (HttpURLConnection) new URL(url()).openConnection(); h.setConnectTimeout(20000); h.setReadTimeout(30000); h.setInstanceFollowRedirects(true);
    if (h.getResponseCode() != 200) throw new IOException("Download failed (" + h.getResponseCode() + ")");
    try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(part)) {
     byte[] buf = new byte[1 << 16]; int n; long last = 0;
     while ((n = in.read(buf)) > 0) { o.write(buf, 0, n); done += n; if (done - last > 200000) { last = done; progress.run(); } }
    }
    if (part.length() != size() || !AiModels.sha256(part).equals(SHAS[variant()])) { part.delete(); throw new IOException("The engine file did not match its checksum and was discarded."); }
    part.setReadOnly();
    keep.delete();
    boolean hadOld = out.isFile() && out.renameTo(keep);
    if (!part.renameTo(out)) { if (hadOld) keep.renameTo(out); throw new IOException("Could not save the engine."); }
    try { out.setReadOnly(); } catch (Throwable ignored) { }
    new File(out.getPath() + ".ok").delete();
    mark(c);
    keep.delete();
    File[] old = out.getParentFile().listFiles(); if (old != null) for (File o2 : old) if (!o2.getName().startsWith(out.getName())) o2.delete();
   } catch (Exception e) { err = e.getMessage() == null ? "Download failed" : e.getMessage(); }
   dl = false; dlError = err; end.accept(err);
  });
 }
 static void delete(android.content.Context c) { POOL.execute(() -> { unloadNow(); File f = file(c); f.delete(); new File(f.getPath() + ".ok").delete(); }); }

 // ---- running ----
 static volatile boolean running, loading; static volatile String loadedId = "", stage = "", error;
 static volatile StringBuilder live = new StringBuilder(); static volatile int tokens; static volatile long tStart, tFirst, tEnd, loadMs, promptMs;
 static volatile boolean stopped;
 static String lastNote = "";

 static volatile int threadsPref = 0, cap = 600, loadedThreads = 0; static volatile boolean repeated, capped, thinkCut;
 /** Past this many pieces with nothing but reasoning written, the reasoning is cut and the question is asked again plainly. */
 static final int THINK_LIMIT = 384;
 /** Extra pieces allowed past the cap while the model is still inside a think block, so the answer is never squeezed out. */
 static final int THINK_RESERVE = 500;
 /** True while the output has an opened think block that has not been closed. */
 static boolean inThink(CharSequence t) {
  String s = t.toString().toLowerCase(java.util.Locale.ROOT);
  int open = s.lastIndexOf("<think"), close = s.lastIndexOf("</think");
  return open >= 0 && open > close;
 }
 static int cores() { return Runtime.getRuntime().availableProcessors(); }
 static int threads() { if (threadsPref > 0) return Math.min(threadsPref, Math.max(1, cores())); int n = cores(); return n >= 8 ? 4 : Math.max(2, n / 2); }
 /** True when the text ends in the same chunk written three times in a row. */
 static int loopAt(CharSequence t) {
  int n = t.length();
  for (int len = 12; len <= 120 && len * 3 <= n; len++) {
   boolean same = true;
   for (int i = 1; i <= len && same; i++) { char c = t.charAt(n - i); if (c != t.charAt(n - i - len) || c != t.charAt(n - i - 2 * len)) same = false; }
   if (same) return n - 2 * len;
  }
  return -1;
 }
 static String diag() {
  return "Engine " + VARIANTS[variant()] + ", CPU flags: " + (cpuFeatures().contains("asimddp") ? "dotprod " : "") + (cpuFeatures().contains("i8mm") ? "i8mm " : "") + (cpuFeatures().contains("asimddp") || cpuFeatures().contains("i8mm") ? "" : "none seen ") + ", threads " + threads() + " of " + cores() + " cores, context " + CTX + ".";
 }
 static void unloadNow() { try { if (!loadedId.isEmpty()) backend.unload(); } catch (Throwable ignored) { } loadedId = ""; }

 static double tps() { long end = tEnd > 0 ? tEnd : System.currentTimeMillis(); return tFirst <= 0 || end <= tFirst || tokens < 2 ? 0 : (tokens - 1) * 1000.0 / (end - tFirst); }

 /** Starts one answer. update runs on the worker thread after every piece; end runs on the worker thread with null on success. */
 static void ask(android.content.Context c, AiModels.M m, String[] roles, String[] texts, float temp, Runnable update, java.util.function.Consumer<String> end) {
  if (running) return;
  H.removeCallbacks(IDLE); running = true; stopped = false; repeated = false; capped = false; thinkCut = false; error = null; live = new StringBuilder(); tokens = 0; tStart = System.currentTimeMillis(); tFirst = 0; tEnd = 0; loadMs = 0; promptMs = 0; stage = "Starting the engine";
  POOL.execute(() -> {
   String err = null;
   try {
    if (backend == JNI && !nativeReady) { System.load(file(c).getAbsolutePath()); nativeReady = true; }
    if (!m.id.equals(loadedId) || loadedThreads != threads()) {
     unloadNow(); stage = "Loading " + m.name; update.run(); long t = System.currentTimeMillis();
     int r = backend.load(AiModels.file(c, m).getAbsolutePath(), CTX, threads());
     if (r != 0) throw new IOException(r == 2 ? "Not enough memory to run " + m.name + ". Close other apps or pick a smaller model." : "Could not open the model file.");
     loadedId = m.id; loadedThreads = threads(); loadMs = System.currentTimeMillis() - t;
    }
    stage = "Reading your question"; update.run(); long t1 = System.currentTimeMillis();
    String prompt = backend.chatPrompt(roles, texts); if (prompt == null) throw new IOException("This model has no chat format Hisab can use.");
    int n = backend.begin(prompt, temp);
    if (n < 0) throw new IOException(n == -3 ? "That is too long for this model (about 4,000 words at most). Shorten it." : "The model could not read the question (" + n + ").");
    promptMs = System.currentTimeMillis() - t1; stage = "Answering"; update.run();
    ByteArrayOutputStream pend = new ByteArrayOutputStream(); int guard = 0;
    while (!stopped && guard++ < cap + (inThink(live) ? THINK_RESERVE : 0)) {
     byte[] b = backend.next(); if (b == null) break;
     if (tFirst == 0) tFirst = System.currentTimeMillis(); tokens++;
     pend.write(b, 0, b.length); byte[] all = pend.toByteArray(); int cut = utf8Complete(all);
     if (cut > 0) { live.append(new String(all, 0, cut, "UTF-8")); pend.reset(); pend.write(all, cut, all.length - cut); }
     if (tokens % 8 == 0) {
      int at = loopAt(live); if (at >= 0) { live.setLength(at); repeated = true; stopped = true; break; }
      /* Reasoning with no answer yet: past the limit, stop here so the caller can ask again plainly instead of paying for the rest of the reasoning. */
      if (tokens >= THINK_LIMIT && ChatText.split(live.toString())[0].isEmpty()) { thinkCut = true; stopped = true; break; }
     }
     update.run();
    }
    if (!stopped && guard > cap) capped = true;
   } catch (Throwable e) { err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); if (e instanceof UnsatisfiedLinkError) err = "The AI engine could not start on this phone (" + e.getMessage() + ")."; }
   tEnd = System.currentTimeMillis(); running = false; stage = ""; error = err; idle();
   lastNote = m.name + ": " + tokens + " pieces, " + String.format(java.util.Locale.US, "%.1f", tps()) + " per second, first word after " + String.format(java.util.Locale.US, "%.1f", (tFirst > 0 ? tFirst - tStart : tEnd - tStart) / 1000.0) + " s" + (loadMs > 0 ? " (model load " + String.format(java.util.Locale.US, "%.1f", loadMs / 1000.0) + " s)" : "") + (thinkCut ? ", reasoning cut short" : "");
   end.accept(err);
  });
 }
 /** Number of leading bytes that form whole UTF-8 characters. */
 static int utf8Complete(byte[] b) {
  int n = b.length, i = n - 1, back = 0;
  while (i >= 0 && back < 4 && (b[i] & 0xC0) == 0x80) { i--; back++; }
  if (i < 0) return 0;
  int lead = b[i] & 0xFF, need = lead >= 0xF0 ? 4 : lead >= 0xE0 ? 3 : lead >= 0xC0 ? 2 : 1;
  return (n - i) >= need ? n : i;
 }
 static volatile String warmError;
 private static final android.os.Handler H = new android.os.Handler(android.os.Looper.getMainLooper());
 private static final Runnable IDLE = () -> { if (!running && !loading && !ChatPage.pageOpen) POOL.execute(AiEngine::unloadNow); };
 /** Frees the model's memory five minutes after the last use. */
 static void idle() { H.removeCallbacks(IDLE); H.postDelayed(IDLE, 5 * 60 * 1000L); }
 /** Loads the chosen model in the background so the first question does not wait for it. */
 static void warm(android.content.Context c, AiModels.M m, Runnable update) {
  if (running || loading || (m.id.equals(loadedId) && loadedThreads == threads()) || !installed(c)) return;
  loading = true; warmError = null; stage = "Loading " + m.name; H.removeCallbacks(IDLE); final long t = System.currentTimeMillis(); tWarm = t;
  POOL.execute(() -> {
   try {
    if (backend == JNI && !nativeReady) { System.load(file(c).getAbsolutePath()); nativeReady = true; }
    if (!m.id.equals(loadedId) || loadedThreads != threads()) {
     unloadNow(); int r = backend.load(AiModels.file(c, m).getAbsolutePath(), CTX, threads());
     if (r == 0) { loadedId = m.id; loadedThreads = threads(); loadMs = System.currentTimeMillis() - t; } else warmError = r == 2 ? "Not enough memory to load " + m.name + "." : "Could not open the model file.";
    }
   } catch (Throwable e) { warmError = e instanceof UnsatisfiedLinkError ? "The AI engine could not start on this phone." : String.valueOf(e.getMessage()); }
   loading = false; stage = ""; idle(); update.run();
  });
 }
 static volatile long tWarm;
 static void stop() { stopped = true; try { backend.stop(); } catch (Throwable ignored) { } }
}
