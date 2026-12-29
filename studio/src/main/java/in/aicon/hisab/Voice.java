/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

/** Voice typing for the quick-add bar. Audio goes to the phone's own speech service; Hisab keeps nothing. */
final class Voice {
 private Voice() {}
 interface Heard { void onText(String s); }

 static void listen(final MainActivity a, final Heard cb) { listen(a, cb, null); }

 /** Mic tap: asks for the microphone first when needed, and starts listening as soon as it is granted, with no second tap. */
 static void tap(final MainActivity a, final Heard cb, final java.util.function.Consumer<Boolean> active) {
  if (a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
   a.afterMic = () -> listen(a, cb, active); if (active != null) active.accept(false); a.requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 6); return;
  }
  listen(a, cb, active);
 }

 /** True when a sheet is the top layer, which is where a stray voice error must not be shown. */
 static boolean sheetIsOpen(MainActivity a) { return a != null && !a.layers.isEmpty() && a.layers.get(a.layers.size() - 1).sheet; }

 /** The reason a recogniser stopped, in plain words with its Android error code, so a failure can be told apart. */
 static String errorText(int code, boolean ml) {
  String why;
  switch (code) {
   case SpeechRecognizer.ERROR_NO_MATCH: why = "Could not understand that. Say it again, a little slower"; break;
   case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: why = "Heard nothing. Tap the mic and speak at once"; break;
   case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: why = "Microphone permission is off. Allow it in App info"; break;
   case SpeechRecognizer.ERROR_NETWORK: case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: why = "No internet for voice typing. Download the offline pack for this language in Google voice typing settings"; break;
   case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: why = "Voice typing is busy. Try again in a moment"; break;
   case SpeechRecognizer.ERROR_SERVER: case SpeechRecognizer.ERROR_SERVER_DISCONNECTED: why = "The voice service did not answer"; break;
   case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED: case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE: why = "This language is not installed for voice typing. Add it in Google voice typing settings"; break;
   case SpeechRecognizer.ERROR_AUDIO: why = "The microphone could not record"; break;
   case SpeechRecognizer.ERROR_CLIENT: why = "Voice typing could not start"; break;
   default: why = "Voice typing stopped";
  }
  return L.t(why) + " (error " + code + ")";
 }

 static void listen(final MainActivity a, final Heard cb, final java.util.function.Consumer<Boolean> active) {
  if (!SpeechRecognizer.isRecognitionAvailable(a)) { a.toast("No voice typing on this phone. Turn on Google voice typing in Android settings, or type instead.", null); return; }
  try {
   final SpeechRecognizer sr = SpeechRecognizer.createSpeechRecognizer(a);
   Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, L.isMl() ? "ml-IN" : "en-IN")
    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
   final boolean ml = L.isMl();
   sr.setRecognitionListener(new RecognitionListener() {
    @Override public void onResults(Bundle r) { sr.destroy(); if (active != null) active.accept(false); ArrayList<String> m = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); if (m != null && !m.isEmpty()) cb.onText(m.get(0)); else a.toast("Could not hear that", null); }
    @Override public void onError(int e) { sr.destroy(); if (active != null) active.accept(false);
     /* A recogniser that was started elsewhere can fail after a sheet has opened. Its error is not about the sheet,
        so it is dropped rather than painted over whatever the person is looking at now. */
     if (!sheetIsOpen(a)) a.toast(errorText(e, ml), null); }
    @Override public void onReadyForSpeech(Bundle p) { if (active != null) active.accept(true); a.toast("Listening...", null); }
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float v) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onPartialResults(Bundle p) {}
    @Override public void onEvent(int t, Bundle p) {}
   });
   sr.startListening(i);
  } catch (Exception e) { a.toast("Voice typing could not start (" + e.getClass().getSimpleName() + ")", null); }
 }
}
