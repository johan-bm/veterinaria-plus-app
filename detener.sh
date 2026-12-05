#!/usr/bin/env bash
# Detiene Veterinaria+ (los datos se conservan).
# Para borrar tambien los datos: ./detener.sh --borrar-datos
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

if ! preparar_docker; then err "Docker no está disponible."; pausa_final; exit 1; fi

if [ "$1" = "--borrar-datos" ]; then
  info "Deteniendo y BORRANDO los datos..."
  "${C[@]}" down -v
else
  info "Deteniendo Veterinaria+ (tus datos se conservan)..."
  "${C[@]}" down
fi
ok "Listo."
pausa_final
