-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep kotlinx.serialization runtime & generated serializers intact under R8
-keep,includedescriptorclasses class com.smartplay.pronext.data.**$$serializer { *; }
-keepclassmembers class com.smartplay.pronext.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.smartplay.pronext.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.smartplay.pronext.protocol.**$$serializer { *; }
-keepclassmembers class com.smartplay.pronext.protocol.** {
    *** Companion;
}
-keepclasseswithmembers class com.smartplay.pronext.protocol.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }

