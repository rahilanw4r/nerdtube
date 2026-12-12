# Preserve useful line information in obfuscated crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# No broad application keep rules are currently required:
# Room and Kotlin serialization use generated implementations, and the player
# uses Android WebView without a JavaScript bridge.
