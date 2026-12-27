/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.platform;

/**
 * Whether this build may download and run the optional AI engine (a native .so, llama.cpp, MIT).
 * github: yes, as an optional download from Hisab's own release.
 * foss: no downloaded native code at all, so F-Droid scanners pass. The built-in quick answers keep working.
 */
public interface LlmEngineProvider {
 boolean downloadAllowed();
 /** One line explaining the situation, shown where the engine card would be. */
 String note();
}
