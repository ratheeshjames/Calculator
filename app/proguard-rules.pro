# Slate (Calculator) - R8 / ProGuard Rules

# Preserve anonymized stack trace line numbers for diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve runtime annotations and generic signatures required by serialization and reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Kotlinx Serialization runtime and generated serializers
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.slatecalc.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.slatecalc.app.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.slatecalc.app.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.slatecalc.app.domain.core.**$$serializer { *; }
-keepclassmembers class com.slatecalc.app.domain.core.** {
    *** Companion;
}
-keepclasseswithmembers class com.slatecalc.app.domain.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.slatecalc.app.data.storage.**$$serializer { *; }
-keepclassmembers class com.slatecalc.app.data.storage.** {
    *** Companion;
}
-keepclasseswithmembers class com.slatecalc.app.data.storage.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.slatecalc.app.domain.model.** { *; }
-keep @kotlinx.serialization.Serializable class com.slatecalc.app.domain.core.** { *; }
-keep @kotlinx.serialization.Serializable class com.slatecalc.app.data.storage.** { *; }

# ViewModel reflection constructors (AndroidViewModelFactory requires public <init>(Application))
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keep class com.slatecalc.app.ui.viewmodel.AppViewModel {
    public <init>(android.app.Application);
}

# Navigation Compose @Serializable route destinations
-keep,includedescriptorclasses class com.slatecalc.app.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.slatecalc.app.ui.navigation.** {
    *** Companion;
}
-keep @kotlinx.serialization.Serializable class com.slatecalc.app.ui.navigation.** { *; }

# WebView JavaScript bridge interface
-keepclassmembers class com.slatecalc.app.data.browser.WebEngineAdapter$MediaSnifferBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Media3 ExoPlayer & adaptive streaming modules (HLS / DASH / UI / Session)
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.common.** { *; }
-keep class androidx.media3.datasource.** { *; }
-keep class androidx.media3.extractor.** { *; }
-keep class androidx.media3.ui.** { *; }
-keep class androidx.media3.session.** { *; }
-dontwarn androidx.media3.**

# Android audio effects (LoudnessEnhancer boost)
-keep class android.media.audiofx.LoudnessEnhancer { *; }

# Android Keystore & JCE cryptography classes
-keep class javax.crypto.** { *; }
-keep class java.security.** { *; }
-keep class android.security.keystore.** { *; }
-keep class androidx.security.crypto.** { *; }
-dontwarn javax.crypto.**
-dontwarn androidx.security.crypto.**
