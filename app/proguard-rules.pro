# Keep ML Kit and Kotlinx Serialization classes safe if minification is ever enabled
-keepattributes *Annotation*, Signature
-keep class kotlinx.serialization.** { *; }
-keep class com.google.mlkit.** { *; }
