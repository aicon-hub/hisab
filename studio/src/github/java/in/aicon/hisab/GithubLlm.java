/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

/** The github build may download the optional AI engine (llama.cpp, MIT) from Hisab's own release. */
final class GithubLlm implements in.aicon.hisab.platform.LlmEngineProvider {
 public boolean downloadAllowed() { return true; }
 public String note() { return ""; }
}
