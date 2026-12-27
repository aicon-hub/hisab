/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.platform;

import in.aicon.hisab.MainActivity;

/**
 * In-app self-update from Hisab's own GitHub releases.
 * github: checks api.github.com, downloads the APK, checks its SHA-256 and hands it to the installer.
 * foss: no update checker and no install permission, because the store that ships it does the updating.
 */
public interface AppUpdateProvider {
 /** True when this build can update itself. */
 boolean canUpdate();
 /** Asks GitHub for the newest release and offers it when it is newer than this build. */
 void checkAndOffer(MainActivity a);
}
