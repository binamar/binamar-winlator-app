# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in C:\tools\adt-bundle-windows-x86_64-20131030\sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

-dontobfuscate

# Modified by Binamar, 2026-12: keep new Honor X7c diagnostic, mode, profile, and touch builder classes
-keep class com.winlator.core.PerformanceLogger { *; }
-keep class com.winlator.container.PerformanceModeHelper { *; }
-keep class com.winlator.container.GameProfileManager { *; }
-keep class com.winlator.inputcontrols.VBFITouchProfileBuilder { *; }