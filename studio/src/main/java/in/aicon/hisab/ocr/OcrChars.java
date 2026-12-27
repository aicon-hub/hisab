/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.ocr;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * The PP-OCRv6 character table, shipped inside the APK as an asset (about 73 KB) so it can never fail to download.
 * Class 0 is the CTC blank; the shipped table has 18708 characters and the model adds one more class for a space,
 * which makes 18710 classes, the same number the model outputs.
 */
public final class OcrChars {
 private OcrChars() {}
 private static String[] table;

 public static synchronized String[] get(Context c) throws Exception {
  if (table != null) return table;
  java.util.ArrayList<String> lines = new java.util.ArrayList<>(18800);
  try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("ppocrv6_dict.txt"), "UTF-8"))) {
   String l;
   while ((l = r.readLine()) != null) lines.add(l);
  }
  String[] t = new String[lines.size() + 2];
  t[0] = "";
  for (int i = 0; i < lines.size(); i++) t[i + 1] = lines.get(i);
  t[t.length - 1] = " ";
  table = t;
  return table;
 }
}
