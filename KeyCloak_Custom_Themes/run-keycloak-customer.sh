#!/usr/bin/env bash
set -euo pipefail
KC_HOME="${KC_HOME:-/Users/binitdatta/KeyCloak_Home/keycloak-26.7.1}"
CUSTOM_THEMES_ROOT="${CUSTOM_THEMES_ROOT:-./KeyCloak_Custom_Themes}"
RUNTIME_THEME="customer-theme"
CUSTOMER="${1:-}"
PORT="${2:-9099}"
if [[ "$CUSTOMER" == "list" ]]; then find "$CUSTOM_THEMES_ROOT" -mindepth 1 -maxdepth 1 -type d -exec basename {} \; 2>/dev/null | sort; exit 0; fi
if [[ -z "$CUSTOMER" ]]; then echo "Usage: $0 <customer> [port]"; echo "Example: $0 aurelia 9099"; exit 2; fi
SOURCE="$CUSTOM_THEMES_ROOT/$CUSTOMER/$RUNTIME_THEME"
TARGET="$KC_HOME/themes/$RUNTIME_THEME"
[[ -x "$KC_HOME/bin/kc.sh" ]] || { echo "ERROR: Keycloak not found at $KC_HOME"; exit 1; }
[[ -d "$SOURCE" ]] || { echo "ERROR: Theme not found: $SOURCE"; echo "Use '$0 list' to see customers."; exit 1; }
for t in login account admin; do [[ -f "$SOURCE/$t/theme.properties" ]] || { echo "ERROR: missing $t/theme.properties"; exit 1; }; done
if command -v lsof >/dev/null 2>&1 && lsof -nP -iTCP:"$PORT" -sTCP:LISTEN >/dev/null 2>&1; then echo "ERROR: port $PORT is already in use"; exit 1; fi
mkdir -p "$KC_HOME/theme-backups"
if [[ -d "$TARGET" ]]; then mv "$TARGET" "$KC_HOME/theme-backups/${RUNTIME_THEME}-$(date +%Y%m%d-%H%M%S)"; fi
cp -R "$SOURCE" "$TARGET"
rm -rf "$KC_HOME/data/tmp/kc-gzip-cache"
echo "============================================================"
echo "Customer          : $CUSTOMER"
echo "Keycloak 26.7.1   : $KC_HOME"
echo "Theme source      : $SOURCE"
echo "Runtime theme     : $TARGET"
echo "HTTP port         : $PORT"
echo "============================================================"
echo "FIRST TIME ONLY: set Login, Account, and Admin theme to 'customer-theme'."
echo "For the main Admin Console set Admin Theme on the master realm."
echo "Starting Keycloak..."
cd "$KC_HOME"
exec "$KC_HOME/bin/kc.sh" start-dev --http-port="$PORT" --spi-theme--static-max-age=-1 --spi-theme--cache-themes=false --spi-theme--cache-templates=false
