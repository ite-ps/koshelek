# Kotlinx serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.koshelek.app.**$$serializer { *; }
-keepclassmembers class com.koshelek.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.koshelek.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
