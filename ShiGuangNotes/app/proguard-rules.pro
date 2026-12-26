# Add project specific ProGuard rules here.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# kotlinx.serialization
-keepclassmembers class com.shiguang.notes.** {
    *** Companion;
}
-keepclasseswithmembers class com.shiguang.notes.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.shiguang.notes.**$$serializer { *; }
