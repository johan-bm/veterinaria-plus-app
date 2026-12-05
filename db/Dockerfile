# Imagen de la base de datos de Veterinaria+ (Grubor, cap. 2: FROM extiende una imagen existente).
# Se parte de la imagen oficial de PostgreSQL 15; la base, el usuario y la contrasena
# se crean la primera vez a partir de las variables POSTGRES_* que define compose.yaml.
FROM postgres:15
LABEL version="1.0" org.veterinaria.name="veterinaria-db"

# PostgreSQL escucha en 5432 dentro de la red de Docker (no se publica al equipo).
EXPOSE 5432
