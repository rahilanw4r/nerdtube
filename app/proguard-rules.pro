# Preserve useful line information in obfuscated crash reports.
-keepattributes SourceFile,LineNumberTable,*Annotation*
-renamesourcefileattribute SourceFile

# Keep @JavascriptInterface methods on PlayerController.PlayerJsBridge in minified release builds.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.bootscreen.nerdtube.player.PlayerController$PlayerJsBridge {
    *;
}
