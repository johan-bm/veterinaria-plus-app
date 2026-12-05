# Reporte técnico: Veterinaria+

**Tecnologías Computacionales I (LINC49)** · Facultad de Ingeniería, UAEMéx · Periodo 2026B

| | |
|---|---|
| **Alumno** | Johan Emmanuel Bárcenas Mena |
| **Cuenta** | 1410093 |
| **Profesor** | Dr. J. Servin |
| **Proyecto** | Veterinaria+, sistema de gestión de una clínica veterinaria |
| **Repositorio** | https://github.com/johan-bm/veterinaria-plus-app |

## Índice

1. Descripción del proyecto
2. Requisitos y alcance
3. Arquitectura
4. Modelo de datos
5. Contenedores y despliegue local
6. Modelo de servicio y de despliegue en la nube
7. Decisiones de diseño
8. Pruebas y calidad
9. Gestión del proyecto: commits, tablero y pipeline
10. Limitaciones y trabajo futuro
11. Código de terceros y herramientas de apoyo
12. Referencias

Anexo. Evidencias de cumplimiento

---

## 1. Descripción del proyecto

Veterinaria+ es una aplicación web que permite a una clínica veterinaria administrar **propietarios, mascotas, veterinarios, citas, medicamentos** y generar **reportes** de citas. Las clínicas pequeñas suelen llevar agendas en papel u hojas de cálculo, lo que produce citas empalmadas, información dispersa y falta de control del inventario de medicamentos.

El proyecto se desarrolló en dos etapas:

1. **Etapa de ingeniería de software:** aplicación monolítica en Java con arquitectura en capas, patrones de diseño, pruebas unitarias y pipeline de integración continua.
2. **Etapa de Tecnologías Computacionales I (esta entrega):** empaquetado en **tres contenedores Docker** (Nginx, aplicación y PostgreSQL) que se levantan con un solo comando, siguiendo los capítulos 2 y 3 de Grubor (2017), más la ampliación del pipeline y el análisis de despliegue en la nube.

## 2. Requisitos y alcance

### 2.1 Funcionalidades

| Módulo | Qué permite |
|---|---|
| Propietarios | Alta, edición, baja y listado, con validación de teléfono y correo. |
| Mascotas | Alta, edición, baja y búsqueda por nombre, especie o propietario. |
| Veterinarios | Alta y administración con cédula profesional y especialidad. |
| Citas | Agendar una cita y cambiar su estado (Agendada → Confirmada → Completada, o Cancelada con motivo). **Rechaza citas empalmadas** del mismo veterinario. |
| Medicamentos | Catálogo con existencias y mínimo; reposición de stock; alerta en la pantalla de inicio si hay stock bajo. |
| Reportes | Citas de un rango de fechas con estadísticas por estado. |
| API REST | Consulta de mascotas, citas y medicamentos y alta de mascotas y citas en JSON bajo `/api` (sección 3.4). |
| Idiomas | Interfaz en español, inglés y francés; la elección se recuerda en una cookie. |

### 2.2 Reglas de negocio

- Un veterinario no puede tener dos citas agendadas o confirmadas que se crucen en fecha y hora.
- La hora de inicio debe ser anterior a la de fin y la fecha no puede estar en el pasado.
- Una cita completada no se puede cancelar; una cancelada no se puede modificar.
- No se puede descontar más stock del que existe.
- El correo del propietario y la cédula del veterinario no se repiten.

### 2.3 Requisitos no funcionales

Portabilidad (se ejecuta igual en cualquier equipo con Docker), persistencia (los datos sobreviven a `docker compose down`), mantenibilidad (capas y patrones), internacionalización, estado de salud consultable (`/actuator/health`) y calidad medida (pruebas con cobertura mínima en el *build*).

## 3. Arquitectura

![Diagrama de arquitectura: contenedores y capas](imagenes/arquitectura.png)

*Figura 1. Tres contenedores en una red de Docker. Solo Nginx publica un puerto al equipo.*

El navegador llega a **Nginx** (puerto 8080 del equipo, 80 del contenedor), que reenvía las peticiones a la **aplicación Spring Boot** por su nombre de servicio (`http://app:8080`). La aplicación consulta a **PostgreSQL** (`db:5432`) y los datos se guardan en el volumen `veterinaria_datos`.

