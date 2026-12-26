# Reglas mínimas para habilitar R8/ProGuard de forma segura cuando se active en buildTypes.release.

# SQLCipher JNI
-keep class net.zetetic.database.sqlcipher.** { *; }
-keep class net.sqlcipher.** { *; }

# Modelos serializados por Gson / Retrofit / Firestore
-keep class com.example.gsm.data.model.** { *; }
-keep class com.example.gsm.data.local.entity.** { *; }
-keep class com.example.gsm.data.local.model.** { *; }
-keep class com.example.gsm.data.remote.model.** { *; }
-keepattributes Signature, *Annotation*

# Appwrite / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
