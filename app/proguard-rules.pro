# Kynetic R8 / ProGuard configuration

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization DTOs & generated serializer companions
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class com.kernarix.kynetic.** {
    *** Companion;
}
-keepclasseswithmembers class com.kernarix.kynetic.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kernarix.kynetic.core.dataio.**$$serializer { *; }
-keep,includedescriptorclasses class com.kernarix.kynetic.visualization.anatomy3d.**$$serializer { *; }
-keep,includedescriptorclasses class com.kernarix.kynetic.navigation.**$$serializer { *; }

# Filament / SceneView JNI & native asset loading classes
-keep class com.google.android.filament.** { *; }
-keep class io.github.sceneview.** { *; }
-dontwarn com.google.android.filament.**
-dontwarn dev.romainguy.kotlin.math.**
