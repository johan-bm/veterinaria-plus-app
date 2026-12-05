#!/usr/bin/env bash
# INSTALADOR de Veterinaria+ para Fedora.
# Instala Docker (si falta), copia la aplicación, crea los iconos en el menú
# de aplicaciones, la inicia y abre el navegador.
SRC="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SRC/lib.sh"

INSTALL_DIR="${VET_INSTALL_DIR:-$HOME/.local/share/veterinaria-plus}"
APPS_DIR="$HOME/.local/share/applications"
ICON_DIR="$HOME/.local/share/icons/hicolor/scalable/apps"

echo "=============================================="
echo "        Instalador de Veterinaria+"
echo "=============================================="
echo "Se te pedirá tu contraseña (solo para instalar Docker)."

# 1) Docker
if ! command -v docker >/dev/null 2>&1; then
  info "Paso 1/4: instalando Docker..."
  if ! command -v dnf >/dev/null 2>&1; then
    err "Este instalador es para Fedora (dnf). Instala Docker manualmente y vuelve a intentar."
    pausa_final; exit 1
  fi
  if ! bash "$SRC/instalar-docker-fedora.sh"; then
    err "No se pudo instalar Docker. Revisa tu conexión a internet e inténtalo de nuevo."
    pausa_final; exit 1
  fi
else
  info "Paso 1/4: Docker ya está instalado."
fi

# 2) Copiar la aplicacion a una carpeta fija (no depende de dónde se descargó)
info "Paso 2/4: instalando la aplicación en $INSTALL_DIR"
if [ "$SRC" != "$INSTALL_DIR" ]; then
  mkdir -p "$INSTALL_DIR"
  [ -f "$INSTALL_DIR/.env" ] && cp "$INSTALL_DIR/.env" /tmp/.vet_env_backup
  cp -a "$SRC"/. "$INSTALL_DIR"/
  [ -f /tmp/.vet_env_backup ] && mv /tmp/.vet_env_backup "$INSTALL_DIR/.env"
fi
chmod +x "$INSTALL_DIR"/*.sh

# 3) Iconos en el menu de aplicaciones
info "Paso 3/4: creando los accesos en el menú de aplicaciones"
mkdir -p "$APPS_DIR" "$ICON_DIR"
cp "$INSTALL_DIR/icono.svg" "$ICON_DIR/veterinaria-plus.svg"
cat > "$APPS_DIR/veterinaria-plus.desktop" <<DESK
[Desktop Entry]
Type=Application
Name=Veterinaria+
Comment=Sistema de gestión de clínica veterinaria
Exec=env VET_MENU=1 bash "$INSTALL_DIR/iniciar.sh"
Icon=veterinaria-plus
Terminal=true
Categories=Office;Utility;
DESK
cat > "$APPS_DIR/veterinaria-plus-detener.desktop" <<DESK
[Desktop Entry]
Type=Application
Name=Detener Veterinaria+
Comment=Apaga Veterinaria+ (los datos se conservan)
Exec=env VET_MENU=1 bash "$INSTALL_DIR/detener.sh"
Icon=veterinaria-plus
Terminal=true
Categories=Office;Utility;
DESK
chmod +x "$APPS_DIR"/veterinaria-plus*.desktop
update-desktop-database "$APPS_DIR" >/dev/null 2>&1 || true
gtk-update-icon-cache -f -t "$HOME/.local/share/icons/hicolor" >/dev/null 2>&1 || true
# Acceso directo en el escritorio (si existe la carpeta)
DESKTOP_DIR="$(xdg-user-dir DESKTOP 2>/dev/null)"
if [ -n "$DESKTOP_DIR" ] && [ -d "$DESKTOP_DIR" ]; then
  cp "$APPS_DIR/veterinaria-plus.desktop" "$DESKTOP_DIR/Veterinaria+.desktop"
  chmod +x "$DESKTOP_DIR/Veterinaria+.desktop"
  gio set "$DESKTOP_DIR/Veterinaria+.desktop" metadata::trusted true >/dev/null 2>&1 || true
fi
ok "Listo: busca «Veterinaria+» en el menú de aplicaciones."

# 4) Primer inicio
info "Paso 4/4: iniciando Veterinaria+ por primera vez..."
bash "$INSTALL_DIR/iniciar.sh"
echo
echo "Para volver a abrirla más tarde: menú de aplicaciones → Veterinaria+"
pausa_final
