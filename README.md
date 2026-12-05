# Veterinaria+

Aplicación web para administrar una clínica veterinaria (propietarios, mascotas, veterinarios, citas, medicamentos y reportes).
Spring Boot + PostgreSQL + Nginx, empaquetada en **3 contenedores Docker**.

**Alumno:** Johan Emmanuel Bárcenas Mena · **Cuenta:** 1410093 · **Materia:** Tecnologías Computacionales I (LINC49), 2026B

| Documento | Archivo |
|---|---|
| Reporte técnico | [BMJE_1410093_reporte.md](BMJE_1410093_reporte.md) |
| Guía de estudio contestada | [BMJE_1410093_guia.md](BMJE_1410093_guia.md) |
| Tablero de tareas | [GitHub Projects](https://github.com/users/johan-bm/projects/1/views/1) |

## Requisitos

- Docker Engine con Docker Compose v2 (`docker compose version`). En Windows/macOS basta Docker Desktop.
- Git.
- Conexión a internet la primera vez (descarga imágenes y dependencias) y para los estilos Bootstrap, que se cargan desde un CDN.

## Puesta en marcha (3 comandos)

### Linux

```bash
git clone https://github.com/johan-bm/veterinaria-plus-app.git
cd veterinaria-plus-app
cp .env.example .env            # único paso previo
sudo docker compose up --build
```

### Windows y macOS (Docker Desktop)

```bash
git clone https://github.com/johan-bm/veterinaria-plus-app.git
cd veterinaria-plus-app
cp .env.example .env            # único paso previo
docker compose up --build
```

> En Linux, `sudo` evita el error `permission denied` y se usa solo en los comandos `docker`, no en `git` ni en `cp`. Si tu usuario ya pertenece al grupo `docker`, puedes omitirlo.

La primera vez tarda entre 3 y 8 minutos (compila el proyecto dentro de Docker). Cuando termine, abre **http://localhost:8080**.

Para dejarlo en segundo plano usa `sudo docker compose up -d --build` (Linux) o `docker compose up -d --build` (Windows y macOS).

## Usuarios de prueba

La aplicación **no tiene autenticación**: se entra directamente a http://localhost:8080 sin usuario ni contraseña.

Al iniciar se cargan datos de ejemplo para probar de inmediato: 2 propietarios, 2 mascotas (Firulais y Michi), 2 veterinarios, 2 medicamentos (uno con stock bajo, que activa la alerta de inicio) y 2 citas, además de los catálogos de especies y especialidades.

## API REST

Además de las pantallas, la aplicación expone una API JSON bajo `/api` (la misma URL base: `http://localhost:8080`).

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/mascotas?texto=` | Lista las mascotas; `texto` filtra por nombre, especie o propietario |
| GET | `/api/mascotas/{id}` | Detalle de una mascota (404 si no existe) |
| POST | `/api/mascotas` | Crea una mascota (201 con su `Location`; 400 si faltan datos) |
| GET | `/api/citas?desde=&hasta=` | Lista las citas; con `desde` y `hasta` (AAAA-MM-DD) filtra por rango |
| GET | `/api/citas/{id}` | Detalle de una cita (404 si no existe) |
| POST | `/api/citas` | Agenda una cita (201; **409** si el veterinario ya tiene otra en ese horario) |
| GET | `/api/medicamentos` | Catálogo de medicamentos con el indicador `stockBajo` |
| GET | `/api/medicamentos/stock-bajo` | Solo los medicamentos por debajo del mínimo |

```bash
curl http://localhost:8080/api/mascotas
curl -X POST http://localhost:8080/api/mascotas -H "Content-Type: application/json" \
     -d '{"nombre":"Rex","especieId":1,"propietarioId":1}'
```

Los errores se devuelven como JSON (RFC 9457) con el estado HTTP correspondiente.

## Comandos útiles

En Linux antepón `sudo` a estos comandos.

| Acción | Comando |
|---|---|
| Ver el estado de los 3 contenedores | `docker compose ps` |
| Ver la bitácora de la aplicación | `docker compose logs -f app` |
| Detener (los datos **se conservan**) | `docker compose down` |
| Volver a iniciar | `docker compose up -d` |
| Detener y **borrar los datos** | `docker compose down -v` |
| Cambiar el puerto | editar `APP_PORT` en `.env` y repetir `docker compose up -d` |

## Pruebas unitarias

Sin instalar Java ni Maven (se ejecutan dentro de un contenedor):

```bash
# Linux
sudo docker run --rm -v "$PWD/app":/app:Z -w /app maven:3.9-eclipse-temurin-21 mvn -B verify

# Windows y macOS
docker run --rm -v "$PWD/app":/app:Z -w /app maven:3.9-eclipse-temurin-21 mvn -B verify
```

Ejecuta las 103 pruebas con H2 en memoria y verifica que la cobertura de JaCoCo sea de al menos 60 %. El reporte HTML queda en `app/target/site/jacoco/index.html`.
Con Java 21 y Maven instalados también sirve `cd app && mvn verify`.

## Estructura del repositorio

```
compose.yaml            Orquesta los 3 servicios (db, app, nginx) y el volumen
.env.example            Plantilla de configuración sin secretos reales (se copia a .env)
app/                    Código de la aplicación (web + API REST) + Dockerfile (2 etapas) + pom.xml + pruebas
nginx/                  Dockerfile y nginx.conf del proxy reverso
db/                     Dockerfile de PostgreSQL
.github/workflows/      Pipeline de CI/CD (GitHub Actions)
imagenes/               Diagramas usados en el reporte
BMJE_1410093_*.md       Reporte técnico y guía de estudio
```

## Arquitectura

```
Navegador → nginx (:8080→80) → app Spring Boot (:8080 interno) → db PostgreSQL (:5432 interno)
                                                                     └─ volumen veterinaria_datos
```

Solo nginx publica un puerto al equipo. El detalle está en el [reporte técnico](BMJE_1410093_reporte.md).

## Problemas comunes

| Síntoma | Solución |
|---|---|
| `Falta .env - ejecuta: cp .env.example .env` | Copia la plantilla: `cp .env.example .env` |
| `permission denied` al usar docker (Linux) | Antepón `sudo` a los comandos, o agrega tu usuario al grupo `docker` (`sudo usermod -aG docker $USER`) y vuelve a iniciar sesión |
| El puerto 8080 está ocupado | Cambia `APP_PORT` en `.env` (por ejemplo 9090) |
| La aplicación queda *unhealthy* con `password authentication failed` (ya había ejecutado el proyecto antes o cambié la contraseña en `.env`) | PostgreSQL solo lee la contraseña al crear el volumen `veterinaria_datos`, que se reutiliza aunque cambies de carpeta. Ejecuta `docker compose down -v` (con `sudo` en Linux si hace falta) y vuelve a iniciar |
| La página no tiene estilos | Verifica tu conexión a internet (Bootstrap se carga desde un CDN) |