### 3.1 Capas de la aplicación (MVC con capa de servicios)

| Capa | Responsabilidad |
|---|---|
| Vista (Thymeleaf) | Páginas HTML generadas en el servidor, con fragmentos reutilizables y textos traducidos. |
| Controlador (Spring MVC) | Recibe la petición, valida el formulario y devuelve la vista. |
| Servicio | Reglas de negocio y transacciones. |
| Repositorio (Spring Data JPA) | Acceso a la base de datos, incluida la consulta que detecta empalmes de horario. |
| Modelo (entidades JPA) | Nueve entidades que heredan de `EntidadBase` (id y fechas de auditoría). |

### 3.2 Patrones de diseño

| Patrón | Dónde se aplica |
|---|---|
| Template Method | `EntidadBase` define id y auditoría que heredan todas las entidades. |
| Service Layer | Interfaz genérica `ServicioCrud` y sus implementaciones. |
| Repository | Interfaces `JpaRepository`. |
| Strategy | `EstrategiaDisponibilidad`: la regla de empalme se puede cambiar sin tocar `CitaServiceImpl`. |
| Observer | Cada cambio de estado de una cita publica un evento que escucha `CambioEstadoCitaListener`. |
| Builder | `Tratamiento.Builder` para campos opcionales. |
| DTO | `CitaDTO`, `MascotaDTO` y `CitaResumenDTO` separan el formulario de las entidades. |

### 3.3 Flujo de una petición: guardar una mascota

```mermaid
sequenceDiagram
    participant N as Navegador
    participant X as nginx
    participant A as app (Spring Boot)
    participant D as db (PostgreSQL)
    N->>X: POST /mascotas (formulario)
    X->>A: reenvía con Host y puerto originales
    A->>A: valida el formulario (Bean Validation)
    A->>D: INSERT mascota (JPA/Hibernate)
    D-->>A: confirmación
    A-->>X: 302 redirección relativa a /mascotas
    X-->>N: 302 /mascotas
    N->>X: GET /mascotas
    X->>A: reenvía
    A->>D: SELECT mascotas
    A-->>N: HTML con el listado actualizado
```

### 3.4 API REST

Junto a las pantallas, la aplicación expone una API JSON bajo `/api` (paquete `api`) que reutiliza la misma capa de servicios, de modo que **las reglas de negocio son idénticas** por ambos caminos.

| Método y ruta | Función | Respuestas |
|---|---|---|
| `GET /api/mascotas?texto=` | Lista o busca mascotas | 200 |
| `GET /api/mascotas/{id}` | Detalle de una mascota | 200, 404 |
| `POST /api/mascotas` | Crea una mascota | 201 con `Location`, 400 |
| `GET /api/citas?desde=&hasta=` | Lista citas, con filtro opcional por rango de fechas | 200 |
| `GET /api/citas/{id}` | Detalle de una cita | 200, 404 |
| `POST /api/citas` | Agenda una cita validando disponibilidad | 201, 400, **409** si hay empalme |
| `GET /api/medicamentos` | Catálogo con indicador `stockBajo` | 200 |
| `GET /api/medicamentos/stock-bajo` | Medicamentos por debajo del mínimo | 200 |

- Las respuestas usan *records* (`MascotaRespuesta`, `CitaRespuesta`, `MedicamentoRespuesta`) en lugar de las entidades JPA, para no exponer relaciones internas ni provocar referencias circulares al serializar.
- `ApiExceptionHandler` traduce las excepciones de negocio a JSON estándar (RFC 9457): `RecursoNoEncontradoException` → 404, `ReglaDeNegocioException` → 409 y datos inválidos → 400 con el detalle por campo. Solo aplica a los `@RestController`, por lo que las pantallas web conservan su manejo propio.
- Ejemplo: `curl http://localhost:8080/api/mascotas` devuelve las mascotas de ejemplo en JSON.

## 4. Modelo de datos

![Modelo entidad-relación](imagenes/modelo_er.png)

*Figura 2. Nueve tablas. Verde: catálogos precargados. Naranja: control de existencias.*

