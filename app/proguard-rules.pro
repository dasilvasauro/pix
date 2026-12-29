# Keep Kotlinx Serialization and all PIX model classes safe under R8
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keep class com.pix.studio.model.** { *; }
