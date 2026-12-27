/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.File;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** A finished download whose marker was lost is adopted after one checksum check instead of being fetched again. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class MarkerRepairTest {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); }
 @After public void stop() { AiModels.hasher = AiModels::sha256Quiet; AiEngine.backend = AiEngine.JNI; }

 @Test public void strandedModelWithMatchingChecksumIsAdopted() throws Exception {
  AiModels.M m = AiModels.ALL[2];
  AiModels.delete(a, m);
  File f = AiModels.file(a, m); f.getParentFile().mkdirs(); f.createNewFile();
  assertFalse(AiModels.installed(a, m));
  AiModels.hasher = file -> m.sha;
  assertTrue(AiModels.adopt(a, m));
  assertTrue(AiModels.installed(a, m));
  assertTrue(f.isFile());
 }

 @Test public void strandedModelThatDoesNotMatchIsRemoved() throws Exception {
  AiModels.M m = AiModels.ALL[2];
  AiModels.delete(a, m);
  File f = AiModels.file(a, m); f.getParentFile().mkdirs(); f.createNewFile();
  AiModels.hasher = file -> "not-the-hash";
  assertFalse(AiModels.adopt(a, m));
  assertFalse(f.isFile());
  assertFalse(AiModels.installed(a, m));
 }

 @Test public void strandedEngineWithMatchingChecksumIsAdopted() throws Exception {
  File f = AiEngine.file(a); f.getParentFile().mkdirs(); f.createNewFile();
  new File(f.getPath() + ".ok").delete();
  AiEngine.backend = AiEngine.JNI;
  assertFalse(AiEngine.installed(a));
  AiModels.hasher = file -> AiEngine.SHAS[AiEngine.variant()];
  assertTrue(AiEngine.adopt(a));
  assertTrue(AiEngine.installed(a));
  assertTrue(f.isFile());
 }

 @Test public void anInstalledFileIsNeverHashedAgain() throws Exception {
  AiModels.M m = AiModels.ALL[2];
  AiModels.delete(a, m);
  File f = AiModels.file(a, m); f.getParentFile().mkdirs(); f.createNewFile();
  AiModels.mark(a, m);
  AiModels.hasher = file -> { throw new AssertionError("an installed model must not be hashed again"); };
  assertFalse(AiModels.adopt(a, m));
  assertTrue(AiModels.installed(a, m));
 }
}