- Un **propietario** tiene varias **mascotas**; una mascota tiene varias **citas**; cada cita es de un **veterinario**.
- **Especie** y **Especialidad** son catálogos que se precargan al iniciar con `data.sql` (Canino, Felino, Ave, Conejo, Roedor, Reptil; Medicina General, Cirugía, Dermatología, Odontología, Cardiología, Nutrición).
- Al iniciar también se cargan **datos de ejemplo** (2 propietarios, 2 mascotas, 2 veterinarios, 2 medicamentos y 2 citas). El script es idempotente: no duplica datos al reiniciar.
- Hibernate crea y actualiza las tablas (`ddl-auto: update`).

## 5. Contenedores y despliegue local

Cada servicio tiene su propio `Dockerfile` y `.dockerignore`, y `compose.yaml` los orquesta.

| Servicio | Contenedor | Imagen | Puerto | Función |
|---|---|---|---|---|
| `db` | `veterinaria-db` | `veterinaria-db:1.0` (`db/Dockerfile`, parte de `postgres:15`) | 5432 interno | Base de datos con volumen `veterinaria_datos`. |
| `app` | `veterinaria-app` | `veterinaria-app:1.0` (`app/Dockerfile`, 2 etapas) | 8080 interno | Aplicación Spring Boot. |
| `nginx` | `veterinaria-nginx` | `veterinaria-nginx:1.0` (`nginx/Dockerfile`, parte de `nginx:stable-alpine`) | **8080 → 80** | Proxy reverso y única entrada. |

### 5.1 Cómo se relaciona con el libro (Grubor, 2017)

| Elemento del libro | Aplicación en el proyecto |
|---|---|
| `FROM`, imágenes base | Las tres imágenes parten de una base oficial. |
| `COPY`, `RUN` encadenado con `&&`, capas | `COPY nginx.conf`; instalación de `wget` y limpieza en un solo `RUN`; `pom.xml` se copia antes que el código para aprovechar la caché. |
| `WORKDIR`, `ENV`, `EXPOSE`, `USER` | `WORKDIR /app`, `ENV SPRING_PROFILES_ACTIVE=docker`, `EXPOSE 8080` y `EXPOSE 80`, y usuario `veterinaria` sin privilegios. |
| Volúmenes y datos fuera del contenedor | Volumen nombrado `veterinaria_datos`. |
| `docker build`, `run -p`, `ps`, `logs`, `exec`, `inspect` | Equivalentes en `docker compose up --build`, `ports`, `docker compose ps`, `logs`, `exec` e `inspect`. |
| Servicio descompuesto en web, aplicación y base de datos (cap. 3) | Nginx + Spring Boot + PostgreSQL. |

Más allá del libro: Docker Compose, el `Dockerfile` de dos etapas, los *healthchecks* con `depends_on` y la publicación de imágenes.

### 5.2 Características del despliegue

- **Dockerfile de dos etapas** (`app/Dockerfile`): la primera etapa (Maven y JDK 21) compila; la segunda conserva solo el JRE y el `.jar`. La imagen final es más pequeña y no contiene código fuente ni herramientas de compilación.
- **Usuario sin privilegios:** la aplicación corre como `veterinaria`, no como `root`.
- **Orden de arranque con salud:** `db` (healthcheck `pg_isready`) → `app` (`/actuator/health`) → `nginx`. Con `depends_on: condition: service_healthy` cada servicio espera al anterior.
- **Exposición mínima:** solo Nginx publica puerto; la base de datos no es accesible desde fuera.
- **Persistencia:** el volumen sobrevive a `docker compose down`; solo `down -v` lo borra.
- **Configuración sin secretos en el repositorio:** `.env` está en `.gitignore`; se versiona `.env.example` con valores de demostración. El código y las imágenes no contienen contraseñas: las toman de variables de entorno al arrancar (`application-docker.yml` exige `DB_PASSWORD` sin valor por defecto).

## 6. Modelo de servicio y de despliegue en la nube

### 6.1 Situación actual

La aplicación se entrega para ejecutarse **localmente** con Docker en un equipo del usuario. Por eso, estrictamente, **no usa un modelo de servicio en la nube** y su modelo de despliegue es **local (privado)**: el propio usuario controla el equipo y los datos.

### 6.2 Cómo se llevaría a la nube

![Modelo de servicio y de despliegue](imagenes/despliegue_nube.png)

*Figura 3. De la ejecución local a IaaS y a PaaS. Más a la derecha, el proveedor administra más capas.*

