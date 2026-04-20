# Socket.IO / org.json
-keep class io.socket.** { *; }
-keep class org.json.** { *; }

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.chatapp.android.**$$serializer { *; }
-keepclassmembers class com.chatapp.android.** { *** Companion; }
-keepclasseswithmembers class com.chatapp.android.** { kotlinx.serialization.KSerializer serializer(...); }
