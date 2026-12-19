# The app uses no reflection, serialization libraries or JNI, so R8's defaults plus
# the manifest-referenced classes (activities, receiver) are all that must be kept.
# Keep line numbers so Play Console crash stack traces stay readable
# (upload app/build/outputs/mapping/release/mapping.txt with each release).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
