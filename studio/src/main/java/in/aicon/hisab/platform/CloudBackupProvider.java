/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.platform;

import android.content.Context;
import in.aicon.hisab.MainActivity;
import in.aicon.hisab.Store;

/**
 * The one seam between shared code and Google Drive backup.
 * github: Google sign-in plus the hidden app-data folder in the user's own Drive.
 * foss: nothing behind it, so the Google rows never appear and no Play Services class is ever loaded.
 */
public interface CloudBackupProvider {
 /** True when this build can offer Drive backup at all (Play Services present and the build allows it). */
 boolean available(Context c);
 boolean enabled(Store db);
 String toggleValue(Store db);
 void toggle(MainActivity a);
 String backupNowValue(Store db);
 void backupNow(MainActivity a, boolean quiet);
 void restoreNow(MainActivity a);
 boolean images(Store db);
 void imagesSwitch(MainActivity a);
 boolean encrypted(Store db);
 void encryptSwitch(MainActivity a);
 /** Opens the limits page (Wi-Fi only, gap between uploads, daily cap). */
 void openLimits(MainActivity a);
 /** Called when the app goes to the background: upload anything still waiting. */
 void auto(MainActivity a);
 /** Drops leftover cache files from an interrupted backup or restore. */
 void clearCache(Context c);
 /** Called on every write: mirror the change when automatic backup is on. */
 void dataChanged(Store db);
 /** The first-run Google sign-in. onSignedIn runs on the UI thread after a successful sign-in. */
 void signIn(MainActivity a, Runnable onSignedIn);
 /** The Google given name, or null when there is no account or this build has no Google. */
 String givenName(Context c);
 /** The Google profile photo URL, or null. */
 String photoUrl(Context c);
}