| Aspecto | IaaS (máquina virtual con Docker) | PaaS (contenedores administrados + PostgreSQL administrado) |
|---|---|---|
| Qué administra el cliente | SO, parches, Docker, copias de seguridad, TLS, actualizaciones | Solo imágenes, configuración y datos |
| Esfuerzo operativo | Alto | Bajo |
| Control | Total | Menor |
| Escalamiento | Manual | Automático o por parámetro |
| Encaje con el proyecto | `compose.yaml` se usa casi igual | Se reutilizan las imágenes de `ghcr.io`; la base se sustituye por un servicio administrado |

**Modelo de despliegue recomendado:** nube **pública**. Una nube privada o híbrida no se justifica para una clínica pequeña sin requisitos de residencia de datos.

**Recomendación: PaaS de contenedores con PostgreSQL administrado.** El equipo es pequeño, el sistema tiene solo tres servicios y la carga es de decenas de usuarios; no hace falta Kubernetes. No se eligió **FaaS** porque la aplicación es un monolito con arranque de varios segundos (el arranque en frío afectaría la latencia) y su tráfico, aunque bajo, es continuo en horario laboral.

### 6.3 Responsabilidad compartida

| Elemento | Responsable en IaaS | Responsable en PaaS |
|---|---|---|
| Hardware y centro de datos | Proveedor | Proveedor |
| Sistema operativo y parches | **Cliente** | Proveedor |
| Motor de contenedores | **Cliente** | Proveedor |
| Código, imágenes y dependencias | **Cliente** | **Cliente** |
| Configuración de acceso y contraseñas | **Cliente** | **Cliente** |
| Datos de la clínica y respaldos | **Cliente** | Compartido (el servicio administrado ofrece respaldos; el cliente decide retención y acceso) |

### 6.4 Qué faltaría para producción

Autenticación de usuarios, TLS (HTTPS) en el proxy, gestor de secretos en lugar de `.env`, respaldos automáticos con restauración probada, registros y métricas centralizados y varias réplicas de la aplicación. Estos puntos se analizan en el ejercicio 30 de la [guía de estudio](BMJE_1410093_guia.md).

## 7. Decisiones de diseño

| Decisión | Alternativas consideradas | Razón |
|---|---|---|
| Monolito MVC con Spring Boot | Microservicios | Un equipo de una persona y un dominio pequeño: un solo despliegue y transacciones simples. |
| Pantallas renderizadas en el servidor (Thymeleaf) y una API REST complementaria | Solo API REST con una aplicación de página única | Menos piezas y sin JavaScript propio para la interfaz; la API reutiliza los mismos servicios para integraciones. |
| PostgreSQL | H2 o MySQL | Base relacional robusta y la imagen oficial es ligera. H2 se usa solo en pruebas. |
| Nginx como proxy reverso | Publicar directamente la aplicación | Un único punto de entrada; la aplicación y la base quedan sin exponer. |
| Dockerfile de dos etapas | Una sola etapa con Maven y JDK | Imagen final más pequeña y segura; cualquiera compila sin instalar Java. |
| `nginx.conf` copiado a la imagen | Montarlo como volumen | Evita problemas de permisos de SELinux en Fedora y hace la imagen autocontenida. |
| `Host $http_host` y redirecciones relativas | `Host $host` | Con `$host` se perdía el puerto y, tras guardar un formulario, el navegador era redirigido a `localhost:80`. Se corrigió conservando el puerto y usando `server.tomcat.use-relative-redirects`. |
| Healthchecks y `depends_on: service_healthy` | Solo `depends_on` | La aplicación no arranca hasta que la base realmente acepta conexiones. |
| Volumen con nombre fijo | Directorio del equipo (*bind mount*) | Persistencia independiente de la carpeta y sin problemas de permisos. |
| `data.sql` idempotente con `defer-datasource-initialization` | Scripts manuales | Los catálogos y los datos de ejemplo se cargan solos y sin duplicarse. |
| Carga `EAGER` en relaciones usadas por las vistas | `open-in-view` | Con `open-in-view: false` la vista no puede cargar relaciones perezosas; se prefirió cargarlas explícitamente. |
| `.env` ignorado y `.env.example` versionado | Contraseñas en `compose.yaml` | Ningún secreto queda en el repositorio ni en las imágenes. |
| Un `Dockerfile` también para `db` | Usar `postgres:15` directamente | Cada servicio queda definido, etiquetado y versionado de la misma forma; no cambia su comportamiento. |
| Umbral de cobertura de 60 % | 80 % (inicial) | Se documenta en el `pom.xml`; se prefirió un umbral alcanzable y verificado en cada *build* antes que uno que no se cumple. |

