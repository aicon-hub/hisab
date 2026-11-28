# Hisab R8 rules. Used only when HISAB_R8=1. Not tested on a phone.
# The AI engine library is loaded at run time and binds to these exact names.
-keep class in.aicon.hisab.LlamaJni { *; }
# SQLCipher loads a native library and calls back into its Java classes.
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**
# Google sign-in and text recognition are kept by their own consumer rules; do not warn about optional parts.
-dontwarn com.google.android.gms.**
-keepattributes SourceFile,LineNumberTable
