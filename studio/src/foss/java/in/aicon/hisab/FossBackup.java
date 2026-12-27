/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import in.aicon.hisab.platform.CloudBackupProvider;

/** The foss build has no Google Drive backup and no Play Services. Encrypted local backup and CSV/PDF export are unaffected. */
final class FossBackup implements CloudBackupProvider {
 public boolean available(Context c) { return false; }
 public boolean enabled(Store db) { return false; }
 public String toggleValue(Store db) { return "Off"; }
 public void toggle(MainActivity a) { }
 public String backupNowValue(Store db) { return ""; }
 public void backupNow(MainActivity a, boolean quiet) { }
 public void restoreNow(MainActivity a) { }
 public boolean images(Store db) { return false; }
 public void imagesSwitch(MainActivity a) { }
 public boolean encrypted(Store db) { return false; }
 public void encryptSwitch(MainActivity a) { }
 public void openLimits(MainActivity a) { }
 public void auto(MainActivity a) { }
 public void clearCache(Context c) { }
 public void dataChanged(Store db) { }
 public void signIn(MainActivity a, Runnable onSignedIn) { }
 public String givenName(Context c) { return null; }
 public String photoUrl(Context c) { return null; }
}