## 8. Pruebas y calidad

| Nivel | Qué se prueba | Cómo se ejecuta |
|---|---|---|
| Unitarias | 103 pruebas (JUnit 5, Mockito): 89 sobre servicios, controladores web, estrategia de disponibilidad, repositorios y modelo, y 14 sobre la API REST (códigos 200, 201, 400, 404 y 409); base H2 en memoria | `cd app && mvn verify` o el comando de Docker del README |
| Cobertura | JaCoCo mide la cobertura; el *build* falla si baja del 60 % (≈ 62 % antes de añadir la API; el valor vigente está en el reporte del pipeline) | Incluida en `mvn verify`; reporte en `app/target/site/jacoco/index.html` |
| Integración / humo | Se levantan los tres contenedores con `compose.yaml`, se consulta `/actuator/health` y `/mascotas`, y se comprueba que los datos persisten tras `down` y `up` | Job `compose-smoke-test` del pipeline |
| Manual | Flujo de uso completo (tabla siguiente) | Siguiendo el README |

**Pruebas manuales de aceptación** (se ejecutan en un directorio vacío, con `git clone`, `cp .env.example .env` y `docker compose up --build`):

| # | Prueba | Resultado esperado |
|---|---|---|
| 1 | Abrir `http://localhost:8080` | Panel principal con estilos y alerta de stock bajo. |
| 2 | Registrar un propietario con un correo inválido | Mensaje de validación traducido. |
| 3 | Registrar una mascota y guardar | El navegador permanece en `localhost:8080` y muestra el listado. |
| 4 | Agendar dos citas del mismo veterinario en horarios que se cruzan | La segunda se rechaza con mensaje de error. |
| 5 | Cambiar el estado de una cita (confirmar, completar, cancelar con motivo) | Mensaje de éxito y estado actualizado. |
| 6 | Generar un reporte por rango de fechas | Listado y estadísticas por estado. |
| 7 | Cambiar el idioma a inglés y francés | Toda la interfaz cambia y se conserva al recargar. |
| 8 | `docker compose down` y luego `docker compose up -d` | Los registros creados siguen presentes. |
| 9 | `curl http://localhost:8080/api/mascotas` | JSON con las mascotas de ejemplo (Firulais y Michi). |
| 10 | `POST /api/citas` con un horario que se empalma | Respuesta 409 con el motivo en JSON. |

Los datos de ejemplo permiten ejecutar estas pruebas sin capturar nada previamente.

## 9. Gestión del proyecto: commits, tablero y pipeline

