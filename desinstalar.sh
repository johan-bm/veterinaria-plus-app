#!/usr/bin/env bash
# Desinstala Veterinaria+ (accesos y archivos). Pregunta antes de borrar los datos.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
if preparar_docker; then
  read -rp "¿Borrar también la base de datos (mascotas, citas, etc.)? [s/N] " r
  if [[ "$r" =~ ^[sS]$ ]]; then "${C[@]}" down -v; else "${C[@]}" down; fi
fi
rm -f "$HOME/.local/share/applications/veterinaria-plus.desktop" \
      "$HOME/.local/share/applications/veterinaria-plus-detener.desktop" \
      "$HOME/.local/share/icons/hicolor/scalable/apps/veterinaria-plus.svg"
DESKTOP_DIR="$(xdg-user-dir DESKTOP 2>/dev/null)"
[ -n "$DESKTOP_DIR" ] && rm -f "$DESKTOP_DIR/Veterinaria+.desktop"
ok "Accesos eliminados. Para borrar los archivos: rm -rf \"$APP_DIR\""
pausa_final
