# Template de projet zesit-admin

Ce dossier transforme ce dépôt en **générateur de projet** : la même app
admin multiplateforme (iOS/Android/desktop, Kotlin Multiplatform + Compose)
pouvant être regénérée sous une autre marque, avec d'autres URLs de
serveurs et une autre palette.

## Usage

```bash
# 1. Écrire la config du nouveau projet à partir du modèle
cp template/brand.env /tmp/acme.env
#     puis éditer : BRAND, DISPLAY_NAME, PACKAGE, DOMAIN, *_HOST, *_HEX

# 2. Générer (le répertoire de sortie ne doit pas exister)
template/generate.sh /tmp/acme.env ~/Documents/perso/acme-admin
template/generate.sh /tmp/acme.env ~/Documents/perso/acme-admin --git-init
```

Le générateur ne dépend que de `bash` + `perl` + `git` (aucun paquet à
installer sur macOS). Régénérer un clone à l'identique du projet courant
fonctionne aussi (`generate.sh template/brand.env …`) : les remplacements
sont idempotents.

## Ce que le template remplace

Le générateur copie **les fichiers suivis par git** (donc ni `build/`,
`.idea/`, `xcuserdata/`, ni les fichiers d'environnement locaux
`env.json`, `desktop.env`, `env-android.properties`,
`Env.local.xcconfig` — leurs modèles `*.example` sont copiés et
rebrandés) ; `template/` et `.vibe/` ne sont pas copiés. Sur chaque
fichier texte il applique, par ordre du plus spécifique au plus général :

| Axe | Anciens jetons (Zesit) | Config |
| --- | --- | --- |
| URLs | `kpi.zesit.fr`, `ntfy.zesit.fr`, `traffic.zesit.fr`, `security.zesit.fr`, puis `zesit.fr` | `KPI_HOST`, `NTFY_HOST`, `TRAFFIC_HOST`, `SECURITY_HOST`, `DOMAIN` |
| Nom | `fr.zesit.admin` (dot), `fr/zesit/admin` (chemins), `Zesit Admin`, `Zesit`, `zesit`, `ZESIT` | `PACKAGE`, `PACKAGE_PATH` (dérivé), `DISPLAY_NAME`, `BRAND` (→ Pascal et MAJUSCULE dérivés) |
| Couleurs | `E6CF94`, `977E6D`, `FCF7E3`, `57483B` (+ commentaires RGB `230,207,148`…) | `PRIMARY_HEX`, `SECONDARY_HEX`, `LIGHT_HEX`, `DARK_HEX` |

Les remplacements sont appliqués en deux phases (sentinelles puis
expansion, voir `filter.pl`) : une valeur cible qui contiendrait un jeton
source n'est pas re-remplacée — on peut donc garder le domaine
`zesit.fr` en changeant uniquement le nom de l'app.

Concrètement, un `BRAND=acme` renomme aussi :

- les identifiants Gradle : `zesitEnvKeys`/`zesitEnvRoles` (table des
  rôles de `build.gradle.kts` racine), `rootProject.name` (`zesit-admin`)
- les classes : `ZesitAdminTheme` → `AcmeAdminTheme`,
  `ZesitAdminApplication` → `AcmeAdminApplication` (+ le fichier `.kt`)
- le cookie JWT KPI `zesit_token` → `acme_token` (cohérent avec le fork
  du backend, à provisioner pareil côté serveur)
- `ZESIT_DEBUG` (variable d'environnement desktop), le topic ntfy
  `zesit-*` dans la doc, les renvois aux dépôts frères
  (`zesit-vps`, `zesit-kpi`, `../ntfy`) dans les README.
- les arborescences `src/*/kotlin/fr/zesit/admin/**` deviennent
  `src/*/kotlin/<PACKAGE en chemins>/**` (le paquet peut être totalement
  différent, ex. `com.acme.admin`), et les modes exécutables
  (`gradlew`, `iosApp/gradle-build.sh`) sont restaurés depuis git.

## Ce que le template ne touche pas (à faire à la main)

- **Icônes** : `composeApp/packaging/AppIcon.icns`,
  `composeApp/src/androidMain/res/mipmap-*/ic_launcher*.png`,
  `iosApp/iosApp/Assets.xcassets` — toujours l'artwork Zesit.
- **Palette dérivée** : `Theme.kt` ne définit pas seulement les 4 couleurs
  de marque — aussi ~30 tons dérivés ("crème/brun" :
  `surfaceContainer*`, `outline`, `secondaryContainer`, …) accorder au
  nouveau jeu de couleurs si la nouvelle marque s'écarte de la famille
  or/bronze/crème. Les commentaires de nom de couleurs
  (« or », « bronze »…) sont à retoucher aussi.
- **Couleurs sémantiques** (rouge/vert/ambre des alertes de
  `RealForecastStyle.kt`, `Charts.kt`, `SecurityFormat.kt`,
  `NotificationCard.kt`, `MonthlyTable.kt`) : volontairement conservées.
- **Polices Montserrat** (`composeResources/font/`) : identiques.
- La **CI** de l'App Store / déploiement backend : n'existe pas dans ce
  dépôt ; les serveurs référencés (`kpi.$DOMAIN`, etc.) doivent exister
  côté VPS pour que l'app se connecte.

## Après la génération

```bash
cd <projet-généré>
cp env.json.example env.json   # puis renseigner tokens + URLs réels
./gradlew generateEnv          # desktop.env, env-android.properties, xcconfig
./gradlew :composeApp:desktopTest     # tests unitaires desktop
./gradlew :composeApp:run             # lancer l'app desktop
```

Le générateur vérifie à la fin qu'aucun jeton `zesit` ni ancien hexa ne
subsiste (grep global) et le signale sinon — voir la section suivante si
cela arrive.

## Faire évoluer le modèle

Le générateur lit l'état **courant** du dépôt : tout nouveau fichier
suivi par git est automatiquement repris. Trois points de maintenance :

1. La **carte des anciens jetons** (`pair "kpi.zesit.fr" …` dans
   `generate.sh`) est figée : si le projet source introduit une nouvelle
   forme de marque (nouvel hôte, nouveau jeton), l'ajouter à la carte.
2. La **carte des tons dérivés** : de même pour les couleurs autres que
   les 4 de marque si on veut les paramétrer.
3. `template/brand.env` documente les valeurs de référence Zesit — le
   garder synchronisé avec la carte ci-dessus.

Un projet généré n'embarque pas `template/` : pour le re-générer à son
tour, copier ce dossier `template/` à sa racine (ou régénérer depuis le
dépôt source).