- **Control de versiones:** Git y GitHub. Los commits describen cada cambio (modelo y servicios, pruebas, pipeline, reestructuración, contenedores y documentación).
- **Tablero de tareas:** [GitHub Projects de Veterinaria+](https://github.com/users/johan-bm/projects/1/views/1), con las columnas *Todo*, *In Progress* y *Done* y tarjetas vinculadas a *issues* del repositorio anterior del proyecto, [johan-bm/veterinaria-plus](https://github.com/johan-bm/veterinaria-plus/issues). La versión que se evalúa es la de `veterinaria-plus-app`.
- **Pipeline de integración y entrega continuas** (`.github/workflows/ci-cd.yml`):

![Pipeline de CI/CD](imagenes/pipeline_ci_cd.png)

*Figura 4. Etapas principales: pruebas con cobertura, prueba de humo con Docker Compose y publicación de imágenes. Antes de ellas se ejecuta una comprobación de entregables.*

Antes de las tres etapas, el job **verify-deliverables** comprueba que existan los archivos obligatorios en la raíz, el permiso de ejecución de los scripts `.sh` (si los hay) y que `.env.example` no contenga secretos evidentes.

1. **build-and-test:** compila, ejecuta las 103 pruebas y verifica la cobertura de JaCoCo; conserva los reportes como artefactos.
2. **compose-smoke-test:** copia `.env.example` a `.env`, levanta los tres servicios, comprueba las pantallas, la hoja de estilos y la API a través de Nginx, y verifica que un registro creado por la API persista después de `down` y `up`.
3. **publish-images:** solo al integrar a `main`, construye y publica las imágenes `veterinaria-plus-app-app`, `veterinaria-plus-app-nginx` y `veterinaria-plus-app-db` en GitHub Container Registry con las etiquetas del SHA del *commit* y `latest`. Usa el `GITHUB_TOKEN` del propio flujo, sin guardar secretos.

## 10. Limitaciones y trabajo futuro

- **No hay autenticación ni roles:** cualquier persona con acceso a la URL puede usar el sistema.
- **Historial clínico y tratamientos** están implementados en el modelo y los servicios y verificados con pruebas unitarias, pero **sus pantallas no existen**.
- La **API REST** cubre mascotas, citas y medicamentos; propietarios y veterinarios solo se administran desde la interfaz web y la API no tiene autenticación.
- Bootstrap se carga desde un **CDN**: sin internet las pantallas pierden sus estilos.
- Las credenciales de `.env.example` son de **demostración**; en un uso real deben cambiarse antes del primer arranque.
- El historial de Git conserva, en versiones antiguas, una contraseña de desarrollo local (`veterinaria_pass`) que la versión actual ya no usa; no debe reutilizarse.
- La cobertura es de ≈ 62 %, por encima del mínimo exigido pero con margen de mejora.
- Falta HTTPS, respaldos automáticos y observabilidad (sección 6.4).

## 11. Código de terceros y herramientas de apoyo

### 11.1 Bibliotecas y componentes (no escritos por el autor)

| Componente | Uso | Licencia |
|---|---|---|
| Spring Boot 3.4.0 (Spring MVC, Data JPA, Validation, Actuator) | Framework de la aplicación | Apache 2.0 |
| Hibernate 6.6 | Persistencia | LGPL 2.1 |
| Thymeleaf | Plantillas HTML | Apache 2.0 |
| PostgreSQL JDBC, H2 | Controlador de base de datos; base en memoria para pruebas | BSD-2 / MPL 2.0 |
| JUnit 5, Mockito, AssertJ | Pruebas | EPL 2.0 / MIT |
| JaCoCo 0.8.12 | Cobertura | EPL 2.0 |
| Bootstrap 5.3.3 y Bootstrap Icons 1.11.3 (por CDN) | Estilos e iconos | MIT |
| Imágenes `postgres:15`, `nginx:stable-alpine`, `eclipse-temurin:21-jre-jammy`, `maven:3.9-eclipse-temurin-21` | Bases de los contenedores | Según cada imagen |
| Acciones de GitHub: `checkout`, `setup-java`, `upload-artifact`, `setup-buildx`, `login`, `build-push` | Pipeline | MIT |

## 12. Referencias

- Grubor, S. (2017). *Deployment with Docker*. Packt Publishing.
- Mell, P., y Grance, T. (2011). *The NIST definition of cloud computing* (SP 800-145). National Institute of Standards and Technology. https://doi.org/10.6028/NIST.SP.800-145
- Gamma, E., Helm, R., Johnson, R., y Vlissides, J. (1994). *Design patterns: Elements of reusable object-oriented software*. Addison-Wesley.
- Docker, Inc. *Docker documentation* y *Compose file reference*. https://docs.docker.com/
- VMware / Broadcom. *Spring Boot reference documentation*. https://docs.spring.io/spring-boot/
- PostgreSQL Global Development Group. *PostgreSQL 15 documentation*. https://www.postgresql.org/docs/15/
- Nginx, Inc. *NGINX documentation*. https://nginx.org/en/docs/
- Bootstrap team. *Bootstrap 5.3 documentation*. https://getbootstrap.com/docs/5.3/
- JaCoCo project. *JaCoCo documentation*. https://www.jacoco.org/jacoco/trunk/doc/
- GitHub, Inc. *GitHub Actions documentation*. https://docs.github.com/actions

---

## Anexo. Evidencias de cumplimiento

Las capturas E1 a E6 se tomaron el 4 de diciembre de 2026 en un equipo con Windows, siguiendo el README sobre un clon limpio del repositorio. La ejecución de referencia del pipeline es [CI/CD #4](https://github.com/johan-bm/veterinaria-plus-app/actions/runs/47472431655) (commit `c63a742`), en la que terminaron con éxito sus seis *jobs*.

### A.1 Entregables

| Entregable (criterio) | Dónde está | Evidencia |
|---|---|---|
| Código de la aplicación: interfaz, API y base de datos (2) | [`app/`](app/) | E2, E3 y E5 |
| `Dockerfile` por servicio y `.dockerignore` (3) | [`app/`](app/), [`nginx/`](nginx/), [`db/`](db/) | E1 y E8: las tres imágenes se construyen y publican |
| `compose.yaml` que levanta todos los servicios (4) | [`compose.yaml`](compose.yaml) | E1 y *job* `compose-smoke-test` |
| Guía de estudio contestada (5) | [`BMJE_1410093_guia.md`](BMJE_1410093_guia.md) | 30 ejercicios con procedimiento |
| Historial de commits, tablero y pipeline (6) | [Commits](https://github.com/johan-bm/veterinaria-plus-app/commits/main), [tablero](https://github.com/users/johan-bm/projects/1/views/1), [`ci-cd.yml`](.github/workflows/ci-cd.yml) | E7, E8 y E9 |
| `.env.example` sin contraseñas reales y sin secretos (7) | [`.env.example`](.env.example), [`.gitignore`](.gitignore) | *Job* `verify-deliverables`; `.env` no se versiona ni se copia a la imagen (ver la nota sobre el historial en la sección 10) |
| Reporte técnico (1 y 8) | Este documento | Secciones 3 (arquitectura), 6 (nube), 7 (decisiones), 8 (pruebas), 11 (código de terceros) y 12 (referencias) |

### A.2 Comprobaciones previas al envío

| Comprobación | Resultado | Evidencia |
|---|---|---|
| El reporte y la guía tienen el nombre indicado y están en la raíz | Cumple | *Job* `verify-deliverables` |
| Clonar el repositorio y seguir el README | Cumple | E1 (carpeta `prueba-limpia`) |
| `docker compose up --build` levanta todo; el único paso previo es copiar `.env.example` a `.env` | Cumple | E1 y *job* `compose-smoke-test` |
| Scripts de arranque con permiso de ejecución | No aplica: el proyecto no usa scripts `.sh` | *Job* `verify-deliverables` |
| Las contraseñas de prueba del README coinciden con la base de datos | No aplica: la aplicación no tiene autenticación | [README](README.md) |
| Los datos se conservan después de `down` y `up` | Cumple | E3, E4 y *job* `compose-smoke-test`, que crea un registro y verifica que siga |
| Las pruebas se ejecutan y la interfaz se ve con sus estilos | Cumple | E6 y E2 |

### A.3 Capturas

**E1.** Los tres servicios en ejecución desde un clon limpio; `db` y `app` en estado *healthy*.

![Evidencia E1](imagenes/evidencias/01-contenedores.png)

**E2.** Pantalla de inicio con estilos y alerta de stock bajo.

![Evidencia E2](imagenes/evidencias/02-inicio.png)

**E3.** Registro `PruebaEvidencia` creado desde la interfaz, antes de reiniciar.

![Evidencia E3](imagenes/evidencias/03-antes.png)

**E4.** El mismo registro después de `docker compose down` y `docker compose up -d`.

![Evidencia E4](imagenes/evidencias/04-despues.png)

**E5.** Respuesta JSON de `GET /api/mascotas`, que incluye el registro creado.

![Evidencia E5](imagenes/evidencias/05-api.png)

**E6.** Final de `mvn -B verify`: reglas de cobertura cumplidas y `BUILD SUCCESS`.

![Evidencia E6](imagenes/evidencias/06-pruebas.png)

**E7.** Ejecución #4 del pipeline terminada con éxito.

![Evidencia E7](imagenes/evidencias/07-pipeline.png)

**E8.** Imágenes de los tres servicios publicadas en GitHub Container Registry.

![Evidencia E8](imagenes/evidencias/08-imagenes.png)

**E9.** Tablero de tareas del proyecto.

![Evidencia E9](imagenes/evidencias/09-tablero.png)
