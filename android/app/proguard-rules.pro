# General reflection / generics / annotations required by Retrofit & Kotlinx Serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Kotlinx Serialization
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.medicare.android.**$$serializer { *; }
-keepclassmembers class com.medicare.android.** {
    *** Companion;
}
-keepclasseswithmembers class com.medicare.android.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.medicare.android.data.model.** { *; }

# Retrofit 2 + Coroutines suspend functions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
