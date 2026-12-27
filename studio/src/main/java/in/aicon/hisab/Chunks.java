/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.io.*;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Encrypts a stream in 64 KB pieces so a big backup never has to sit in memory.
 * Layout: 4 random bytes, then pieces of [4-byte length][AES-256-GCM data + 16-byte tag].
 * Each piece has its own nonce (the 4 random bytes plus a counter) and the header as extra authenticated data. The last piece carries a "final" mark,
 * so a cut-off file, a reordered piece or a changed header all fail the check.
 */
final class Chunks {
 private Chunks() {}
 static final int SIZE = 64 * 1024, TAG = 16, ITERATIONS = 210000;

 static byte[] key(char[] password, byte[] salt) throws Exception {
  PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
  try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); } finally { spec.clearPassword(); }
 }

 private static Cipher cipher(boolean encrypt, byte[] key, byte[] prefix, long counter, byte[] header, boolean last) throws Exception {
  byte[] nonce = new byte[12]; System.arraycopy(prefix, 0, nonce, 0, 4);
  for (int i = 0; i < 8; i++) nonce[11 - i] = (byte) (counter >>> (8 * i));
  Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
  c.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
  c.updateAAD(header); c.updateAAD(new byte[]{(byte) (last ? 1 : 0)});
  return c;
 }

 /** Everything written is encrypted into out. Close it to write the final piece. The header must already be written by the caller. */
 static OutputStream encrypting(OutputStream out, byte[] key, byte[] header) throws IOException {
  final byte[] prefix = new byte[4]; new SecureRandom().nextBytes(prefix); out.write(prefix);
  return new OutputStream() {
   final byte[] buf = new byte[SIZE]; int n; long counter; boolean closed;
   @Override public void write(int b) throws IOException { write(new byte[]{(byte) b}, 0, 1); }
   @Override public void write(byte[] b, int off, int len) throws IOException {
    while (len > 0) { if (n == SIZE) piece(false); int k = Math.min(len, SIZE - n); System.arraycopy(b, off, buf, n, k); n += k; off += k; len -= k; }
   }
   private void piece(boolean last) throws IOException {
    try {
     byte[] ct = cipher(true, key, prefix, counter++, header, last).doFinal(buf, 0, n);
     out.write(new byte[]{(byte) (ct.length >>> 24), (byte) (ct.length >>> 16), (byte) (ct.length >>> 8), (byte) ct.length}); out.write(ct); n = 0;
    } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException("Could not encrypt", e); }
   }
   @Override public void close() throws IOException { if (closed) return; closed = true; piece(true); out.close(); }
  };
 }

 /** Reads and checks pieces one at a time. A wrong password, a damaged piece or a cut-off file throws an IOException. */
 static InputStream decrypting(InputStream source, byte[] key, byte[] header) throws IOException {
  final PushbackInputStream in = new PushbackInputStream(source, 1);
  final byte[] prefix = new byte[4]; readFully(in, prefix, 4, "Damaged backup");
  return new InputStream() {
   byte[] cur = new byte[0]; int at; long counter; boolean done;
   @Override public int read() throws IOException { byte[] one = new byte[1]; return read(one, 0, 1) < 0 ? -1 : one[0] & 255; }
   @Override public int read(byte[] b, int off, int len) throws IOException {
    while (at >= cur.length) { if (done) return -1; next(); }
    int k = Math.min(len, cur.length - at); System.arraycopy(cur, at, b, off, k); at += k; return k;
   }
   private void next() throws IOException {
    byte[] lenBytes = new byte[4]; readFully(in, lenBytes, 4, "Backup is cut off");
    int len = ((lenBytes[0] & 255) << 24) | ((lenBytes[1] & 255) << 16) | ((lenBytes[2] & 255) << 8) | (lenBytes[3] & 255);
    if (len < TAG || len > SIZE + TAG) throw new IOException("Damaged backup");
    byte[] ct = new byte[len]; readFully(in, ct, len, "Backup is cut off");
    int peek = in.read(); boolean last = peek < 0; if (!last) in.unread(peek);
    try { cur = cipher(false, key, prefix, counter++, header, last).doFinal(ct); } catch (Exception e) { throw new IOException("Wrong password or damaged backup", e); }
    at = 0; done = last;
   }
  };
 }

 private static void readFully(InputStream in, byte[] b, int n, String msg) throws IOException {
  for (int i = 0; i < n; ) { int k = in.read(b, i, n - i); if (k < 0) throw new IOException(msg); i += k; }
 }
}
