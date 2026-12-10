-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class com.medicare.android.data.model.** { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
