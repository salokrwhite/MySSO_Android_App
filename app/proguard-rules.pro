-keep class kotlinx.serialization.** { *; }
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable *;
}
-dontwarn org.bouncycastle.**

-keep class com.journeyapps.barcodescanner.** { *; }
-keep class com.google.zxing.** { *; }

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
