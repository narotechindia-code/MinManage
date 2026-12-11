# MinManage ProGuard / R8 Rules
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# Apache Commons Compress & XZ & Zstd & Junrar & Zip4j
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
-dontwarn com.github.luben.zstd.**
-dontwarn com.github.junrar.**
-dontwarn net.lingala.zip4j.**
-keep class com.github.luben.zstd.** { *; }
-keep class org.tukaani.xz.** { *; }
-keep class com.github.junrar.** { *; }
-keep class net.lingala.zip4j.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# SLF4J (referenced by junrar)
-dontwarn org.slf4j.impl.StaticLoggerBinder

# Coil & Coroutines R8 keep rules
-keep class * implements coil.ImageLoaderFactory {
    <init>();
}
-keep class coil.decode.VideoFrameDecoder$Factory { *; }
-keep class coil.decode.VideoFrameDecoder { *; }
-keep class * extends coil.util.FetcherServiceLoaderTarget { *; }
-keep class * extends coil.util.DecoderServiceLoaderTarget { *; }
-keep class * implements coil.decode.Decoder$Factory { *; }
-keep class * implements coil.fetch.Fetcher$Factory { *; }
-keep class kotlinx.coroutines.** { *; }
