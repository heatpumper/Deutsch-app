# kotlinx.serialization bringt eigene Regeln mit; diese sind die Absicherung für unser Paket.
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.heatpumper.deutschapp.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
