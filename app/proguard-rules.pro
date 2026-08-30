# ============================================================
# Pocket APK Studio — ProGuard / R8 rules
# ============================================================

# Kotlin metadata — keep, so reflection-based libraries still work.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, EnclosingMethod

# Kotlin coroutines internals
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# kotlinx.serialization — keep @Serializable classes and generated serializers.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class **$$serializer { *; }
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.pocketapk.studio.**$$serializer { *; }
-keepclassmembers class com.pocketapk.studio.** {
    *** Companion;
}
-keepclasseswithmembers class com.pocketapk.studio.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**

# Compose — already shipped with consumer rules; nothing to add.

# App-specific model classes (immutable data classes) — safe to keep.
-keep class com.pocketapk.studio.core.model.** { *; }
