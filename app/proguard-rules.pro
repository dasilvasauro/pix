# Keep Kotlinx Serialization classes safe if minification is ever enabled
-keepattributes *Annotation*, Signature
-keep class kotlinx.serialization.** { *; }
