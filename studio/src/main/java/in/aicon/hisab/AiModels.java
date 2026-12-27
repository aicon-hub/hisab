/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.app.ActivityManager;
import android.content.Context;
import android.os.StatFs;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Optional on-device AI models (GGUF files from Hugging Face). Nothing is bundled, so the app stays small.
 * Files go straight from huggingface.co to this phone and each one is checked against its published SHA-256.
 * Downloading is never automatic. A downloaded model runs in Ask Hisab model chat, through the engine that is downloaded separately.
 */
final class AiModels {
 private AiModels() {}
 static final class M {
  final String id, name, repo, file, sha, tier, note, licence;
  /** A vision model's projector file. Empty for text models, which is every model that can run today. */
  final String projFile, projSha; final long projSize;
  final long size; final int minRam;
  /** Folder under filesDir, the name on disk, and the pinned commit, for models that are not the chat models. */
  final String sub, local, rev;
  /** Set when the file does not come from a Hugging Face repository, such as the release asset of Hisab's own model. */
  String href;
  M(String id, String name, String repo, String file, long size, String sha, int minRam, String note) {
   this(id, name, repo, file, size, sha, minRam, note, "", "", 0L, "");
  }
  M(String id, String name, String repo, String file, long size, String sha, int minRam, String note, String licence) {
   this(id, name, repo, file, size, sha, minRam, note, licence, "", 0L, "");
  }
  M(String id, String name, String repo, String file, long size, String sha, int minRam, String note, String licence, String projFile, long projSize, String projSha) {
   this.id = id; this.name = name; this.repo = repo; this.file = file; this.size = size; this.sha = sha; this.minRam = minRam; this.note = note; this.tier = minRam + " GB";
   this.licence = licence; this.projFile = projFile; this.projSize = projSize; this.projSha = projSha;
   this.sub = null; this.local = file; this.rev = null;
  }
  /** A model kept in its own folder and pinned to one commit, such as the on-device reader. */
  M(String id, String name, String repo, String file, long size, String sha, int minRam, String note, String licence, String sub, String local, String rev) {
   this.id = id; this.name = name; this.repo = repo; this.file = file; this.size = size; this.sha = sha; this.minRam = minRam; this.note = note; this.tier = minRam + " GB";
   this.licence = licence; this.projFile = ""; this.projSize = 0L; this.projSha = "";
   this.sub = sub; this.local = local == null ? file : local; this.rev = rev;
  }
  boolean hasProjector() { return projFile != null && !projFile.isEmpty(); }
  /** Hugging Face URL, pinned to one commit when the entry names one, so the bytes behind a checksum never change. */
  String url() { if (href != null) return href; if (testBase != null) return testBase + file; return "https://huggingface.co/" + repo + "/resolve/" + (rev == null ? "main" : rev) + "/" + file; }
  String page() { return "https://huggingface.co/" + repo; }
 }
 /** Sizes, SHA-256 and licences read from the Hugging Face file listings on 13 Dec 2026. Q4_K_M quantisation.
  * Gemma and Llama are out: neither licence is OSI approved, so neither belongs in a build heading for F-Droid. */
 static final M[] ALL = {
  new M("qwen35_08", "Qwen3.5 0.8B Instruct", "unsloth/Qwen3.5-0.8B-GGUF", "Qwen3.5-0.8B-Q4_K_M.gguf", 532517120L, "bd258782e35f7f458f8aced1adc053e6e92e89bc735ba3be89d38a06121dc517", 4, "Default. Best Malayalam of the small text models.", "apache-2.0"),
  new M("qwen35_2b", "Qwen3.5 2B Instruct", "unsloth/Qwen3.5-2B-GGUF", "Qwen3.5-2B-Q4_K_M.gguf", 1280835840L, "aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223", 6, "More capable. Needs more memory.", "apache-2.0"),
  new M("qwen15", "Qwen2.5 1.5B Instruct", "Qwen/Qwen2.5-1.5B-Instruct-GGUF", "qwen2.5-1.5b-instruct-q4_k_m.gguf", 1117320736L, "6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e", 6, "Safe English fallback. Its Malayalam is weak.", "apache-2.0"),
  new M("minicpm", "MiniCPM-V 4.7-1B", "openbmb/MiniCPM-V-4.7-1B-gguf", "MiniCPM-V-4_7-1B-Q4_K_M.gguf", 672003680L, "f18f594747e5317ab490cff9c06339c9cfb89acbe2f02ebc48a4e167bc23576d", 6, "Text only in this build. Vision needs an engine that can take an image.", "apache-2.0", "mmproj-model-f16.gguf", 1110117984L, "fb9cc047a3cdad5317fd8433a4aeda2d22f00f02ca4bd93b34ad84165b25a900")};
 /** Experimental tiny models. Real GGUF files the engine can run, kept out of the default set on purpose: neither is a default, neither is offered on the setup card, and the chat warns once if one is chosen. Sizes, SHA-256 and licences read from the Hugging Face file listings on 24 Dec 2026. */
 static final M[] EXPERIMENTAL = {
  new M("smol135", "SmolLM2 135M Instruct", "bartowski/SmolLM2-135M-Instruct-GGUF", "SmolLM2-135M-Instruct-Q4_K_M.gguf", 105454432L, "2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d", 4, "English only in practice. Measured on Hisab questions: 27 of 42 right in English, 1 of 14 in Malayalam, and it wrote digits where it was told to write words.", "apache-2.0"),
  new M("tinychat14", "TinyChat V14.1", "GuyThatLives/TinyChat-V14", "tinychat-v14.1-q8_0.gguf", 114060736L, "5b2be02607122592fcb636829a3eec9b0c1658474b6b499b12f32b029d048583", 4, "English only. Its own model card warns that it gets facts wrong, and it has not been measured on Hisab's questions at all.", "mit")};
 /** True for the experimental tiny models, which are never a default and never offered as the one-tap download. */
 static boolean toy(M m) { if (m == TINY) return true; for (M x : EXPERIMENTAL) if (x == m) return true; return false; }
 /** Everything the app can hold, defaults first. The picker lists whatever is on the phone from this. */
 static java.util.List<M> every() { return all(); }
 /** The quantisation named on the card, so a Q8_0 file is not described as Q4. */
 static String quant(M m) { return m.id.equals("tinychat14") ? "Q8_0" : "Q4"; }
 /** The licence as people write it, not as the model card spells it. */
 static String licenceName(M m) { return m.licence.equalsIgnoreCase("mit") ? "MIT" : m.licence.equalsIgnoreCase("apache-2.0") ? "Apache-2.0" : m.licence; }

