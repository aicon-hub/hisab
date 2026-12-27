/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import in.aicon.hisab.platform.Platform;

/** github build: Google Drive backup, in-app updates from GitHub, optional AI engine. */
final class Flavors {
 private Flavors() {}
 static void install() { Platform.install(new GithubBackup(), new AppUpdater(), new GithubLlm()); OcrEngine.alt = new MlKitOcr(); }
}
