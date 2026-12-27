/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import in.aicon.hisab.platform.Platform;

/** foss build: no Google, no self-update, no downloaded native code. Everything else is the same code. */
final class Flavors {
 private Flavors() {}
 static void install() { Platform.install(new FossBackup(), new FossUpdate(), new FossLlm()); }
}