 /** The on-device reader. Pinned revisions and SHA-256 values read from the Hugging Face file listings on 13 Dec 2026. */
 static final M[] OCR = {
  new M("ppocr-det", "PP-OCRv6 small text detector", "PaddlePaddle/PP-OCRv6_small_det_onnx", "inference.onnx", 9880512L, "d73e0058b7a8086bbd57f3d10b8bcd4ff95363f67e06e2762b5e814fe9c9410e", 4, "Finds the lines of text in a photo.", "apache-2.0", "ocr/ppocrv6_small", "det.onnx", "28fe5895c24fd108c19eb3e8479f4ab385fbfc62"),
  new M("ppocr-rec", "PP-OCRv6 small text reader", "PaddlePaddle/PP-OCRv6_small_rec_onnx", "inference.onnx", 21159378L, "5435fd747c9e0efe15a96d0b378d5bd157e9492ed8fd80edf08f30d02fa24634", 4, "Reads each line it found.", "apache-2.0", "ocr/ppocrv6_small", "rec.onnx", "b8f84f0b80c529de40b4fbb3544b84fa7233a513")};

 /**
  * Experimental: Hisab's own tiny model. Not a GGUF, so the AI engine cannot load it; TinyModel in this app runs it.
  * It never sees a figure: it writes a sentence with two placeholders and Hisab fills them. It is not in ALL, so the
  * one-tap card and the "smallest model that can answer" pick can never choose it, and it is not offered in foss.
  */
 static final M TINY = tiny();
 private static M tiny() {
  M m = new M("tiny_slot", "Hisab Tiny (experimental)", "aicon-hub/hisab", "hisab-tiny-slot-int4.bin", 14912348L,
   "e3ee4e1e4c9811b6203dd3f6defb47153d9ac5c96fcbf2b0a6fa00c6ea6bba10", 4,
   "Phrases answers Hisab has already worked out. English only: it cannot answer a question about a figure in Malayalam.",
   "mit", "ai-models", "hisab-tiny-slot-int4.bin", null);
  m.href = "https://github.com/aicon-hub/hisab/releases/download/v1.0.71-pro-test/hisab-tiny-slot-int4.bin";
  return m;
 }
 /** Every model the app can hold on the phone: the catalogue plus the experimental ones. */
 static java.util.List<M> all() { java.util.List<M> l = new java.util.ArrayList<>(); for (M m : ALL) l.add(m); l.add(TINY); for (M m : EXPERIMENTAL) l.add(m); return l; }

