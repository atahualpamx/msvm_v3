# kotlinx.serialization: conservar los serializadores generados de los modelos
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class mx.amxshop.movil.data.** { *** Companion; }
-keepclasseswithmembers class mx.amxshop.movil.data.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class mx.amxshop.movil.data.**$$serializer { *; }
# Retrofit
-keepattributes Signature, Exceptions
-keep interface mx.amxshop.movil.data.AmxApi { *; }
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
