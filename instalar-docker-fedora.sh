#!/usr/bin/env bash
# Instala Docker en Fedora (solo hace falta una vez).
set -e
if command -v docker >/dev/null 2>&1 && { docker compose version >/dev/null 2>&1 || command -v docker-compose >/dev/null 2>&1; }; then
  echo "Docker ya está instalado: $(docker --version)"
else
  echo "==> Instalando Docker (te pedirá tu contraseña)..."
  sudo dnf -y install dnf-plugins-core
  if sudo dnf config-manager addrepo --overwrite --from-repofile=https://download.docker.com/linux/fedora/docker-ce.repo \
     && sudo dnf -y install docker-ce docker-ce-cli containerd.io docker-compose-plugin; then
    echo "==> Instalado Docker CE (repositorio oficial)."
  else
    echo "==> Repositorio oficial no disponible; usando paquetes de Fedora."
    sudo rm -f /etc/yum.repos.d/docker-ce.repo
    sudo dnf -y install moby-engine docker-compose
  fi
fi
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER" || true
echo "==> Docker listo."
