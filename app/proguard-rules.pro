# Regras do R8 para a versão de release.
# DataStore (Preferences) usa protobuf leve gerado: os campos são lidos por reflexão.
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Enums lidos pelo nome gravado nos ajustes (valueOf/entries): os nomes não podem mudar.
-keepclassmembers enum com.brendon978.menulauncher.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
    public *;
}

# Componentes declarados no manifesto (serviços, receivers, provider) já são mantidos pelo AAPT.

# AndroidSVG referencia classes opcionais que não existem no Android.
-dontwarn com.caverock.androidsvg.**

# Linhas dos erros legíveis nos relatos de crash.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
