# CamProbe v1.0.0 - reglas de ofuscación/optimización (R8)
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, Exceptions
-dontwarn kotlinx.serialization.**
-dontwarn org.jetbrains.annotations.**

# Kotlinx Serialization: conservar serializadores generados y Companion de modelos @Serializable.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.camprobe.diagnostic.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.camprobe.diagnostic.scanner.DnsObservation { *; }
-keep class com.camprobe.diagnostic.scanner.CloudPortCheck { *; }
-keep class com.camprobe.diagnostic.report.** { *; }
