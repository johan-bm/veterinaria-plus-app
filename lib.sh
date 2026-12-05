#!/usr/bin/env bash
# Funciones compartidas por instalar.sh, iniciar.sh y detener.sh
APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$APP_DIR" || exit 1

# Primer uso: crea .env a partir de la plantilla (no se sube a Git)
[ -f .env ] || { [ -f .env.example ] && cp .env.example .env; }

PORT=$(grep -E '^APP_PORT=' .env 2>/dev/null | cut -d= -f2)
PORT=${PORT:-8080}
URL="http://localhost:${PORT}"

info() { printf '\n\033[1;36m==> %s\033[0m\n' "$*"; }
ok()   { printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
err()  { printf '\033[1;31m✘ %s\033[0m\n' "$*"; }

# Si se abrio desde el menu de aplicaciones, deja la ventana abierta al terminar
pausa_final() {
  if [ -n "$VET_MENU" ]; then
    echo
    read -rp "Presiona Enter para cerrar esta ventana..." _
  fi
}

# Define D (docker, con o sin sudo) y C (docker compose)
preparar_docker() {
  command -v docker >/dev/null 2>&1 || return 1
  if ! docker info >/dev/null 2>&1 && ! sudo docker info >/dev/null 2>&1; then
    if command -v systemctl >/dev/null 2>&1; then
      info "Encendiendo el servicio Docker (puede pedir tu contraseña)..."
      sudo systemctl start docker && sleep 3
    else
      err "Docker no está en ejecución. En macOS abre Docker Desktop y vuelve a intentar."
      return 1
    fi
  fi
  if docker info >/dev/null 2>&1; then D=(docker); else D=(sudo docker); fi
  if "${D[@]}" compose version >/dev/null 2>&1; then
    C=("${D[@]}" compose)
  elif command -v docker-compose >/dev/null 2>&1; then
    if [ "${D[0]}" = sudo ]; then C=(sudo docker-compose); else C=(docker-compose); fi
  else
    return 1
  fi
}

# Espera a que la aplicacion responda (hasta ~4.5 min)
esperar_app() {
  info "Esperando a que la aplicación esté lista (la primera vez puede tardar 1-2 minutos)..."
  local i estado
  for i in $(seq 1 90); do
    estado=$("${D[@]}" inspect -f '{{.State.Health.Status}}' veterinaria-app 2>/dev/null)
    if [ "$estado" = "healthy" ] && curl -fs -o /dev/null "$URL"; then echo; return 0; fi
    printf '.'; sleep 3
  done
  echo; return 1
}

abrir_navegador() {
  if command -v xdg-open >/dev/null 2>&1; then xdg-open "$URL" >/dev/null 2>&1 &
  elif command -v open >/dev/null 2>&1; then open "$URL" >/dev/null 2>&1 &   # macOS
  fi
}