 static String testBase;
 static final int[] TIERS = {4, 6, 8, 12, 16};

 // ---- phone check ----
 static final class Phone {
  int ramGb; long totalRam; int cores; boolean arm64; String abi = "", soc = "", gpu = "unknown", npu = "not readable by apps"; long freeBytes;
 }
 static Phone check(Context c) {
  Phone p = new Phone();
  try { ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo(); ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi); p.totalRam = mi.totalMem; } catch (Exception e) { }
  p.ramGb = nominalGb(p.totalRam);
  p.cores = Runtime.getRuntime().availableProcessors();
  String[] abis = android.os.Build.SUPPORTED_ABIS; p.abi = abis != null && abis.length > 0 ? abis[0] : ""; p.arm64 = p.abi.contains("arm64");
  try { p.soc = (android.os.Build.VERSION.SDK_INT >= 31 ? android.os.Build.SOC_MANUFACTURER + " " + android.os.Build.SOC_MODEL : android.os.Build.HARDWARE).trim(); } catch (Throwable e) { p.soc = String.valueOf(android.os.Build.HARDWARE); }
  try { StatFs s = new StatFs(c.getFilesDir().getAbsolutePath()); p.freeBytes = s.getAvailableBytes(); } catch (Exception e) { }
  p.gpu = gpuName();
  if (android.os.Build.VERSION.SDK_INT >= 27) p.npu = "Android NN API present; whether it uses an NPU is not readable";
  return p;
 }
 /** totalMem is a little under the label on the box (3.7 GB for a 4 GB phone), so round to the usual sizes. */
 static int nominalGb(long totalMem) {
  double g = totalMem / 1073741824.0 * 1.07; int[] std = {1, 2, 3, 4, 6, 8, 10, 12, 16, 24};
  int best = 1; for (int s : std) if (g >= s - 0.35) best = s; return best;
 }
 /** Reads the GPU name from a throwaway GL context. Returns "unknown" if the phone will not give one. */
 static String gpuName() {
  try {
   android.opengl.EGLDisplay d = android.opengl.EGL14.eglGetDisplay(android.opengl.EGL14.EGL_DEFAULT_DISPLAY);
   int[] v = new int[2]; if (!android.opengl.EGL14.eglInitialize(d, v, 0, v, 1)) return "unknown";
   int[] cfgAttr = {android.opengl.EGL14.EGL_RENDERABLE_TYPE, 4, android.opengl.EGL14.EGL_NONE};
   android.opengl.EGLConfig[] cfg = new android.opengl.EGLConfig[1]; int[] n = new int[1];
   android.opengl.EGL14.eglChooseConfig(d, cfgAttr, 0, cfg, 0, 1, n, 0); if (n[0] == 0) return "unknown";
   android.opengl.EGLContext ctx = android.opengl.EGL14.eglCreateContext(d, cfg[0], android.opengl.EGL14.EGL_NO_CONTEXT, new int[]{0x3098, 2, android.opengl.EGL14.EGL_NONE}, 0);
   android.opengl.EGLSurface sf = android.opengl.EGL14.eglCreatePbufferSurface(d, cfg[0], new int[]{android.opengl.EGL14.EGL_WIDTH, 1, android.opengl.EGL14.EGL_HEIGHT, 1, android.opengl.EGL14.EGL_NONE}, 0);
   android.opengl.EGL14.eglMakeCurrent(d, sf, sf, ctx);
   String r = android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER);
   android.opengl.EGL14.eglMakeCurrent(d, android.opengl.EGL14.EGL_NO_SURFACE, android.opengl.EGL14.EGL_NO_SURFACE, android.opengl.EGL14.EGL_NO_CONTEXT);
   android.opengl.EGL14.eglDestroySurface(d, sf); android.opengl.EGL14.eglDestroyContext(d, ctx); android.opengl.EGL14.eglTerminate(d);
   return r == null || r.isEmpty() ? "unknown" : r;
  } catch (Throwable e) { return "unknown"; }
 }

 static final int OK = 0, BORDER = 1, NO = 2;
 /** Rule of thumb, not a benchmark: the file plus working memory has to fit in about half of the RAM. */
 static int rate(Phone p, M m) {
  if (!p.arm64 || p.freeBytes > 0 && p.freeBytes < m.size + 200_000_000L) return NO;
  double need = m.size / 1e9 * 1.2 + 0.4; double ram = p.ramGb;
  int r = need <= ram * 0.5 ? OK : need <= ram * 0.8 ? BORDER : NO; if (r == OK && ram < m.minRam) r = BORDER;
  if (p.cores < 6 && r == OK) r = BORDER; else if (p.cores < 4 && r == BORDER) r = NO;
  return r;
 }
 static String why(Phone p, M m) {
  if (!p.arm64) return "needs a 64-bit ARM phone";
  if (p.freeBytes > 0 && p.freeBytes < m.size + 200_000_000L) return "not enough free storage (" + mb(p.freeBytes) + " free)";
  int r = rate(p, m);
  return r == OK ? "fits in your " + p.ramGb + " GB of memory" : r == BORDER ? "may be slow or get closed in the background" : "too big for " + p.ramGb + " GB of memory";
 }
 static String mb(long b) { return b >= 1_000_000_000L ? String.format(java.util.Locale.US, "%.1f GB", b / 1e9) : Math.round(b / 1e6) + " MB"; }

 // ---- files ----
 static File dir(Context c) { return dir(c, "ai-models"); }
 static File dir(Context c, String sub) { File d = new File(c.getFilesDir(), sub == null ? "ai-models" : sub); d.mkdirs(); return d; }
 static File dir(Context c, M m) { return dir(c, m.sub); }
 static File file(Context c, M m) { return new File(dir(c, m), m.local); }
 static boolean installed(Context c, M m) { return file(c, m).isFile() && new File(dir(c, m), m.local + ".ok").isFile(); }
 /** Writes the "ready" marker for a file that has already passed its checksum. A marker failure must never throw the file away. */
 static void mark(Context c, M m) { try { new File(dir(c, m), m.local + ".ok").createNewFile(); } catch (Throwable ignored) { } }
 /** A finished file whose marker is missing, for example because the app was closed between saving and marking it. */
 static boolean stranded(Context c, M m) { return file(c, m).isFile() && !new File(dir(c, m), m.local + ".ok").isFile(); }
 /** Swapped in tests so a check does not have to hash a gigabyte. Production always uses the real SHA-256. */
 static java.util.function.Function<File, String> hasher = AiModels::sha256Quiet;
 static String sha256Quiet(File f) { try { return sha256(f); } catch (Exception e) { return ""; } }
 /** A file already on the phone that matches its checksum gets its marker back; anything else is removed. True when it was adopted. */
 static boolean adopt(Context c, M m) {
  if (!stranded(c, m)) return false;
  if (hasher.apply(file(c, m)).equals(m.sha)) { mark(c, m); return true; }
  file(c, m).delete(); return false;
 }
 private static boolean repairStarted;
 /** Once per run, off the main thread: adopt finished downloads whose marker was lost instead of fetching them again. */
 static void repair(Context c, Runnable done) {
  if (repairStarted) return; repairStarted = true;
  POOL.execute(() -> {
   boolean changed = false;
   for (M m : all()) changed = adopt(c, m) || changed;
   changed = AiEngine.adopt(c) || changed;
   if (changed) done.run();
  });
 }
 static long partial(Context c, M m) { File f = new File(dir(c, m), m.local + ".part"); return f.isFile() ? f.length() : 0; }
 static void delete(Context c, M m) { file(c, m).delete(); new File(dir(c, m), m.local + ".ok").delete(); new File(dir(c, m), m.local + ".part").delete(); }
 static String sha256(File f) throws Exception {
  MessageDigest md = MessageDigest.getInstance("SHA-256"); byte[] buf = new byte[1 << 16];
  try (InputStream in = new FileInputStream(f)) { int n; while ((n = in.read(buf)) > 0) md.update(buf, 0, n); }
  StringBuilder b = new StringBuilder(); for (byte x : md.digest()) b.append(String.format("%02x", x)); return b.toString();
 }

 // ---- download (one at a time, resumable) ----
 private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
 static volatile M active; static volatile long done; static volatile boolean pause; static volatile String phase = ""; static volatile String error; static volatile long t0, d0;
 static boolean busy() { return active != null; }
 static int pct(Context c, M m) { long d = active == m ? done : partial(c, m); return (int) Math.min(100, d * 100 / m.size); }
 static long speed() { long dt = System.currentTimeMillis() - t0; return dt < 800 ? 0 : (done - d0) * 1000 / dt; }

 /** Starts or resumes a download. end runs on the worker thread with null on success, "paused" if paused, else the message. */
 /** True when the phone is on a connection that can cost the user money, such as mobile data. */
 static boolean metered(Context c) {
  try {
   android.net.ConnectivityManager cm = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
   android.net.Network n = cm == null ? null : cm.getActiveNetwork();
   if (n == null) return false;
   android.net.NetworkCapabilities cap = cm.getNetworkCapabilities(n);
   return cap != null && !cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
  } catch (Throwable t) { return false; }
 }

 /** Starts the download, asking first when the phone is on mobile data: these files are large enough to cost real money. */
 static void startGuarded(MainActivity a, M m, Runnable progress, java.util.function.Consumer<String> end) {
  if (!metered(a)) { start(a, m, progress, end); return; }
  Sheets.confirm(a, "Download over mobile data?",
   m.name + " is " + mb(m.size) + ". This phone is not on Wi-Fi, so this uses mobile data. It is downloaded once and kept on the phone.",
   "Download", () -> start(a, m, progress, end));
 }

 static void start(Context c, M m, Runnable progress, java.util.function.Consumer<String> end) {
  if (active != null) return; active = m; pause = false; error = null; phase = "Downloading";
  POOL.execute(() -> {
   String err = null;
   try {
    File out = file(c, m), part = new File(dir(c, m), m.local + ".part"); new File(dir(c, m), m.local + ".ok").delete();
    long have = part.isFile() ? part.length() : 0;
    if (c.getFilesDir().getUsableSpace() < m.size - have + 100_000_000L) throw new IOException("Not enough free storage. It needs " + mb(m.size - have + 100_000_000L) + ".");
    done = have; d0 = have; t0 = System.currentTimeMillis();
    if (have < m.size) {
     HttpURLConnection h = (HttpURLConnection) new URL(m.url()).openConnection(); h.setConnectTimeout(20000); h.setReadTimeout(30000); h.setInstanceFollowRedirects(true);
     if (have > 0) h.setRequestProperty("Range", "bytes=" + have + "-");
     int code = h.getResponseCode();
     if (code == 200) have = 0; else if (code != 206) throw new IOException("Download failed (" + code + ")");
     done = have; d0 = have; t0 = System.currentTimeMillis();
     try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(part, have > 0)) {
      byte[] buf = new byte[1 << 16]; int n; long last = 0;
      while ((n = in.read(buf)) > 0) {
       o.write(buf, 0, n); done += n; if (done - last > 300000) { last = done; progress.run(); }
       if (pause) { h.disconnect(); throw new IOException("paused"); }
      }
     }
    }
    phase = "Checking"; progress.run();
    if (part.length() != m.size || !sha256(part).equals(m.sha)) { part.delete(); throw new IOException("The file did not match its checksum and was discarded. Try again."); }
    if (!part.renameTo(out)) throw new IOException("Could not save the file.");
    mark(c, m);
   } catch (Exception e) { err = e.getMessage() == null ? "Download failed" : e.getMessage(); }
   active = null; phase = ""; error = "paused".equals(err) ? null : err; String fe = err; end.accept(fe);
  });
 }
 static void pause() { pause = true; }
}
