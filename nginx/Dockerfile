# Imagen de Nginx con nuestra configuracion incluida (Grubor, cap. 2)
FROM nginx:stable-alpine
LABEL version="1.0" org.veterinaria.name="veterinaria-nginx"

# Reemplaza la configuracion por defecto por la nuestra
COPY nginx.conf /etc/nginx/nginx.conf

EXPOSE 80
