#!/usr/bin/env bash
# Construye (si hace falta) e inicia Veterinaria+ y abre el navegador.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

if ! preparar_docker; then
  err "Docker no está instalado. Ejecuta primero: ./instalar.sh"
  pausa_final; exit 1
fi

info "Iniciando Veterinaria+ (la primera vez tarda 3-5 minutos)..."
if ! "${C[@]}" up -d --build; then
  err "Falló el arranque. Revisa con: ${C[*]} logs"
  pausa_final; exit 1
fi

if esperar_app; then
  ok "Veterinaria+ está lista en $URL"
  abrir_navegador
else
  err "La aplicación no respondió a tiempo. Revisa: ${C[*]} logs app"
fi
pausa_final
