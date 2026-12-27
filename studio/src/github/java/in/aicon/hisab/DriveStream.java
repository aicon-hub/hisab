/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** The Drive backup without whole-file arrays: the zip is written to a cache file (encrypted piece by piece when a password is set), uploaded from that file, and restored by reading a downloaded file as a stream. Cache files are deleted afterwards. */
final class DriveStream {
 private DriveStream() {}
 static final byte[] DMAGIC3 = {'H','I','S','D','R','1',0,3};
 static final long PHOTO_LIMIT = 50L * 1024 * 1024;

 /** Opens the plain zip, fresh each time. */
 interface ZipSource { InputStream open() throws Exception; }
 static final class Preview { Backup.Preview data; int photos; long fileBytes; }

 static File cacheFile(Context c, String prefix) throws IOException { File d = new File(c.getCacheDir(), "drive"); d.mkdirs(); return File.createTempFile(prefix, ".bin", d); }
 static void deleteCache(Context c) { File[] f = new File(c.getCacheDir(), "drive").listFiles(); if (f != null) for (File x : f) x.delete(); }

 // ---- writing ----

 /** snapshot.json, the attached photos, then attachments.json, as one zip written to out. Closes out. */
 static void writeZip(Store db, boolean withImages, OutputStream out) throws Exception {
  JSONArray rows = new JSONArray();
  try (ZipOutputStream z = new ZipOutputStream(out)) {
   z.putNextEntry(new ZipEntry("snapshot.json"));
   Backup.snapshotTo(db, noClose(z));
   z.closeEntry();
   try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT tx,path FROM attach ORDER BY id", null)) {
    while (withImages && c.moveToNext()) { String name = addPhoto(db, z, c.getString(1)); if (name != null) rows.put(new JSONObject().put("tx", c.getLong(0)).put("name", name)); }
   }
   z.putNextEntry(new ZipEntry("attachments.json"));
   z.write(rows.toString().getBytes(StandardCharsets.UTF_8));
   z.closeEntry();
  }
 }

 private static String addPhoto(Store db, ZipOutputStream z, String path) throws Exception {
  File f = new File(path);
  if (!f.exists() || f.length() == 0 || f.length() > PHOTO_LIMIT) return null;
  String name = f.getName();
  if (name.contains("/") || name.contains("..")) return null;
  byte[] bytes = PhotoVault.read(db.ctx, f);
  ZipEntry ze = new ZipEntry("att/" + name);
  if (DriveBackup.stored(name)) { ze.setMethod(ZipEntry.STORED); ze.setSize(bytes.length); ze.setCompressedSize(bytes.length); CRC32 crc = new CRC32(); crc.update(bytes); ze.setCrc(crc.getValue()); }
  z.putNextEntry(ze); z.write(bytes); z.closeEntry();
  return name;
 }

 private static OutputStream noClose(OutputStream o) { return new FilterOutputStream(o) { @Override public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); } @Override public void close() { } }; }
 private static InputStream noClose(InputStream i) { return new FilterInputStream(i) { @Override public void close() { } }; }

 /** What goes to Drive, as a cache file: the zip, or the zip encrypted with the phone-held password when the switch is on. The caller deletes it. */
 static File payloadFile(Store db) throws Exception {
  File f = cacheFile(db.ctx, "drive-up"); String pw = DriveBackup.password(db.ctx);
  try (OutputStream raw = new FileOutputStream(f)) {
   if (pw.isEmpty()) { writeZip(db, DriveBackup.images(db), raw); return f; }
   byte[] hint = DriveBackup.hint(db).trim().getBytes("UTF-8"), salt = new byte[16];
   if (hint.length > 200) throw new IOException("Hint too long");
   new java.security.SecureRandom().nextBytes(salt);
   ByteArrayOutputStream h = new ByteArrayOutputStream(); h.write(DMAGIC3); h.write(hint.length >> 8); h.write(hint.length & 255); h.write(hint); h.write(salt);
   byte[] header = h.toByteArray(); raw.write(header);
   writeZip(db, DriveBackup.images(db), Chunks.encrypting(raw, Chunks.key(pw.toCharArray(), salt), header));
   return f;
  } catch (Exception e) { f.delete(); throw e; }
 }

 // ---- transfer ----

 static void upload(String token, String id, File data) throws Exception {
  HttpURLConnection con;
  if (id == null) {
   byte[] head = DriveBackup.multipartHead(), tail = "\r\n--hisab_boundary--\r\n".getBytes(StandardCharsets.UTF_8);
   con = (HttpURLConnection) new URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart").openConnection();
   con.setRequestMethod("POST"); con.setRequestProperty("Content-Type", "multipart/related; boundary=hisab_boundary");
   send(con, token, data, head, tail);
  } else {
   con = (HttpURLConnection) new URL("https://www.googleapis.com/upload/drive/v3/files/" + id + "?uploadType=media").openConnection();
   con.setRequestMethod("PATCH"); con.setRequestProperty("Content-Type", "application/zip");
   send(con, token, data, new byte[0], new byte[0]);
  }
 }

 private static void send(HttpURLConnection con, String token, File data, byte[] head, byte[] tail) throws Exception {
  con.setRequestProperty("Authorization", "Bearer " + token);
  con.setConnectTimeout(20000); con.setReadTimeout(60000); con.setDoOutput(true);
  con.setFixedLengthStreamingMode(head.length + data.length() + tail.length);
  try (OutputStream out = con.getOutputStream(); InputStream in = new FileInputStream(data)) { out.write(head); copy(in, out, Long.MAX_VALUE); out.write(tail); }
  if (con.getResponseCode() >= 400) throw new IOException("Drive error " + con.getResponseCode());
 }

 static File download(Context c, String token, String id) throws Exception {
  HttpURLConnection con = DriveBackup.get("https://www.googleapis.com/drive/v3/files/" + id + "?alt=media", token);
  File f = cacheFile(c, "drive-down");
  try (InputStream in = con.getInputStream(); OutputStream out = new FileOutputStream(f)) { copy(in, out, DriveBackup.ZIP_LIMIT); return f; }
  catch (Exception e) { f.delete(); throw e; }
 }

 static void copy(InputStream in, OutputStream out, long limit) throws IOException {
  byte[] buf = new byte[16384]; long total = 0; int n;
  while ((n = in.read(buf)) != -1) { total += n; if (total > limit) throw new IOException("File too large"); out.write(buf, 0, n); }
 }

 // ---- reading ----

 static final int PLAIN = 0, OLD_ENCRYPTED = 1, STREAM_ENCRYPTED = 2;

 /** What kind of file this is, from its first bytes. */
 static int kind(File f) throws IOException {
  byte[] h = new byte[16];
  try (InputStream in = new FileInputStream(f)) { int n = 0; while (n < 16) { int k = in.read(h, n, 16 - n); if (k < 0) break; n += k; } }
  if (Arrays.equals(Arrays.copyOf(h, 8), DMAGIC3)) return STREAM_ENCRYPTED;
  return DriveBackup.isEncrypted(h) ? OLD_ENCRYPTED : PLAIN;
 }

 static ZipSource plain(File f) { return () -> new FileInputStream(f); }
 static ZipSource inMemory(byte[] zip) { return () -> new ByteArrayInputStream(zip); }

 /** The hint stored in an encrypted file's header. */
 static String hint(File f) {
  try (InputStream in = new FileInputStream(f)) { byte[] h = new byte[10]; if (in.read(h) < 10) return ""; int n = ((h[8] & 255) << 8) | (h[9] & 255); byte[] b = new byte[n]; return n > 0 && in.read(b) == n ? new String(b, "UTF-8") : ""; }
  catch (Exception e) { return ""; }
 }

 /** An encrypted file opened as a plain zip stream. Opening reads the first piece, so a wrong password throws here. */
 static ZipSource encrypted(File f, char[] pw) throws Exception {
  ZipSource s = () -> {
   InputStream in = new FileInputStream(f);
   try {
    byte[] h = new byte[10]; readFully(in, h);
    int n = ((h[8] & 255) << 8) | (h[9] & 255); if (n > 200) throw new IOException("Damaged backup");
    byte[] header = new byte[10 + n + 16]; System.arraycopy(h, 0, header, 0, 10);
    readFully(in, header, 10);
    return Chunks.decrypting(in, Chunks.key(pw, Arrays.copyOfRange(header, 10 + n, header.length)), header);
   } catch (Exception e) { in.close(); throw e; }
  };
  try (InputStream test = s.open()) { test.read(); }
  return s;
 }

 private static void readFully(InputStream in, byte[] b) throws IOException { readFully(in, b, 0); }
 private static void readFully(InputStream in, byte[] b, int from) throws IOException { for (int n = from; n < b.length; ) { int k = in.read(b, n, b.length - n); if (k < 0) throw new IOException("Damaged backup"); n += k; } }

 private static String safeName(ZipEntry ze) { String n = ze.getName(); return n.contains("..") || n.startsWith("/") ? null : n; }

 /** Reads the whole backup once, without changing anything. A wrong password, a damaged piece or a cut-off file throws. Returns null when there is no snapshot. */
 static Preview preview(ZipSource src) throws Exception {
  Preview p = new Preview();
  try (InputStream raw = src.open()) {
   Backup.CountIn in = new Backup.CountIn(raw);
   ZipInputStream z = new ZipInputStream(in); ZipEntry ze;
   while ((ze = z.getNextEntry()) != null) {
    String name = safeName(ze); if (name == null) continue;
    if (name.equals("snapshot.json")) p.data = Backup.preview(noClose(z));
    else if (name.startsWith("att/")) p.photos++;
   }
   byte[] sink = new byte[16384]; while (in.read(sink) >= 0) { }
  }
  return p.data == null ? null : p;
 }

 private static byte[] readLimited(InputStream in, long limit) throws IOException { ByteArrayOutputStream o = new ByteArrayOutputStream(); copy(in, o, limit); return o.toByteArray(); }

 /** Replaces the data from the zip, entry by entry. The snapshot is restored in one database transaction; photos are sealed one at a time. */
 static void apply(MainActivity a, ZipSource src) throws Exception {
  Store db = a.db; File dir = null; List<String> written = new ArrayList<>(); String list = "[]";
  try (InputStream raw = src.open()) {
   ZipInputStream z = new ZipInputStream(raw); ZipEntry ze;
   while ((ze = z.getNextEntry()) != null) {
    String name = safeName(ze); if (name == null) continue;
    if (name.equals("snapshot.json")) { Backup.restore(db, noClose(z), true); dir = freshPhotoDir(a, db); }
    else if (name.equals("attachments.json")) list = new String(readLimited(z, 10L * 1024 * 1024), StandardCharsets.UTF_8);
    else if (name.startsWith("att/") && dir != null) { String n = new File(name.substring(4)).getName(); PhotoVault.write(a, new File(dir, n), readLimited(z, PHOTO_LIMIT)); written.add(n); }
   }
   byte[] sink = new byte[16384]; while (raw.read(sink) >= 0) { }
  }
  if (dir != null) linkPhotos(db, dir, list, written);
  db.setPref("driveBackup", "1"); db.setPref("driveBackupErr", "0");
 }

 private static File freshPhotoDir(MainActivity a, Store db) {
  File dir = a.getExternalFilesDir("attachments"); if (dir != null) dir.mkdirs();
  if (dir != null) { File[] old = dir.listFiles(); if (old != null) for (File f : old) f.delete(); }
  db.removeAttachAll(); return dir;
 }

 private static void linkPhotos(Store db, File dir, String list, List<String> written) throws Exception {
  JSONArray rows = new JSONArray(list); Set<String> used = new HashSet<>();
  for (int i = 0; i < rows.length(); i++) {
   JSONObject row = rows.getJSONObject(i); String name = new File(row.getString("name")).getName();
   if (!written.contains(name)) continue;
   db.addAttach(row.getLong("tx"), new File(dir, name).getAbsolutePath()); used.add(name);
  }
  for (String n : written) if (!used.contains(n)) new File(dir, n).delete();
 }
}
