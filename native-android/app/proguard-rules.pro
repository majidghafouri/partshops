# Keep kotlinx.serialization models used with reflection-free serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class ir.partshops.nativeapp.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class ir.partshops.nativeapp.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
