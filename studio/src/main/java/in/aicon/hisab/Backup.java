/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;
import android.content.*;
import android.database.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Versioned, authenticated encrypted local backup. Password never persisted. */
final class Backup {
 static final byte[] MAGIC = {'H','I','S','A','B','2',0,1};
 static final int LIMIT=160*1024*1024, LEGACY_LIMIT=64*1024*1024, ITERATIONS=210000;
 static final String[] TABLES={"prefs","account","category","person","tx","budget","goal","recur","grp"};
 static byte[] crypt(byte[] input,char[] password,boolean encrypt) throws Exception {
  byte[] salt=new byte[16],nonce=new byte[12]; int off=0,len=input.length;
  if(encrypt){new SecureRandom().nextBytes(salt);new SecureRandom().nextBytes(nonce);}
  else { if(input.length<52 || input.length>LIMIT || !Arrays.equals(MAGIC,Arrays.copyOf(input,8)))throw new IOException("Not a Hisab encrypted backup");salt=Arrays.copyOfRange(input,8,24);nonce=Arrays.copyOfRange(input,24,36);off=36;len=input.length-36; }
  PBEKeySpec spec=new PBEKeySpec(password,salt,ITERATIONS,256);
  byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(encrypt?Cipher.ENCRYPT_MODE:Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));cipher.updateAAD(MAGIC);
  try {byte[] result=cipher.doFinal(input,off,len);if(!encrypt)return result;ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(MAGIC);out.write(salt);out.write(nonce);out.write(result);return out.toByteArray();}
  catch(javax.crypto.AEADBadTagException e){throw new IOException("Wrong password or damaged backup");}
  finally{Arrays.fill(key,(byte)0);}
 }
 static final byte[] MAGIC3 = {'H','I','S','A','B','3',0,1};

 /** Writes every table as JSON one row at a time into out. Stops with an error past the size limit. */
 static void snapshotTo(Store db, OutputStream out) throws Exception {
  OutputStream limited = new FilterOutputStream(out) {
   long n;
   @Override public void write(int b) throws IOException { if (++n > LIMIT - 100) throw new IOException("Backup too large"); out.write(b); }
   @Override public void write(byte[] b, int off, int len) throws IOException { if ((n += len) > LIMIT - 100) throw new IOException("Backup too large"); out.write(b, off, len); }
   @Override public void close() { }
  };
  android.util.JsonWriter w = new android.util.JsonWriter(new OutputStreamWriter(limited, StandardCharsets.UTF_8));
  Db d = db.getReadableDatabase(); d.beginTransaction();
  try {
   w.beginObject(); w.name("format").value(3);
   for (String table : TABLES) writeTable(d, w, table);
   w.endObject(); w.close();
  } finally { d.endTransaction(); }
 }

 /** The snapshot as bytes. Only for small data and tests; the app itself streams. */
 static byte[] snapshot(Store db) throws Exception {
  ByteArrayOutputStream bos = new ByteArrayOutputStream(1 << 20);
  snapshotTo(db, bos);
  return bos.toByteArray();
 }

 /** Header (magic and salt), then the snapshot encrypted piece by piece. Memory use stays small at any size. */
 static void exportEncrypted(Store db, char[] password, OutputStream out) throws Exception {
  byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
  byte[] header = new byte[24]; System.arraycopy(MAGIC3, 0, header, 0, 8); System.arraycopy(salt, 0, header, 8, 16);
  out.write(header);
  try (OutputStream enc = Chunks.encrypting(out, Chunks.key(password, salt), header)) { snapshotTo(db, enc); }
 }

 /** The plain snapshot inside an encrypted backup. The newer layout is decrypted as a stream; the older one (HISAB2) is read whole, as before. */
 static InputStream openEncrypted(InputStream in, char[] password) throws Exception {
  byte[] magic = new byte[8]; int got = 0;
  while (got < 8) { int k = in.read(magic, got, 8 - got); if (k < 0) throw new IOException("Not a Hisab encrypted backup"); got += k; }
  if (Arrays.equals(MAGIC3, magic)) {
   byte[] header = new byte[24]; System.arraycopy(magic, 0, header, 0, 8);
   for (int n = 8; n < 24; ) { int k = in.read(header, n, 24 - n); if (k < 0) throw new IOException("Damaged backup"); n += k; }
   return Chunks.decrypting(in, Chunks.key(password, Arrays.copyOfRange(header, 8, 24)), header);
  }
  if (!Arrays.equals(MAGIC, magic)) throw new IOException("Not a Hisab encrypted backup");
  // The old layout has one tag over the whole file, and the platform's GCM holds plaintext until that tag checks out, so this one is read whole. It is capped lower and says so rather than running out of memory.
  ByteArrayOutputStream all = new ByteArrayOutputStream(); all.write(magic);
  byte[] buf = new byte[8192]; int n;
  while ((n = in.read(buf)) > 0) { all.write(buf, 0, n); if (all.size() > LEGACY_LIMIT) throw new IOException("This backup was made by an older version of Hisab and is too large to open on this phone"); }
  return new ByteArrayInputStream(crypt(all.toByteArray(), password, false));
 }

 /** What a backup holds, read without changing anything. Reading it to the end also proves the password and every piece are good. */
 static final class Preview { long entries, people, accounts; String first = "", last = ""; long fileBytes; }

 static Preview preview(InputStream plain) throws Exception {
  Preview p = new Preview(); int format = -1; boolean sawTx = false;
  android.util.JsonReader r = new android.util.JsonReader(new InputStreamReader(plain, StandardCharsets.UTF_8));
  r.beginObject();
  while (r.hasNext()) {
   String name = r.nextName();
   if (name.equals("format")) format = r.nextInt();
   else if (name.equals("tx")) { previewTx(r, p); sawTx = true; }
   else if (name.equals("person") || name.equals("account")) { long n = countRows(r); if (name.equals("person")) p.people = n; else p.accounts = n; }
   else r.skipValue();
  }
  r.endObject();
  if ((format != 2 && format != 3) || !sawTx) throw new IOException("Unsupported backup version");
  byte[] sink = new byte[8192]; while (plain.read(sink) >= 0) { }
  return p;
 }

 private static long countRows(android.util.JsonReader r) throws IOException { long n = 0; r.beginArray(); while (r.hasNext()) { r.skipValue(); n++; } r.endArray(); return n; }

 private static void previewTx(android.util.JsonReader r, Preview p) throws IOException {
  r.beginArray();
  while (r.hasNext()) {
   String day = ""; long deleted = 0; r.beginObject();
   while (r.hasNext()) {
    String col = r.nextName();
    if (col.equals("day") && r.peek() == android.util.JsonToken.STRING) day = r.nextString();
    else if (col.equals("deleted") && r.peek() == android.util.JsonToken.NUMBER) deleted = r.nextLong();
    else r.skipValue();
   }
   r.endObject();
   if (deleted != 0) continue;
   p.entries++;
   if (!day.isEmpty() && (p.first.isEmpty() || day.compareTo(p.first) < 0)) p.first = day;
   if (!day.isEmpty() && day.compareTo(p.last) > 0) p.last = day;
  }
  r.endArray();
 }

 /** Counts the bytes read from the file, so the preview can show its size. */
 static final class CountIn extends FilterInputStream {
  long n; CountIn(InputStream in) { super(in); }
  @Override public int read() throws IOException { int b = super.read(); if (b >= 0) n++; return b; }
  @Override public int read(byte[] b, int off, int len) throws IOException { int k = super.read(b, off, len); if (k > 0) n += k; return k; }
 }

 private static void writeTable(Db d, android.util.JsonWriter w, String table) throws IOException {
  w.name(table).beginArray();
  try (Cursor c = d.rawQuery("SELECT * FROM " + table, null)) {
   while (c.moveToNext()) {
    w.beginObject();
    for (int i = 0; i < c.getColumnCount(); i++) {
     if (c.getType(i) == Cursor.FIELD_TYPE_INTEGER) w.name(c.getColumnName(i)).value(c.getLong(i));
     else if (c.getString(i) != null) w.name(c.getColumnName(i)).value(c.getString(i));
    }
    w.endObject();
   }
  }
  w.endArray();
 }

 /** Replaces everything from a snapshot, reading it as a stream. Any problem rolls the whole change back. */
 static void restore(Store db, byte[] data) throws Exception {
  if (data.length > LIMIT) throw new IOException("Backup too large");
  restore(db, new ByteArrayInputStream(data), true);
 }

 /** resetSwitches is true for a restore of someone's backup (SMS and reminders go off). An undo passes false, so settings come back exactly as they were. */
 static void restore(Store db, InputStream in, boolean resetSwitches) throws Exception {
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   Map<Long, String> before = fingerprints(d);
   readSnapshot(d, in);
   checkRestored(db);
   /* A backup carries entries, not photos, and a restored entry keeps its id. So an attach row can end up naming an
      entry from a different ledger. It is unlinked only when the entry at that id is not the same entry any more:
      restoring his own backup on the same phone brings back the same rows, so his receipt photos stay attached. The
      files are never deleted, because a restore must not destroy a photo the user took. Undo passes
      resetSwitches=false and keeps every row. */
   if (resetSwitches) unlinkForeignPhotos(d, before);
   if (resetSwitches) { db.setPref("lastBackupAt", "0"); db.setPref("smsEnabled", "0"); db.setPref("remind", "0"); }
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }

 /** What each entry looked like before a restore, so a photo row can be told apart from another ledger's photo. */
 private static Map<Long, String> fingerprints(Db d) {
  Map<Long, String> m = new HashMap<>();
  try (Cursor c = d.rawQuery("SELECT id, day, amount, note FROM tx", null)) { while (c.moveToNext()) m.put(c.getLong(0), one(d, c.getLong(0))); }
  return m;
 }

 private static String one(Db d, long id) {
  try (Cursor c = d.rawQuery("SELECT day, amount, note FROM tx WHERE id=?", new String[]{"" + id})) {
   return c.moveToFirst() ? c.getString(0) + "|" + c.getLong(1) + "|" + c.getString(2) : null;
  }
 }

 /** Unlinks a photo row only when the entry it names is not the entry that was there before the restore. */
 private static void unlinkForeignPhotos(Db d, Map<Long, String> before) {
  List<Long> drop = new ArrayList<>();
  try (Cursor c = d.rawQuery("SELECT DISTINCT tx FROM attach", null)) {
   while (c.moveToNext()) {
    long tx = c.getLong(0);
    String now = one(d, tx);
    if (now == null) continue;                       /* the entry is gone: an orphan row, harmless, ids only grow */
    String was = before.get(tx);
    if (was == null || !was.equals(now)) drop.add(tx);   /* another ledger's entry sits on that id now */
   }
  }
  for (long tx : drop) d.delete("attach", "tx=?", new String[]{"" + tx});
 }

 private static void readSnapshot(Db d, InputStream in) throws Exception {
  android.util.JsonReader r = new android.util.JsonReader(new InputStreamReader(in, StandardCharsets.UTF_8));
  Set<String> seen = new HashSet<>(); int format = -1;
  r.beginObject();
  while (r.hasNext()) {
   String name = r.nextName();
   if (name.equals("format")) format = r.nextInt();
   else if (Arrays.asList(TABLES).contains(name)) { readTable(d, r, name, format); seen.add(name); }
   else r.skipValue();
  }
  r.endObject();
  byte[] sink = new byte[8192]; while (in.read(sink) >= 0) { }
  if (format != 2 && format != 3) throw new IOException("Unsupported backup version");
  /* A format-2 backup was written before groups existed, so it carries no grp table and the ledger simply has no
     groups. Every other table must still be there, and a format-3 backup must carry all of them. */
  java.util.List<String> required = new java.util.ArrayList<>();
  for (String t : TABLES) if (!(format == 2 && t.equals("grp"))) required.add(t);
  if (seen.size() != required.size()) throw new IOException("Incomplete backup");
 }


 static final int MAX_ROWS = 600000;

 private static void readTable(Db d, android.util.JsonReader r, String table, int format) throws Exception {
  Set<String> cols = new HashSet<>();
  try (Cursor c = d.rawQuery("SELECT * FROM " + table + " LIMIT 0", null)) { Collections.addAll(cols, c.getColumnNames()); }
  /* A format-2 backup was written before groups existed, so its entries carry no grp column. The column has a
     default of 0, which is exactly "in no group", so the row is taken as it was saved. */
  Set<String> optional = new HashSet<>();
  if (format == 2 && table.equals("tx")) optional.add("grp");
  d.delete(table, null, null);
  int rows = 0; r.beginArray();
  while (r.hasNext()) {
   if (++rows > MAX_ROWS) throw new IOException("Too many entries");
   ContentValues v = readRow(r, cols, optional);
   d.insertOrThrow(table, null, v);
  }
  r.endArray();
 }

 private static ContentValues readRow(android.util.JsonReader r, Set<String> cols, Set<String> optional) throws Exception {
  ContentValues v = new ContentValues(); int count = 0;
  r.beginObject();
  while (r.hasNext()) {
   String col = r.nextName(); count++;
   if (!cols.contains(col)) throw new IOException("Invalid record");
   android.util.JsonToken t = r.peek();
   if (t == android.util.JsonToken.NUMBER) v.put(col, readNumber(r));
   else if (t == android.util.JsonToken.STRING) { String s = r.nextString(); if (s.length() >= 3000000) throw new IOException("Invalid record"); v.put(col, s); }
   else throw new IOException("Invalid record");
  }
  r.endObject();
  if (count != cols.size() - optional.size()) throw new IOException("Incomplete record");
  return v;
 }

 private static long readNumber(android.util.JsonReader r) throws IOException {
  try { return r.nextLong(); } catch (NumberFormatException e) { return (long) r.nextDouble(); }
 }

 /** Checks the restored data with queries, so it does not load every entry into memory. */
 private static void checkRestored(Store db) throws Exception {
  Db d = db.getWritableDatabase();
  /* Every row, trashed ones included: the Trash screen shows those dates, so a bad one must be refused here, where the restore can still be rolled back. */
  try (Cursor c = d.rawQuery("SELECT day FROM tx", null)) { while (c.moveToNext()) { try { java.time.LocalDate.parse(c.getString(0)); } catch (Exception e) { throw new IOException("Invalid entry date"); } } }
  String bad = "SELECT COUNT(*) FROM tx WHERE deleted=0 AND (kind NOT IN ('expense','income','transfer','lent','borrowed','repay_in','repay_out') OR amount<=0 OR amount>999999999999 OR account NOT IN (SELECT id FROM account) OR (kind='transfer' AND (dest NOT IN (SELECT id FROM account) OR dest=account)))";
  try (Cursor c = d.rawQuery(bad, null)) { if (c.moveToFirst() && c.getLong(0) > 0) throw new IOException("Invalid entry"); }
   // Validate dates, kinds, amounts and references before committing any replacement.
   for(Store.Rec r:db.recurring()){java.time.LocalDate.parse(r.next);if(db.account(r.account)==null||r.amount<=0)throw new IOException("Invalid repeat");}
   if(db.accounts().isEmpty())throw new IOException("No accounts in backup");
   for(Store.Cat c:db.categories(null))if(!Arrays.asList("income","expense").contains(c.kind)||c.name.length()>250||!Icons.P.containsKey(c.icon))throw new IOException("Invalid category");
   for(Store.Acc ac:db.accounts())if(!Arrays.asList("cash","bank","card","wallet").contains(ac.kind)||ac.name.length()>250||Math.abs(ac.opening)>999999999999L)throw new IOException("Invalid account");
   for(Store.Person p:db.people())if(p.name.length()>250||p.phone.length()>40)throw new IOException("Invalid person");
   for(Store.Goal g:db.goals())if(g.target<=0||g.saved<0||g.target>999999999999L||g.saved>999999999999L||!Icons.P.containsKey(g.icon))throw new IOException("Invalid goal");
   String[][] enums={{"appearance","System","System,Light,Dark"},{"font","Inter","Inter,System,Lora,Poppins"},{"currency","INR",String.join(",",Fmt.CURRENCIES)},{"grouping","Indian","Indian,International,None"},{"accent","Lime",String.join(",",Ui.ACCENT_NAMES)}};
   for(String[] en:enums)if(!Arrays.asList(en[2].split(",")).contains(db.pref(en[0],en[1])))throw new IOException("Invalid setting");
   int minute=Integer.parseInt(db.pref("remindAt","1230"));if(minute<0||minute>1439)throw new IOException("Invalid reminder");Long.parseLong(db.pref("lastAcc","0"));
 }
 static byte[] read(InputStream in) throws Exception {if(in==null)throw new IOException("File unavailable");try(InputStream src=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=src.read(buf))!=-1){if(out.size()+n>LIMIT)throw new IOException("File too large");out.write(buf,0,n);}return out.toByteArray();}}
 /** Plain-words strength for the backup password. The rule is advice, not a gate: eight characters is still the minimum. */
 static String strength(String p) {
  if (p == null || p.isEmpty()) return "";
  boolean digit = false, symbol = false;
  for (int i = 0; i < p.length(); i++) { char ch = p.charAt(i); if (Character.isDigit(ch)) digit = true; else if (!Character.isLetter(ch) && !Character.isWhitespace(ch)) symbol = true; }
  if (p.length() < 12) return "Weak: 12 or more characters is much better";
  return digit || symbol ? "Strong password" : "Fair: add a number or a symbol";
 }

 static void password(MainActivity a,boolean exporting){
  LinearLayout c=Sheets.sheetBody(a,exporting?"Encrypted backup":"Restore backup");c.addView(Ui.text(a,exporting?"Choose a password of at least 8 characters. It is not saved and cannot be recovered. Backup includes entries, people, settings and profile photo.":"Select a Hisab .hisab file and enter its password. Restore replaces all local data only after the file is verified. Keep a backup first.",14,Ui.muted,false));
  EditText pass=Sheets.field(a,"Password","",android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);c.addView(pass,Ui.lpm(-1,-2,0,16,0,0));
  /* Feedback on the password as it is typed. The eight-character minimum and old backups are unchanged. */
  TextView hint=Ui.text(a,"",12,Ui.muted,false);if(exporting){c.addView(hint,Ui.lpm(-1,-2,0,6,0,0));pass.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int st,int n,int a2){}
   public void onTextChanged(CharSequence s,int st,int b,int c2){}
   public void afterTextChanged(android.text.Editable e){hint.setText(L.t(strength(e.toString())));}
  });}
  EditText confirm=Sheets.field(a,"Repeat password","",android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);if(exporting)c.addView(confirm,Ui.lpm(-1,-2,0,10,0,0));
  TextView go=Ui.button(a,exporting?"Choose where to save":"Choose backup file",true);c.addView(go,Ui.lpm(-1,-2,0,16,0,0));MainActivity.Layer[] layer=new MainActivity.Layer[1];
  Ui.tap(go,()->{String p=pass.getText().toString();if(p.length()<8||(exporting&&!p.equals(confirm.getText().toString()))){a.toast(exporting?"Use 8+ characters and matching passwords":"Enter the backup password",null);return;}char[] secret=p.toCharArray();pass.setText(L.t(""));confirm.setText(L.t(""));a.close(layer[0]);
   Intent i=new Intent(exporting?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType(exporting?"application/octet-stream":"*/*").addCategory(Intent.CATEGORY_OPENABLE);if(exporting)i.putExtra(Intent.EXTRA_TITLE,"Hisab-"+java.time.LocalDate.now()+".hisab");
   a.request(i,result->{if(result.getData()==null){Arrays.fill(secret,'\0');return;}BackupFlow.run(a,exporting,result.getData(),secret);});
  });layer[0]=Sheets.show(a,c);
 }
}
