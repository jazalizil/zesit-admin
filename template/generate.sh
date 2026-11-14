#!/usr/bin/env bash
#
# Générateur de projet — template zesit-admin.
#
# Matérialise une copie de ce dépôt (app admin multiplateforme iOS/Android/
# desktop) rebrandée : nom (jeton de marque, nom affiché, paquet Android/
# bundle iOS), URLs par défaut (API KPI, ntfy, traffic-inspector,
# security-scanner, domaine racine) et palette de marque (4 couleurs de
# Theme.kt). Les fichiers repartent des éléments suivis par git : build/,
# .idea/, secrets locaux (env.json, desktop.env, Env.local.xcconfig…) et
# xcuserdata/ sont naturellement exclus ; template/ et .vibe/ ne sont pas
# copiés.
#
# Usage :
#   template/generate.sh <config.env> <répertoire-sortie> [--git-init]
#
# Voir template/README.md pour la liste des remplacements, ce que le
# template ne touche pas (icônes, palette dérivée, etc.) et le guide de
# régénération du modèle.
set -euo pipefail

usage() {
    cat >&2 <<EOF
Usage : template/generate.sh <config.env> <répertoire-sortie> [--git-init]

  <config.env>         variables du nouveau projet (modèle : template/brand.env)
  <répertoire-sortie>  répertoire à créer (ne doit pas exister ; refusé à
                       l'intérieur du dépôt courant)
  --git-init           initialise un dépôt git vierge dans le projet généré
EOF
    exit 1
}

die() { echo "ERREUR : $*" >&2; exit 1; }

[ $# -ge 2 ] && [ $# -le 3 ] || usage
if [ $# -eq 3 ]; then
    [ "$3" = "--git-init" ] || usage
fi

# --- Localisation dépôt / entrées -------------------------------------------

ROOT=$(cd "$(dirname "$0")/.." && pwd) || die "impossible de localiser le dépôt"
command -v git  >/dev/null 2>&1 || die "git requis"
command -v perl >/dev/null 2>&1 || die "perl requis"
git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1 \
    || die "$ROOT n'est pas un dépôt git"

CONFIG=$1
[ -f "$CONFIG" ] || die "config introuvable : $CONFIG"
CONFIG=$(cd "$(dirname "$CONFIG")" && pwd)/$(basename "$CONFIG")

OUT_RAW=$2
case "$OUT_RAW" in
    "$ROOT"|"$ROOT"/*) die "refus de générer à l'intérieur du dépôt courant" ;;
esac
OUT_BASE=${OUT_RAW%/}
OUT_PARENT=$(dirname "$OUT_BASE")
[ -d "$OUT_PARENT" ] || die "répertoire parent inexistant : $OUT_PARENT"
[ -e "$OUT_BASE" ] && die "le répertoire de sortie existe déjà : $OUT_BASE"
OUT=$(cd "$OUT_PARENT" && pwd)/$(basename "$OUT_BASE")

# --- Config : source + validation -------------------------------------------

# shellcheck source=brand.env
. "$CONFIG"

ensure_set() { # nom valeur
    [ -n "$2" ] || die "$1 manquant ou vide dans $CONFIG"
}
ensure_clean() { # nom valeur — pas de retour à la ligne, guillemet, backslash,
                 # backtick, $ ni caractère de contrôle dans une valeur
    case "$2" in
        *$'\n'*|*'"'*|*'\'*|*'`'*|*'$'*)
            die "$1 contient un caractère interdit (retour à la ligne, \" ' \\ \` \$)" ;;
    esac
    if printf '%s' "$2" | LC_ALL=C grep -q '[[:cntrl:]]'; then
        die "$1 contient un caractère de contrôle"
    fi
}
ensure_pattern() { # nom valeur motif
    printf '%s' "$2" | grep -Eq -- "$3" || die "$1 invalide : « $2 » (attendu : $3)"
}

for VAR in BRAND DISPLAY_NAME PACKAGE DOMAIN KPI_HOST NTFY_HOST \
           TRAFFIC_HOST SECURITY_HOST PRIMARY_HEX SECONDARY_HEX \
           LIGHT_HEX DARK_HEX; do
    eval "ensure_set $VAR \"\${$VAR-}\"" || exit 1
    eval "VAL=\${$VAR-}"
    ensure_clean "$VAR" "$VAL"
done

ensure_pattern BRAND        "$BRAND"        '^[a-z][a-z0-9]*$'
ensure_pattern PACKAGE      "$PACKAGE"      '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$'
ensure_pattern DOMAIN       "$DOMAIN"       '^[A-Za-z0-9][A-Za-z0-9.-]*[A-Za-z0-9.]$'
ensure_pattern KPI_HOST     "$KPI_HOST"     '^[A-Za-z0-9]([A-Za-z0-9.:-]*[A-Za-z0-9])?$'
ensure_pattern NTFY_HOST    "$NTFY_HOST"    '^[A-Za-z0-9]([A-Za-z0-9.:-]*[A-Za-z0-9])?$'
ensure_pattern TRAFFIC_HOST "$TRAFFIC_HOST" '^[A-Za-z0-9]([A-Za-z0-9.:-]*[A-Za-z0-9])?$'
ensure_pattern SECURITY_HOST "$SECURITY_HOST" '^[A-Za-z0-9]([A-Za-z0-9.:-]*[A-Za-z0-9])?$'
ensure_pattern PRIMARY_HEX   "$PRIMARY_HEX"   '^#?[0-9A-Fa-f]{6}$'
ensure_pattern SECONDARY_HEX "$SECONDARY_HEX" '^#?[0-9A-Fa-f]{6}$'
ensure_pattern LIGHT_HEX     "$LIGHT_HEX"     '^#?[0-9A-Fa-f]{6}$'
ensure_pattern DARK_HEX      "$DARK_HEX"      '^#?[0-9A-Fa-f]{6}$'

# --- Valeurs dérivées --------------------------------------------------------

norm_hex() { # '#E6CF94' ou 'e6cf94' -> 'E6CF94'
    local h=$1
    case "$h" in '#'*) h=${h#?} ;; esac
    printf '%s' "$h" | tr 'a-f' 'A-F'
}
PRIMARY=$(norm_hex "$PRIMARY_HEX")
SECONDARY=$(norm_hex "$SECONDARY_HEX")
LIGHT=$(norm_hex "$LIGHT_HEX")
DARK=$(norm_hex "$DARK_HEX")

rgb() { # HEXHEX -> "r,g,b"
    local h=$1
    printf '%d,%d,%d' $((16#${h:0:2})) $((16#${h:2:2})) $((16#${h:4:2}))
}
rgb_spaced() { # HEXHEX -> "r, g, b"
    local h=$1
    printf '%d, %d, %d' $((16#${h:0:2})) $((16#${h:2:2})) $((16#${h:4:2}))
}

BRAND_PASCAL=$(printf '%s' "$BRAND" | cut -c1 | tr '[:lower:]' '[:upper:]')${BRAND#?}
BRAND_UPPER=$(printf '%s' "$BRAND" | tr '[:lower:]' '[:upper:]')
PACKAGE_PATH=${PACKAGE//./\/}

# --- Carte des remplacements (ordre : du plus spécifique au moins) ----------

PAIRS_OLD=()
PAIRS_NEW=()
PAIRS_FLAGS=()
pair() { # ancien nouveau [drapeaux]
    PAIRS_OLD[${#PAIRS_OLD[@]}]=$1
    PAIRS_NEW[${#PAIRS_NEW[@]}]=$2
    PAIRS_FLAGS[${#PAIRS_FLAGS[@]}]=${3-}
}

# URLs : les quatre hôtes avant le domaine nu (kpi.zesit.fr contient zesit.fr)
pair "kpi.zesit.fr"      "$KPI_HOST"
pair "ntfy.zesit.fr"     "$NTFY_HOST"
pair "traffic.zesit.fr"  "$TRAFFIC_HOST"
pair "security.zesit.fr" "$SECURITY_HOST"
pair "zesit.fr"          "$DOMAIN"
# Paquet : formes pointée et slash avant les jetons génériques
pair "fr.zesit.admin"    "$PACKAGE"
pair "fr/zesit/admin"    "$PACKAGE_PATH"
# Nom affiché avant le jeton Pascal
pair "Zesit Admin"       "$DISPLAY_NAME"
# Jetons génériques, par variante de casse
pair "Zesit"             "$BRAND_PASCAL"
pair "zesit"             "$BRAND"
pair "ZESIT"             "$BRAND_UPPER"
# Palette de marque : littéraux hexa + commentaires RGB de Theme.kt
pair "E6CF94" "$PRIMARY"   i
pair "977E6D" "$SECONDARY" i
pair "FCF7E3" "$LIGHT"     i
pair "57483B" "$DARK"      i
pair "230,207,148"  "$(rgb "$PRIMARY")"
pair "230, 207, 148" "$(rgb_spaced "$PRIMARY")"
pair "151,126,109"  "$(rgb "$SECONDARY")"
pair "151, 126, 109" "$(rgb_spaced "$SECONDARY")"
pair "252,247,227"  "$(rgb "$LIGHT")"
pair "252, 247, 227" "$(rgb_spaced "$LIGHT")"
pair "87,72,59"     "$(rgb "$DARK")"
pair "87, 72, 59"   "$(rgb_spaced "$DARK")"

FILTER="$ROOT/template/filter.pl"
[ -f "$FILTER" ] || die "filtre introuvable : $FILTER"

build_args() { # paires perl : ancien nouveau drapeaux... --
    local i=0
    while [ $i -lt ${#PAIRS_OLD[@]} ]; do
        printf '%s\0%s\0%s\0' "${PAIRS_OLD[$i]}" "${PAIRS_NEW[$i]}" "${PAIRS_FLAGS[$i]}"
        i=$((i + 1))
    done
    printf '%s\0' '--'
}
# ARGV de filter.pl sous forme de champs NUL — déroulé en tableau bash
FILTER_ARGS=()
while IFS= read -r -d '' a; do
    FILTER_ARGS[${#FILTER_ARGS[@]}]=$a
done < <(build_args)

# --- Copie des fichiers suivis, avec remplacements --------------------------

transform_path() { # chemin git -> chemin dans le projet généré
    local p=$1
    p=${p//fr\/zesit\/admin/"$PACKAGE_PATH"}
    p=${p//Zesit/"$BRAND_PASCAL"}
    p=${p//zesit/"$BRAND"}
    printf '%s' "$p"
}

mkdir -p "$OUT"
cd "$ROOT"

N_FILES=0
while IFS= read -r -d '' f; do
    case "$f" in
        template/*|.vibe/*) continue ;;
    esac
    N_FILES=$((N_FILES + 1))

    dst=$(transform_path "$f")
    dstdir=$(dirname "$dst")
    mkdir -p "$OUT/$dstdir"

    src="$ROOT/$f"
    if [ ! -s "$src" ] || ! grep -Iq . "$src" 2>/dev/null; then
        cp "$src" "$OUT/$dst"
    else
        perl "$FILTER" "${FILTER_ARGS[@]}" < "$src" > "$OUT/$dst"
    fi
done < <(git ls-files -z)

# Bits exécutables (gradlew, iosApp/gradle-build.sh) perdus par les shells
# de redirection : restaurés depuis les modes git.
git ls-files -s | grep '^100755' | cut -f2 | while IFS= read -r f; do
    case "$f" in template/*|.vibe/*|"") continue ;; esac
    dst=$(transform_path "$f")
    if [ -f "$OUT/$dst" ]; then
        chmod +x "$OUT/$dst"
    fi
done

# --- Vérification : aucun jeton de l'ancienne marque ne doit rester ---------

RESIDUE=$(grep -rilE 'zesit' "$OUT" 2>/dev/null || true)
RESIDUE_HEX=$(grep -rlE 'E6CF94|977E6D|FCF7E3|57483B' "$OUT" 2>/dev/null || true)
if [ -n "$RESIDUE$RESIDUE_HEX" ]; then
    echo "ATTENTION : jetons de marque non remplacés :" >&2
    if [ -n "$RESIDUE" ]; then
        printf '  zesit : %s\n' "$RESIDUE" >&2
    fi
    if [ -n "$RESIDUE_HEX" ]; then
        printf '  ancienne palette : %s\n' "$RESIDUE_HEX" >&2
    fi
    echo "  (voir template/README.md — remplacements à étendre dans generate.sh)" >&2
fi

# --- Dépôt git optionnel ------------------------------------------------------

if [ $# -eq 3 ]; then
    git -C "$OUT" init -q
    echo "Dépôt git initialisé (aucun commit) : $OUT"
fi

echo "Projet généré : $OUT"
echo "  $N_FILES fichiers copiés depuis les éléments suivis par git"
echo ""
echo "Prochaines étapes :"
echo "  1. cp $OUT/env.json.example $OUT/env.json  # puis renseigner les tokens/URLs"
echo "  2. $OUT/gradlew generateEnv                 # génère desktop.env, xcconfig…"
echo "  3. icônes : remplacer AppIcon.icns, ic_launcher-*, Assets.xcassets (cf. template/README.md)"
