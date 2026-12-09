# Règles ProGuard du build Release desktop (buildTypes.release de
# compose.desktop.application). Le config par défaut du plugin Compose garde
# déjà la main class et les membres Compose : ce fichier ne fait que taire
# des `-dontwarn` pour des dépendances *optionnelles* référencées par des
# parties de code jamais exécutées ici — sans quoi ProGuard fait échouer
# `packageReleaseDmg` sur chaque référence non résolue.

# Plateformes TLS d'OkHttp sélectionnées par réflexion à l'exécution
# (Conscrypt, BouncyCastle, OpenJSSE, GraalVM native-image) : absentes du
# classpath, le JDK 17 TLS est utilisé sur desktop.
-dontwarn okhttp3.internal.platform.**
-dontwarn okhttp3.internal.graal.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**

# Intégration facultative kotlinx-datetime de material3 (calendrier du
# DateInputField) : depuis kotlinx-datetime 0.7, Instant/Clock sont des
# typealias vers kotlin.time — les classes historiques n'existent plus dans
# le bytecode JVM scanné. L'app n'utilise pas ce calendrier.
-dontwarn androidx.compose.material3.internal.KotlinxDatetimeCalendarModel*

# ProGuard ne lit pas les fichiers META-INF/services : les implémentations
# n'y étant référencées par aucun appel direct, elles sont supprimées. Deux
# d'entre elles l'étaient au démarrage (vérifié sur le .app minifié) :
#  - org.slf4j.simple.SimpleServiceProvider (fourni par la dépendance
#    slf4j-simple ajoutée justement pour avoir un logger concret) ;
#  - KotlinxSerializationJsonExtensionProvider (install(ContentNegotiation)
#    { json() } du HttpClientFactory desktop → ServiceConfigurationError).
# Le -keep inclut les membres : la fermeture transitive conserve SimpleLogger
# et les classes du provider ktor. Les autres providers (SwingDispatcherFactory,
# conteneur d'engine OkHttp) survivent : référencés par le code appelant.
-keep class org.slf4j.simple.SimpleServiceProvider { *; }
-keep class io.ktor.serialization.kotlinx.json.KotlinxSerializationJsonExtensionProvider { *; }

# Notes attendues (réflexion) : SLF4J résout ses providers par ServiceLoader et
# ktor/coroutines sondent des classes absentes (pollers NIO, unix sockets) —
# rien à actionner, on évite seulement le bruit en build.
-dontnote org.slf4j.**
-dontnote io.ktor.**
-dontnote kotlinx.coroutines.**
