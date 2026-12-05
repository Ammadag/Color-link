# Keep kotlinx.serialization data models
-keepclassmembers class com.example.colorlink.data.model.** {
    *** Companion;
    *** $serializer;
}
-keep class com.example.colorlink.data.model.** { *; }

# Keep kotlinx.serialization rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    *** Companion;
    *** $serializer;
}
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    *** INSTANCE;
}
