# Protobuf lite reads and writes message fields by reflection, so DataStore's generated messages keep their fields.
-keep class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }

# Retrofit finds the response type of a suspend function only in its Continuation's generic signature, which R8 rewrites to Object unless the type is kept.
-keep,allowobfuscation class com.thekalpeshpawar.recap.core.network.model.** { *; }
