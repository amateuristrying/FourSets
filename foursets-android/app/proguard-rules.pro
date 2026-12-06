# FourSets release shrinking rules.

# kotlinx.serialization: keep generated serializers for the journal models (the library
# ships its own rules; these make the app's model classes explicit).
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class com.foursets.app.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.foursets.app.**$$serializer { *; }

# Keep line numbers for readable crash reports; hide the original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
