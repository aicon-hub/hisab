/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

/** The foss build runs no downloaded native code, so F-Droid scanners pass. Hisab's built-in quick answers keep working. */
final class FossLlm implements in.aicon.hisab.platform.LlmEngineProvider {
 public boolean downloadAllowed() { return false; }
 public String note() { return "This build does not download the AI engine, because it runs native code Hisab would fetch from the internet. Hisab's built-in quick answers still work, and the full model chat is in the github build."; }
}
