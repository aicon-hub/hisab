package in.aicon.hisab;

import org.junit.Test;

import java.io.File;

import static org.junit.Assert.*;

/** Backgrounds: slot names, the shipped set, and the out-of-the-box choice. */
public class BgTest {

 @Test public void slotsRoundTrip() {
  assertEquals("bg01", Bg.slot(0));
  assertEquals("bg22", Bg.slot(21));
  assertEquals(0, Bg.index("bg01"));
  assertEquals(21, Bg.index("bg22"));
  assertEquals(-1, Bg.index("bg00"));
  assertEquals(-1, Bg.index("bg23"));
  assertEquals(-1, Bg.index("nope"));
  assertEquals(-1, Bg.index(null));
  assertEquals("", Bg.name("nope"));
 }

 @Test public void everySlotHasAName() {
  for (int i = 0; i < Bg.COUNT; i++) {
   String n = Bg.name(Bg.slot(i));
   assertFalse("slot " + i + " has no name", n.isEmpty());
  }
  assertEquals("Dune Lines", Bg.name("bg20"));
  assertEquals("Sand Arch", Bg.name("bg22"));
 }

 /** All 22 images ship in the APK as assets, 720x1560 WebP, and none of them is missing. */
 @Test public void allTwentyTwoImagesShip() {
  int total = 0;
  for (int i = 0; i < Bg.COUNT; i++) {
   File f = new File("src/main/assets/bg/" + Bg.slot(i) + ".webp");
   assertTrue("missing " + f, f.isFile());
   assertTrue("suspiciously small " + f, f.length() > 1024);
   total += f.length();
  }
  assertTrue("the whole set stays under 2 MB, was " + total, total < 2 * 1024 * 1024);
 }

 /** The default is a textured image, so the glass has edges to bend on a fresh install. */
 @Test public void defaultBackgroundIsTextured() {
  String[] textured = {"bg11", "bg13", "bg14", "bg15", "bg16", "bg17", "bg18", "bg19", "bg20", "bg22"};
  boolean found = false;
  for (String s : textured) if (s.equals(Bg.DEFAULT_SLOT)) found = true;
  assertTrue("default background must be one of the textured set, was " + Bg.DEFAULT_SLOT, found);
 }

 @Test public void defaultAndPhotoAreNotSlots() {
  assertEquals(-1, Bg.index(Bg.DEFAULT));
  assertEquals(-1, Bg.index(Bg.PHOTO));
  assertEquals("bg01", Bg.slot(0));
 }
}
