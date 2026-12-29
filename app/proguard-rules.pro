# R8 / ProGuard rules for EyeEh Android (ca.eyeeh.app)

# Preserve line numbers and anonymized source filenames for Google Play Console stacktrace deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep kotlinx.serialization annotations and generated Navigation Compose route serializers
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ca.eyeeh.app.ui.navigation.**$$serializer { *; }
-keepclassmembers class ca.eyeeh.app.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class ca.eyeeh.app.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp optional platform integrations (Conscrypt, BouncyCastle, OpenJSSE) are not bundled
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
