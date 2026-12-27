/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import in.aicon.hisab.platform.CloudBackupProvider;

/** Google Drive backup, as shipped in the github build. Everything here is the existing DriveBackup code, unchanged. */
final class GithubBackup implements CloudBackupProvider {
 /** Test seam: Robolectric has no Google Play Services, so a test that renders the Drive rows sets this. Always false in a real build. */
 static boolean testAvailable = false;
 public boolean available(Context c) { return testAvailable || DriveBackup.playReady(c); }
 public boolean enabled(Store db) { return DriveBackup.enabled(db); }
 public String toggleValue(Store db) { return DriveBackup.toggleValue(DriveBackup.enabled(db), DriveBackup.account(db)); }
 public void toggle(MainActivity a) { DriveBackup.toggle(a); }
 public String backupNowValue(Store db) { return DriveBackup.backupNowValue(DriveBackup.lastBackupAt(db), DriveBackup.errorAt(db)); }
 public void backupNow(MainActivity a, boolean quiet) { DriveBackup.backupNow(a, quiet); }
 public void restoreNow(MainActivity a) { DriveBackup.restoreNow(a); }
 public boolean images(Store db) { return DriveBackup.images(db); }
 public void imagesSwitch(MainActivity a) { DriveBackup.imagesSwitch(a); }
 public boolean encrypted(Store db) { return DriveBackup.encrypted(db); }
 public void encryptSwitch(MainActivity a) { DriveBackup.encryptSwitch(a); }

 public void openLimits(MainActivity a) {
  Store db = a.db;
  Kit.page(a, "Backup limits", null, null, vc -> {
   Privacy.toggle(a, vc, "Upload on Wi-Fi only", "driveWifiOnly", false, () -> { });
   vc.addView(Ui.text(a, "Automatic uploads wait at least " + DrivePolicy.gapMin(db) + " minutes between each other and stop after " + DrivePolicy.cap(db) + " a day. Anything blocked goes up the next time Hisab opens or closes. Back up now is never limited.", 13, Ui.muted, false));
  });
 }

 public void auto(MainActivity a) { DriveBackup.auto(a); }
 public void clearCache(Context c) { DriveStream.deleteCache(c); }
 public void dataChanged(Store db) { DriveBackup.dataChanged(db); }

 public void signIn(MainActivity a, Runnable onSignedIn) {
  Store db = a.db;
  if (!DriveBackup.playReady(a)) { a.toast("Google Play services is needed for Drive backup. You can skip for now", null); return; }
  com.google.android.gms.auth.api.signin.GoogleSignInAccount acc = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(a);
  if (acc == null || !com.google.android.gms.auth.api.signin.GoogleSignIn.hasPermissions(acc, new com.google.android.gms.common.api.Scope(DriveBackup.SCOPE))) {
   a.toast("Opening Google sign-in...", null);
   a.request(com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(a, DriveBackup.options()).getSignInIntent(), result ->
    com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result)
     .addOnSuccessListener(x -> {
      db.setPref("driveBackup", "1"); db.setPref("driveBackupAcc", x.getEmail() == null ? "" : x.getEmail()); db.setPref("driveBackupErr", "0");
      onSignedIn.run(); a.refresh(); DriveBackup.backupNow(a, false);
     })
     .addOnFailureListener(e -> a.toast("Sign-in did not complete. You can retry or skip", null)),
    () -> a.toast("Sign-in cancelled. You can retry or skip", null));
  } else {
   db.setPref("driveBackup", "1"); db.setPref("driveBackupAcc", acc.getEmail() == null ? "" : acc.getEmail()); db.setPref("driveBackupErr", "0");
   onSignedIn.run(); a.refresh(); DriveBackup.backupNow(a, false);
  }
 }

 public String givenName(Context c) {
  try {
   com.google.android.gms.auth.api.signin.GoogleSignInAccount acc = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(c);
   if (acc != null && acc.getGivenName() != null && !acc.getGivenName().trim().isEmpty()) return acc.getGivenName().trim();
  } catch (Throwable ignored) { }
  return null;
 }

 public String photoUrl(Context c) {
  try {
   if (!(c instanceof MainActivity)) return null;
   Store db = ((MainActivity) c).db;
   if (!DriveBackup.enabled(db)) return null;
   com.google.android.gms.auth.api.signin.GoogleSignInAccount acc = com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(c);
   if (acc == null || acc.getPhotoUrl() == null) return null;
   return acc.getPhotoUrl().toString();
  } catch (Throwable ignored) { return null; }
 }
}
