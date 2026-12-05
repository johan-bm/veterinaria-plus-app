# Guía de estudio contestada

**Tecnologías Computacionales I (LINC49)** · Licenciatura en Ingeniería en Computación, UAEMéx · Periodo 2026B

**Alumno:** Johan Emmanuel Bárcenas Mena · **Cuenta:** 1410093

Los precios y parámetros de proveedores son los datos hipotéticos de la guía. Las unidades decimales se indican donde aplican (1 GB = 1 000 MB).

## Índice

1. Clasificación de servicios
2. Disponibilidad compuesta
3. Volumen de datos IoT y cómputo en el borde
4. Responsabilidad compartida ante un incidente
5. Diagnóstico de un Dockerfile
6. Reparto de CPU con cgroups
7. Planificación de memoria y bin packing
8. Volúmenes y permisos UID/GID
9. Depuración de un Deployment y Service en Kubernetes
10. Aritmética de actualizaciones progresivas
11. Quórum y zonas de disponibilidad
12. Agotamiento de puertos efímeros
13. Descubrimiento de servicios
14. Endurecimiento de contenedores
15. Punto de equilibrio: FaaS frente a una máquina virtual
16. Concurrencia y arranque en frío
17. Diseño orientado a eventos e idempotencia
18. ¿Sin servidor o contenedores?
19. Métricas DORA a partir de una bitácora
20. Revisión de un pipeline de GitHub Actions
21. Ruta crítica de un pipeline
22. Idempotencia en gestión de configuración
23. Pronóstico ágil y ley de Little en Kanban
24. El event loop de Dart
25. Bloqueo del hilo principal en Android
26. Reintentos con retroceso exponencial
27. Caché HTTP y consumo de datos
28. Secretos en aplicaciones móviles
29. Monitoreo de invernaderos de extremo a extremo
30. De Docker Compose a producción

---

## Unidad 1. Cómputo en la nube

---

### 1. Clasificación de servicios (Ejercicio 1.1, ★)

**Pregunta**

Para cada caso indique el modelo de servicio (IaaS, PaaS, SaaS o FaaS) y el modelo de despliegue. Justifique en una línea los casos que podrían clasificarse de más de una forma.

- (a) Una universidad renta máquinas virtuales en un proveedor público e instala ahí su propio sistema de control escolar.
- (b) Un hospital usa un clúster de OpenStack en su propio centro de datos, que sólo usan sus áreas internas.
- (c) Varias alcaldías comparten una plataforma de trámites operada por el gobierno estatal.
- (d) Un equipo sube su código Python y la plataforma lo ejecuta cada vez que llega un archivo a un *bucket*.
- (e) Una empresa usa correo y procesador de textos web por suscripción.
- (f) Una tienda tiene su base de datos en un centro de datos propio y usa un proveedor público para absorber la demanda del Buen Fin.

**Procedimiento**

Se identifica qué administra el cliente: sólo el sistema y sus aplicaciones (IaaS), sólo el código (PaaS/FaaS) o nada más que sus datos y usuarios (SaaS). El despliegue se decide por quién usa y quién es dueño de la infraestructura.

**Respuesta**

| Caso | Servicio | Despliegue | Justificación |
|---|---|---|---|
| (a) | IaaS | Público | Renta máquinas virtuales; la universidad administra el SO y su sistema. |
| (b) | IaaS | Privado | OpenStack ofrece cómputo, red y almacenamiento bajo demanda; infraestructura de uso exclusivo del hospital. |
| (c) | SaaS | Comunitario | Aplicación lista para usarse, compartida por organizaciones con un fin común. Si cada alcaldía desplegara su propio código sería PaaS. |
| (d) | FaaS (PaaS) | Público | Sólo se aporta código, que se ejecuta por evento sin administrar servidores. Se asume nube pública, el caso típico. |
| (e) | SaaS | Público | Aplicaciones web consumidas por suscripción. |
| (f) | IaaS | Híbrido | Centro de datos propio (privado) más un proveedor público que aporta máquinas virtuales en picos de demanda (*cloud bursting*). |

---

### 2. Disponibilidad compuesta (Ejercicio 1.2, ★★)

**Pregunta**

Una aplicación web tiene tres componentes en serie: un proxy Nginx (A = 99.9 %), una API y una base de datos (A = 99.95 %). Cada instancia de la API tiene A = 99.5 %.

- (a) Calcule la disponibilidad del sistema con *una* instancia de la API y el tiempo de caída esperado en un mes de 30 días, en minutos.
- (b) Repita el cálculo con *dos* réplicas independientes de la API detrás del proxy.
- (c) Con dos réplicas de la API, ¿cuál componente limita ahora la disponibilidad? Proponga una mejora y explique por qué duplicar la base de datos no equivale a multiplicar las probabilidades de falla como se hizo con la API.

**Procedimiento**

Fórmulas: serie, A = ΠAᵢ; paralelo, A = 1 − Π(1 − Aᵢ); caída mensual = (1 − A) × 43 200 min.

(a) A = 0.999 × 0.995 × 0.9995 = 0.99351. Caída = (1 − 0.99351) × 43 200 = 0.006492 × 43 200 = 280.5 min.

(b) API en paralelo: A_API = 1 − (1 − 0.995)² = 1 − 2.5×10⁻⁵ = 0.999975.
A = 0.999 × 0.999975 × 0.9995 = 0.99848. Caída = 0.0015245 × 43 200 = 65.9 min.

(c) De los 65.9 min, el proxy aporta ≈ 43.2 min (0.1 %) y la base de datos ≈ 21.6 min (0.05 %). Con un segundo proxy: A_proxy = 1 − 0.001² = 0.999999, y A = 0.999999 × 0.999975 × 0.9995 = 0.99947, es decir, ≈ 22.7 min de caída al mes.

La base de datos tiene estado. El producto 1 − Π(1 − Aᵢ) supone fallas independientes y réplicas intercambiables. Con una base de datos las réplicas deben sincronizarse (retraso de replicación, riesgo de perder o duplicar escrituras), requieren elección de líder y conmutación (el *failover* cuenta como caída, hay riesgo de *split-brain*) y sus fallas están correlacionadas (una migración defectuosa o la falla de la misma zona las afecta a todas).

**Respuesta**

- (a) A = 99.351 %; caída ≈ 280.5 min/mes (≈ 4 h 40 min).
- (b) A = 99.848 %; caída ≈ 65.9 min/mes.
- (c) Limita el proxy Nginx. Mejora: segundo proxy (o balanceador administrado), con lo que la caída baja a ≈ 22.7 min/mes. Duplicar la base de datos no multiplica probabilidades porque hay estado, sincronización, *failover* y fallas correlacionadas.

---

### 3. Volumen de datos IoT y cómputo en el borde (Ejercicio 1.3, ★★)

**Pregunta**

Una red agrícola tiene 5 000 sensores. Cada uno envía una lectura de 200 bytes cada 10 segundos, y el protocolo agrega un 30 % de sobrecarga.

- (a) Calcule el volumen diario (GB) y anual (TB) que llega a la nube, y el ancho de banda promedio en Mbps. Use unidades decimales.
- (b) Se instala un *gateway* de borde que agrega las lecturas de cada sensor en un mensaje por minuto de 120 bytes útiles (mínimo, máximo, promedio y marca de tiempo), con la misma sobrecarga. Calcule el nuevo volumen diario y el factor de reducción.
- (c) Mencione dos riesgos de la agregación en el borde y una condición en la que *no* sería aceptable.

**Procedimiento**

(a) Bytes por lectura = 200 × 1.3 = 260 B. Lecturas por sensor al día = 86 400 / 10 = 8 640.
Diario = 5 000 × 8 640 × 260 B = 1.1232×10¹⁰ B = 11.23 GB.
Anual = 11.232 GB × 365 = 4 099.7 GB = 4.10 TB.
Ancho de banda = (5 000 × 260 B) / 10 s = 130 000 B/s × 8 = 1.04 Mbps.

(b) Mensaje = 120 × 1.3 = 156 B; 1 440 mensajes por sensor al día.
Diario = 5 000 × 1 440 × 156 B = 1.1232×10⁹ B = 1.12 GB.
Factor = 11.232 / 1.1232 = 10 (seis lecturas de 260 B = 1 560 B por minuto frente a 156 B).

(c) Riesgos: (1) pérdida de resolución, porque picos o eventos breves quedan ocultos tras mínimo/máximo/promedio y el dato crudo no se recupera; (2) el *gateway* es un punto único de falla y añade hasta 60 s de latencia (si falla se pierde el minuto en curso).

**Respuesta**

- (a) 11.23 GB/día; 4.10 TB/año; 1.04 Mbps.
- (b) 1.12 GB/día; factor de reducción 10×.
- (c) Riesgos: pérdida de resolución y *gateway* como punto único de falla con mayor latencia. No es aceptable en alarmas o control en tiempo real que exijan reacción en segundos (heladas, incendio, sobrecalentamiento) ni cuando se necesiten datos crudos para auditoría o entrenamiento de modelos.

---

### 4. Responsabilidad compartida ante un incidente (Ejercicio 1.4, ★★★)

**Pregunta**

Una startup despliega su API en máquinas virtuales de un proveedor IaaS. Ocurren tres incidentes: (i) falla un disco físico del proveedor; (ii) un atacante explota una vulnerabilidad de OpenSSL que no se parcheó en el SO de la VM; (iii) un *bucket* de almacenamiento con respaldos queda configurado como público. Para cada incidente indique de quién es la responsabilidad. Después explique qué cambiaría en (ii) si la API migrara a FaaS y a SaaS, y por qué (iii) sigue siendo responsabilidad del cliente en *cualquier* modelo.

**Procedimiento**

Se ubica cada incidente en la capa de la pila que lo origina y se aplica el modelo de responsabilidad compartida: mientras más alto el nivel de servicio, más capas administra el proveedor; los datos y el control de acceso siempre son del cliente.

**Respuesta**

| Incidente | Responsable | Razón |
|---|---|---|
| (i) Falla de disco físico | Proveedor | El hardware y el centro de datos son infraestructura que opera el proveedor en IaaS. |
| (ii) OpenSSL sin parchar en el SO de la VM | Cliente | En IaaS el cliente administra SO, parches, *runtime* y aplicación. |
| (iii) Bucket de respaldos público | Cliente | La configuración de acceso a sus datos siempre es del cliente. |

- **(ii) en FaaS:** el proveedor administra y parcha SO y *runtime*, por lo que esa falla deja de ser del cliente. Sigue siendo suyo el código y las dependencias que empaqueta (una biblioteca vulnerable dentro de la función).
- **(ii) en SaaS:** el proveedor se encarga de toda la pila, incluido el software; el cliente sólo gestiona datos, usuarios y permisos.
- **(iii) en cualquier modelo:** los datos y el control de acceso (políticas, permisos, cifrado, compartición) quedan del lado del cliente. El proveedor ofrece los mecanismos, pero sólo el cliente decide quién accede a sus datos.

---

## Unidad 2. Contenedores y orquestadores

---

### 5. Diagnóstico de un Dockerfile (Ejercicio 2.1, ★★)

**Pregunta**

Analice el siguiente `Dockerfile` de una API en FastAPI. Tiempos medidos: `apt-get` 90 s, `pip install` 120 s y el resto despreciable.

```dockerfile
FROM python:3.12-slim
WORKDIR /code
COPY . .
RUN apt-get update && apt-get install -y gcc libpq-dev
RUN pip install -r requirements.txt
RUN rm -rf /var/lib/apt/lists/*
CMD uvicorn app.main:app --host 0.0.0.0 --port 8000
```

- (a) Un desarrollador cambia una línea de `app/main.py` y reconstruye. ¿Qué capas se reconstruyen y cuánto tarda? Reordene el archivo para que el mismo cambio tarde menos de 5 s.
- (b) Explique por qué la línea 6 no reduce el tamaño de la imagen y corríjala.
- (c) Con la forma *shell* de `CMD`, `docker stop` tarda siempre unos 10 s en detener el contenedor. Explique la causa (piense en qué proceso es el PID 1) y corríjala.
- (d) Proponga una construcción multietapa (*multi-stage*) que elimine `gcc` de la imagen final, y un `.dockerignore` mínimo.

**Procedimiento**

(a) `COPY . .` (línea 3) incluye `app/main.py`: al cambiar, se invalida su caché y la de todas las capas posteriores. Se reconstruyen las líneas 3 a 6 (`CMD` sólo agrega metadatos). Tiempo = 90 s (apt-get) + 120 s (pip) ≈ 210 s.
Reordenamiento: lo que menos cambia primero (dependencias del sistema), después `requirements.txt` y `pip install`, y al final el código. Así el mismo cambio sólo invalida `COPY . .` y `CMD` (menos de 1 s). El archivo ya incluye las correcciones de (b) y (c):

```dockerfile
FROM python:3.12-slim
WORKDIR /code
RUN apt-get update && apt-get install -y --no-install-recommends gcc libpq-dev \
    && rm -rf /var/lib/apt/lists/*
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
```

(b) Cada `RUN` crea una capa de sólo lectura. Un `rm` en una capa posterior sólo agrega una marca de borrado; los archivos siguen en la capa de `apt-get` y el tamaño no baja. Se borra en la misma instrucción `RUN` que instala (primera instrucción `RUN` del archivo corregido).

(c) En forma *shell*, Docker ejecuta `/bin/sh -c uvicorn ...`: el PID 1 es `sh` y uvicorn es su hijo. `docker stop` envía SIGTERM al PID 1; `sh` no lo reenvía, el proceso no termina y Docker espera 10 s antes de enviar SIGKILL. Con la forma *exec* (arreglo JSON), uvicorn es el PID 1 y recibe SIGTERM directamente.

(d) La etapa *builder* compila con gcc; la imagen final sólo copia el entorno virtual y la biblioteca de ejecución `libpq5`:

```dockerfile
# Etapa 1: compilación (contiene gcc)
FROM python:3.12-slim AS builder
WORKDIR /build
RUN apt-get update && apt-get install -y --no-install-recommends gcc libpq-dev \
    && rm -rf /var/lib/apt/lists/*
COPY requirements.txt .
RUN python -m venv /opt/venv \
    && /opt/venv/bin/pip install --no-cache-dir -r requirements.txt

# Etapa 2: imagen final (sin gcc)
FROM python:3.12-slim
RUN apt-get update && apt-get install -y --no-install-recommends libpq5 \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --uid 1000 --create-home app
COPY --from=builder /opt/venv /opt/venv
ENV PATH="/opt/venv/bin:$PATH"
WORKDIR /code
COPY --chown=app:app . .
USER app
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
```

`.dockerignore` mínimo (evita enviar archivos innecesarios o sensibles al contexto y mejora el uso de la caché):

```
.git
__pycache__/
*.pyc
.venv/
.env
tests/
Dockerfile
.dockerignore
```

**Respuesta**

- (a) Se reconstruyen las líneas 3 a 6: ≈ 210 s. Con el reordenamiento, < 1 s.
- (b) El borrado en otra capa sólo la oculta; se corrige con `&& rm -rf /var/lib/apt/lists/*` en el mismo `RUN` que instala.
- (c) El PID 1 es `sh`, que no reenvía SIGTERM; se corrige con la forma *exec* de `CMD`.
- (d) Construcción multietapa y `.dockerignore` como arriba.

---

### 6. Reparto de CPU con cgroups (Ejercicio 2.2, ★★★)

**Pregunta**

En un anfitrión con 2 núcleos se ejecutan tres contenedores intensivos en CPU: A con `--cpu-shares 1024`, B con `2048` y C con `512`.

- (a) Si los tres procesos son *multihilo* y siempre tienen trabajo, ¿qué fracción de núcleo recibe cada uno?
- (b) Repita el cálculo si cada proceso es de *un solo hilo*. (Pista: un hilo no puede usar más de un núcleo; redistribuya el excedente.)
- (c) ¿Qué recibe A si B y C están ociosos? Compare con `--cpus 0.5`.
- (d) Escriba los valores de `--cpu-period` y `--cpu-quota` equivalentes a `--cpus 1.5`.

**Procedimiento**

Suma de pesos = 1 024 + 2 048 + 512 = 3 584. Con contención, fracciónᵢ = wᵢ / Σw.

(a) A = (1 024 / 3 584) × 2 = 0.571; B = (2 048 / 3 584) × 2 = 1.143; C = (512 / 3 584) × 2 = 0.286 (suma = 2).

(b) B tendría derecho a 1.143, pero un hilo sólo usa 1 núcleo: se limita a 1.0 y el excedente (0.143) se redistribuye entre A y C según sus pesos. Quedan 2 − 1 = 1 núcleo para A y C, en proporción 1 024 : 512 = 2 : 1, es decir, A = 0.667 y C = 0.333.

(c) `--cpu-shares` sólo actúa con contención: si B y C están ociosos, A puede usar todo lo que sus hilos permitan. En cambio `--cpus 0.5` es un tope duro (cuota 50 000 µs por periodo de 100 000 µs), aunque el anfitrión esté libre.

(d) `--cpus 1.5` equivale a cuota / periodo = 1.5; con periodo de 100 000 µs, la cuota es 150 000 µs.

**Respuesta**

- (a) A = 0.571, B = 1.143, C = 0.286 núcleos.
- (b) A = 0.667, B = 1.000, C = 0.333 núcleos.
- (c) A usa hasta 2 núcleos si es multihilo (1 si es de un solo hilo). `--cpus 0.5` nunca pasa de 0.5 núcleos.
- (d) `--cpu-period=100000 --cpu-quota=150000`.

---

### 7. Planificación de memoria y bin packing (Ejercicio 2.3, ★★)

**Pregunta**

Un servicio corre con Gunicorn y 4 *workers* Uvicorn. Cada *worker* usa 150 MB en estado estable y el proceso maestro 60 MB.

- (a) Proponga un límite `--memory` con un margen de 25 % y explique qué ocurre si el contenedor lo rebasa.
- (b) El clúster tiene nodos de 4 GB, de los cuales 0.5 GB están reservados para el SO y el agente. ¿Cuántas réplicas caben por nodo? ¿Cuántos nodos se necesitan para 14 réplicas, si debe sobrevivir la caída de un nodo sin perder capacidad?
- (c) Grubor advierte sobre el "efecto cascada" de aumentar las asignaciones de recursos. Explíquelo con este ejemplo si el límite sube a 1 GB.

**Procedimiento**

(a) Estado estable = 4 × 150 + 60 = 660 MB. Con margen de 25 %: 660 × 1.25 = 825 MB. Si el contenedor rebasa el límite, el *OOM killer* del kernel termina un proceso del cgroup (normalmente un *worker*); si es el PID 1, el contenedor termina con código 137 (*OOMKilled*) y la política de reinicio o el orquestador lo vuelve a levantar.

(b) Memoria útil por nodo = 4 − 0.5 = 3.5 GB = 3 500 MB. Réplicas por nodo = 3 500 / 825 = 4.24, es decir, 4.
Para sobrevivir a la caída de un nodo (N + 1): 4 × (n − 1) ≥ 14 → n − 1 ≥ 3.5 → n − 1 = 4 → n = 5. Al caer uno quedan 4 × 4 = 16 ≥ 14 réplicas.

(c) Con límite de 1 000 MB: réplicas por nodo = 3 500 / 1 000 = 3. Con N + 1: 3 × (n − 1) ≥ 14 → n − 1 = 5 → n = 6.
Un aumento de 21 % en la reserva por réplica (825 → 1 000 MB) sube 20 % el número de nodos (5 → 6) y deja 500 MB ociosos por nodo, aunque el consumo real siga siendo 660 MB. Asignar más recursos a cada contenedor reduce la densidad y obliga a más nodos.

**Respuesta**

- (a) `--memory 825m`. Al rebasarlo, el OOM killer termina un proceso del contenedor (código 137 si es el PID 1).
- (b) 4 réplicas por nodo; 5 nodos (4 sin tolerancia a fallas, 5 con la caída de un nodo).
- (c) Con 1 GB caben 3 réplicas por nodo y se necesitan 6 nodos: más reserva por réplica implica más nodos y mayor costo.

---

### 8. Volúmenes y permisos UID/GID (Ejercicio 2.4, ★★)

**Pregunta**

Una imagen ejecuta su proceso como `USER app`, que tiene UID 1000. El operador ejecuta:

```
docker run -v /srv/uploads:/data/uploads mi-api:1.0
```

El directorio `/srv/uploads` del anfitrión pertenece a `root:root` con permisos 755. La API falla con *Permission denied* al escribir.

- (a) Explique la causa en términos de UID numéricos.
- (b) Proponga dos correcciones adecuadas y explique por qué `chmod 777` es una mala corrección.
- (c) ¿Por qué el problema no ocurre si se usa un *volumen nombrado* vacío en lugar del montaje *bind*, siempre que la imagen ya contenga `/data/uploads` con dueño `app`?

**Procedimiento**

(a) Un montaje *bind* conserva el dueño y los permisos numéricos del anfitrión. `/srv/uploads` pertenece a UID 0 con modo 755: sólo root puede escribir. El proceso del contenedor corre como UID 1000, que cae en la categoría "otros" (r-x), por lo que recibe *Permission denied*. Los permisos se evalúan por UID/GID numérico, no por nombre de usuario.

(b) Correcciones:

1. Dar el directorio al UID del contenedor: `sudo chown -R 1000:1000 /srv/uploads`.
2. Usar un grupo común: `sudo chgrp 2000 /srv/uploads && sudo chmod 775 /srv/uploads` y ejecutar con `--group-add 2000`.

`chmod 777` permite leer, escribir y borrar a cualquier usuario o proceso del anfitrión y de otros contenedores; viola el mínimo privilegio y no resuelve la causa (la desalineación de UID/GID).

(c) Un volumen nombrado vacío se inicializa con el contenido y los permisos que la imagen tiene en el punto de montaje: Docker copia `/data/uploads` con dueño `app` (UID 1000) al volumen la primera vez que se monta. Con un *bind* se ve siempre el directorio del anfitrión.

**Respuesta**

- (a) El proceso (UID 1000) intenta escribir en un directorio de UID 0 con modo 755.
- (b) `chown 1000:1000` o grupo común con `chmod 775` y `--group-add`. `chmod 777` abre el directorio a todos y no corrige la causa.
- (c) El volumen nombrado hereda dueño y permisos de la imagen; el *bind* no.

---

### 9. Depuración de un Deployment y Service en Kubernetes (Ejercicio 2.5, ★★★)

**Pregunta**

El siguiente manifiesto se aplica sin errores, pero `curl http://api/` desde otro Pod no responde y, durante los despliegues, los usuarios reciben errores 502.

```yaml
apiVersion: apps/v1
kind: Deployment
metadata: { name: api }
spec:
  replicas: 3
  selector: { matchLabels: { app: api-web } }
  template:
    metadata: { labels: { app: api-web } }
    spec:
      containers:
        - name: api
          image: registro.mx/api:latest
          ports: [ { containerPort: 8000 } ]
          livenessProbe:
            httpGet: { path: /salud-bd, port: 8000 }
---
apiVersion: v1
kind: Service
metadata: { name: api }
spec:
  selector: { app: api }
  ports: [ { port: 80, targetPort: 80 } ]
```

Identifique **cinco** problemas, explique la consecuencia de cada uno y proponga su corrección. Explique en particular por qué una sonda de *liveness* que consulta la base de datos puede causar una falla en cascada.

**Procedimiento**

Se compara cada campo con lo que Kubernetes necesita: el selector del Service contra las etiquetas del Pod, el puerto destino contra el puerto real, las sondas y la imagen.

| # | Problema | Consecuencia | Corrección |
|---|---|---|---|
| 1 | Selector del Service `app: api`; el Pod tiene `app: api-web` | El Service no tiene *endpoints*; `curl http://api/` no responde | `selector: { app: api-web }` |
| 2 | `targetPort: 80` y la aplicación escucha en 8000 | Aun con *endpoints*, las conexiones se rechazan | `targetPort: 8000` |
| 3 | Sin `readinessProbe` | Los Pods nuevos reciben tráfico antes de estar listos; en el *rolling update* provocan los 502 | Agregar `readinessProbe` en un *endpoint* ligero y `maxUnavailable: 0` |
| 4 | `livenessProbe` consulta la base de datos (`/salud-bd`) | Si la BD falla o se satura, todos los Pods fallan la sonda y se reinician a la vez | Liveness sólo del proceso (`/vivo`, con `initialDelaySeconds`); las dependencias van en readiness |
| 5 | Imagen `:latest` | No es reproducible ni identifica la versión; `set image` con el mismo *tag* no dispara *rollout* y no hay *rollback* claro | Etiqueta inmutable (versión o SHA del *commit*) |

Falla en cascada: si la base de datos se degrada, las 3 réplicas fallan la sonda al mismo tiempo y el kubelet las reinicia, aunque la aplicación estuviera sana y reiniciar no arregle la BD. Se pierde toda la capacidad de servicio y, al reiniciarse todas a la vez, reconectan en masa (*thundering herd*), agravando la saturación. Un reinicio sólo debe depender del estado del propio proceso.

**Respuesta**

Los cinco problemas y sus correcciones están en la tabla. Manifiesto corregido:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata: { name: api }
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate: { maxSurge: 1, maxUnavailable: 0 }
  selector: { matchLabels: { app: api-web } }
  template:
    metadata: { labels: { app: api-web } }
    spec:
      containers:
        - name: api
          image: registro.mx/api:1.4.2
          ports: [ { containerPort: 8000 } ]
          readinessProbe:
            httpGet: { path: /listo, port: 8000 }
            periodSeconds: 5
          livenessProbe:
            httpGet: { path: /vivo, port: 8000 }
            initialDelaySeconds: 15
            periodSeconds: 10
---
apiVersion: v1
kind: Service
metadata: { name: api }
spec:
  selector: { app: api-web }
  ports: [ { port: 80, targetPort: 8000 } ]
```

---

### 10. Aritmética de actualizaciones progresivas (Ejercicio 2.6, ★★)

**Pregunta**

- (a) Un Deployment tiene `replicas: 10`, `maxSurge: 25 %` y `maxUnavailable: 25 %`. Kubernetes redondea *hacia arriba* el *surge* y *hacia abajo* la indisponibilidad. ¿Cuál es el número máximo de Pods simultáneos y el mínimo de Pods disponibles durante la actualización?
- (b) En Docker Swarm, un servicio con 12 réplicas se actualiza con `--update-parallelism 3 --update-delay 15s`. Cada tarea tarda 20 s en reemplazarse y quedar sana. Estime la duración total de la actualización.
- (c) La versión nueva cambia el nombre de un campo en la respuesta JSON. Explique qué problema aparece durante (b) y cómo lo resuelve un despliegue *blue-turquoise-green* (Grubor, Cap. 7).

**Procedimiento**

(a) *maxSurge* = 25 % × 10 = 2.5 → 3 (hacia arriba). *maxUnavailable* = 25 % × 10 = 2.5 → 2 (hacia abajo). Máximo de Pods = 10 + 3 = 13. Mínimo disponibles = 10 − 2 = 8.

(b) Lotes = 12 / 3 = 4. Cada lote tarda 20 s y entre lotes hay 15 s de espera (3 esperas): 4 × 20 + 3 × 15 = 80 + 45 = 125 s.

(c) Durante los 125 s conviven réplicas con la versión vieja y la nueva. Si el campo JSON cambia de nombre, los clientes que esperan el nombre anterior reciben respuestas incompatibles de las réplicas nuevas (y al revés), con errores intermitentes según la réplica atendida. En *blue-turquoise-green*, primero se despliega una versión intermedia "turquesa" compatible con ambas (responde con el campo viejo y el nuevo); luego se migran los consumidores al nombre nuevo; por último se despliega la versión "verde" que elimina el campo viejo.

**Respuesta**

- (a) Máximo 13 Pods; mínimo 8 disponibles.
- (b) ≈ 125 s (≈ 2 min).
- (c) Conviven versiones incompatibles y los clientes reciben errores intermitentes. Con *blue-turquoise-green* nunca coexisten versiones incompatibles, porque la versión intermedia soporta ambos nombres.

---

### 11. Quórum y zonas de disponibilidad (Ejercicio 2.7, ★★)

**Pregunta**

- (a) Complete la tabla de tolerancia a fallas para clústeres con 1 a 7 nodos administradores (Raft). ¿Por qué 4 administradores no son mejores que 3?
- (b) Se tienen 5 administradores repartidos en 2 zonas de disponibilidad (3+2). ¿Qué ocurre si cae la zona con 3 nodos? Compare con 3 zonas (2+2+1).
- (c) ¿Qué deja de funcionar y qué sigue funcionando en un clúster Swarm que perdió el quórum?

**Procedimiento**

(a) Mayoría = parte entera de (n / 2) + 1; fallas toleradas = parte entera de (n − 1) / 2.

(b) Con 3+2: si cae la zona de 3, quedan 2, menos que el quórum de 3. Con 2+2+1: la caída de cualquier zona deja al menos 3 administradores (4 si cae la de 1).

(c) Sin quórum el plano de control no puede acordar cambios de estado, pero los contenedores ya iniciados siguen en sus nodos.

**Respuesta**

(a)

| Administradores (n) | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|
| Mayoría (quórum) | 1 | 2 | 2 | 3 | 3 | 4 | 4 |
| Fallas toleradas | 0 | 0 | 1 | 1 | 2 | 2 | 3 |

Con 4 administradores el quórum sube a 3 y se siguen tolerando sólo 1 falla, igual que con 3; el cuarto nodo agrega otro punto que puede fallar sin ganar tolerancia. Por eso se usan cantidades impares.

- (b) En 3+2, si cae la zona de 3 el clúster pierde el quórum (2 < 3); si cae la de 2, sigue operando con 3. En 2+2+1, la caída de cualquier zona completa conserva el quórum.
- (c) Dejan de funcionar las operaciones de gestión (crear, actualizar o escalar servicios, unir nodos, modificar secretos y redes) y no se reprograman tareas caídas. Siguen funcionando los contenedores ya en ejecución y, por tanto, el servicio que atienden. Se recupera restableciendo administradores o con `docker swarm init --force-new-cluster`.

---

### 12. Agotamiento de puertos efímeros (Ejercicio 2.8, ★★★)

**Pregunta**

Un servicio que corre en contenedores abre una conexión TCP nueva hacia la misma base de datos (IP y puerto fijos) por cada petición y la cierra al terminar. El anfitrión usa `ip_local_port_range = 32768 60999` y los sockets permanecen 60 s en `TIME_WAIT`.

- (a) ¿Cuántas conexiones nuevas por segundo puede sostener hacia ese destino antes de agotar los puertos?
- (b) El servicio recibe 600 peticiones/s y empiezan errores intermitentes `EADDRNOTAVAIL`. Calcule la capacidad si se amplía el rango a `25000 65000`, como en Grubor (Cap. 7). ¿Es suficiente? ¿Qué precaución exige ese cambio?
- (c) Proponga la solución de fondo y explique por qué es mejor que ajustar el kernel.

**Procedimiento**

Con destino fijo, cada conexión cerrada retiene su puerto de origen 60 s en `TIME_WAIT`. Tasa máxima ≈ puertos del rango / 60 s.

(a) Puertos = 60 999 − 32 768 + 1 = 28 232. Tasa = 28 232 / 60 ≈ 470 conexiones/s.

(b) Con 600 > 470 se agotan los puertos. Rango ampliado: 65 000 − 25 000 + 1 = 40 001 puertos; capacidad = 40 001 / 60 ≈ 666 conexiones/s, mayor que 600 pero con sólo 11 % de margen. Precaución: el rango efímero no debe traslaparse con puertos en los que escuchen servicios del anfitrión o de los contenedores (por ejemplo 27017 o el rango 30000–32767 de NodePort); de lo contrario una conexión saliente puede ocupar un puerto que un servicio necesita después y su *bind* fallará.

(c) Reutilizar conexiones con un *pool* de conexiones persistentes (en la aplicación o con un proxy como PgBouncer): las 600 peticiones/s se atienden con decenas de conexiones abiertas, sin *handshake* por petición, con menos latencia y carga en la BD y casi sin `TIME_WAIT`. Ajustar el kernel sólo eleva el techo y el problema reaparece al crecer la carga.

**Respuesta**

- (a) ≈ 470 conexiones nuevas/s.
- (b) ≈ 666 conexiones/s: suficiente para 600/s, con 11 % de margen. Hay que evitar traslapes con puertos de servicios.
- (c) *Pool* de conexiones persistentes, porque elimina la causa (abrir y cerrar una conexión por petición) en lugar de subir el techo.

---

### 13. Descubrimiento de servicios (Ejercicio 2.9, ★★)

**Pregunta**

Compare los patrones de descubrimiento del lado del cliente y del lado del servidor (Grubor, Cap. 4) con respecto a: dónde vive la lógica de balanceo, número de saltos de red, acoplamiento del cliente con el registro y comportamiento cuando una instancia muere entre dos consultas. Indique a cuál de los dos patrones corresponde un `Service ClusterIP` de Kubernetes y a cuál el DNS interno de Docker Compose con varias réplicas.

**Procedimiento**

Se compara quién elige la instancia (el cliente o un intermediario) y qué consecuencias tiene sobre saltos, acoplamiento y tolerancia a instancias caídas.

**Respuesta**

| Aspecto | Del lado del cliente | Del lado del servidor |
|---|---|---|
| Lógica de balanceo | En el cliente: consulta el registro y elige instancia | En un balanceador o proxy intermedio |
| Saltos de red | 1 hacia la instancia (más la consulta al registro) | 2: cliente → balanceador → instancia |
| Acoplamiento | El cliente depende del registro y de una biblioteca de balanceo | El cliente sólo conoce la dirección del balanceador |
| Instancia que muere entre dos consultas | El cliente puede conservar una lista obsoleta (caché o TTL) y recibir errores; necesita reintentos | El balanceador la detecta con *health checks* y deja de enviarle tráfico; el cliente no se entera |

- **Service ClusterIP:** lado del servidor (IP virtual; kube-proxy reparte entre los Pods de los *endpoints*).
- **DNS interno de Docker Compose con varias réplicas:** lado del cliente (el nombre del servicio devuelve varias IP, con DNS *round-robin*, y el cliente elige, con el riesgo de caché obsoleta).

---

### 14. Endurecimiento de contenedores (Ejercicio 2.10, ★★)

**Pregunta**

Un compañero propone ejecutar el siguiente contenedor para que un *dashboard* pueda "ver todos los contenedores":

```
docker run -d --privileged -p 80:80 \
  -v /var/run/docker.sock:/var/run/docker.sock dashboard:1.0
```

Explique por qué montar el *socket* de Docker equivale a dar acceso de `root` al anfitrión, describa un ataque concreto en dos comandos, y reescriba la ejecución aplicando mínimo privilegio con `--cap-drop`, `--cap-add`, `--read-only` y `--tmpfs` (Grubor, Cap. 6).

**Procedimiento**

`/var/run/docker.sock` es la API del demonio Docker, que corre como root. Quien lo alcanza puede crear contenedores con cualquier configuración, por ejemplo montar el sistema de archivos del anfitrión; `--privileged` agrega además todas las capacidades y acceso a dispositivos.

Ataque en dos comandos, desde el contenedor del *dashboard*, cuyo CLI usa el socket montado:

```
docker run -d --name pwn -v /:/host alpine sleep infinity
docker exec -it pwn chroot /host /bin/sh     # shell de root sobre el SO del anfitrión
```

Para el mínimo privilegio, el *dashboard* no recibe el socket: se aísla en un proxy de sólo lectura (GET de contenedores) dentro de una red interna, y el *dashboard* corre sin `--privileged`.

**Respuesta**

```
docker network create --internal mon

docker run -d --name socket-proxy --network mon --read-only \
  --cap-drop ALL --security-opt no-new-privileges \
  -e CONTAINERS=1 -e POST=0 \
  -v /var/run/docker.sock:/var/run/docker.sock:ro \
  tecnativa/docker-socket-proxy

docker run -d --name dashboard --network mon -p 80:80 \
  --read-only --tmpfs /tmp --tmpfs /var/run \
  --cap-drop ALL --cap-add NET_BIND_SERVICE \
  --security-opt no-new-privileges \
  -e DOCKER_HOST=tcp://socket-proxy:2375 \
  dashboard:1.0
```

El filtrado lo hace el proxy (`CONTAINERS=1`, `POST=0`); el modo `:ro` del montaje no restringe la API. `--cap-drop ALL` elimina todas las capacidades y `--cap-add NET_BIND_SERVICE` devuelve sólo la necesaria para el puerto 80; `--read-only` y `--tmpfs` limitan la escritura a rutas temporales.

---

## Unidad 3. Modelo de cómputo sin servidor

---

### 15. Punto de equilibrio: FaaS frente a una máquina virtual (Ejercicio 3.1, ★★)

**Pregunta**

Precios hipotéticos: FaaS cobra $0.20 por millón de invocaciones más $0.0000166667 por GB·s. Una VM capaz de atender toda la carga cuesta $70/mes. La función usa 512 MB y tarda 200 ms en promedio. Ignore la capa gratuita.

- (a) Calcule el costo por invocación y el número de invocaciones mensuales a partir del cual la VM es más barata. Exprésalo también en peticiones por segundo promedio (mes de 30 días).
- (b) Al subir la memoria a 1 024 MB la duración baja a 110 ms. ¿Cambia el punto de equilibrio? ¿Cuándo convendría el cambio de todos modos?
- (c) Mencione dos costos que este modelo ignora y que favorecen a FaaS, y uno que favorece a la VM.

**Procedimiento**

Costo por invocación = p_req + m · t · p_GB·s, con m en GB y t en s. p_req = $0.20 / 10⁶ = $2.0×10⁻⁷; p_GB·s = $1.66667×10⁻⁵. Mes = 30 días = 2 592 000 s. Punto de equilibrio: N* = 70 / costo por invocación.

(a) GB·s = 0.5 × 0.2 = 0.1, que cuesta 0.1 × 1.66667×10⁻⁵ = $1.6667×10⁻⁶.
Costo por invocación = 2.0×10⁻⁷ + 1.6667×10⁻⁶ = $1.867×10⁻⁶ (≈ $1.87 por millón).
N* = 70 / 1.867×10⁻⁶ ≈ 3.75×10⁷ invocaciones/mes. En tasa: 3.75×10⁷ / 2 592 000 ≈ 14.5 peticiones/s.

(b) GB·s = 1 × 0.11 = 0.11, que cuesta $1.8333×10⁻⁶; costo por invocación = 1.8333×10⁻⁶ + 2.0×10⁻⁷ = $2.033×10⁻⁶ (+8.9 %).
N* = 70 / 2.033×10⁻⁶ ≈ 3.44×10⁷ invocaciones/mes ≈ 13.3 req/s.
El punto de equilibrio baja 8.2 %. El cambio conviene de todos modos cuando importa la latencia (la duración baja 45 %: 200 → 110 ms), cuando hay límite de concurrencia (L = λW baja con menor W) o cuando la carga real queda lejos del punto de equilibrio y la diferencia de costo es pequeña.

(c) Favorecen a FaaS: (1) operación de la VM (parches, monitoreo, personal); (2) alta disponibilidad y capacidad ociosa: una sola VM es punto único de falla y duplicarla duplica el costo, además de sobredimensionarla para picos. Favorece a la VM: los servicios por petición que acompañan a FaaS (API Gateway, registros, transferencia de datos) se suman al costo por invocación.

**Respuesta**

- (a) $1.867×10⁻⁶ por invocación; N* ≈ 3.75×10⁷ invocaciones/mes (≈ 14.5 req/s). Por debajo, FaaS es más barato; por encima, la VM de $70.
- (b) Sí cambia: N* ≈ 3.44×10⁷ invocaciones/mes (≈ 13.3 req/s). Conviene cuando importa la latencia, hay límite de concurrencia o la carga está lejos del equilibrio.
- (c) A favor de FaaS: operación de la VM y alta disponibilidad/capacidad ociosa. A favor de la VM: costos por petición de servicios acompañantes (API Gateway, registros, transferencia).

---

### 16. Concurrencia y arranque en frío (Ejercicio 3.2, ★★)

**Pregunta**

Una función HTTP recibe 300 peticiones/s con duración promedio de 250 ms. La cuenta tiene un límite de 50 ejecuciones concurrentes.

- (a) ¿Cuántas ejecuciones concurrentes se necesitan? ¿Qué ocurre con el límite actual y cuál es el rendimiento máximo?
- (b) La latencia en caliente es 80 ms y un arranque en frío agrega 900 ms. Si el 2 % de las peticiones sufre arranque en frío, calcule la latencia promedio y estime el percentil 99. Explique por qué el promedio engaña.
- (c) Proponga dos técnicas para reducir el impacto del arranque en frío y una desventaja de cada una.

**Procedimiento**

(a) Ley de Little: L = λW = 300 × 0.25 = 75 ejecuciones concurrentes. El límite es 50 < 75, así que la cuenta se satura. Rendimiento máximo = 50 / 0.25 s = 200 req/s; los 100 req/s restantes (33 %) se rechazan (*throttling*, HTTP 429) o se encolan. Hay que subir el límite a 75 o más (en la práctica con margen, por ejemplo 100).

(b) Promedio = 0.98 × 80 + 0.02 × (80 + 900) = 78.4 + 19.6 = 98 ms.
Percentil 99: como el 2 % (más del 1 %) de las peticiones sufre arranque en frío, el percentil 99 cae dentro de ese grupo: p99 ≈ 80 + 900 = 980 ms. El promedio engaña porque diluye la cola: 98 ms parece cercano a los 80 ms en caliente, pero 1 de cada 50 usuarios espera ≈ 12 veces más.

(c) Técnicas: (1) concurrencia aprovisionada o instancias precalentadas, que elimina el arranque en frío pero se paga capacidad ociosa y se pierde parte del modelo de pago por uso; (2) reducir el paquete y la inicialización (dependencias mínimas, *runtime* ligero, inicializar fuera del manejador), que requiere esfuerzo de desarrollo y tiene un límite.

**Respuesta**

- (a) 75 ejecuciones concurrentes; con el límite de 50 el rendimiento máximo es 200 req/s y se rechaza el 33 %.
- (b) Promedio 98 ms; p99 ≈ 980 ms. El promedio oculta la cola de latencia.
- (c) Concurrencia aprovisionada (costo de capacidad ociosa) y reducción del paquete e inicialización (esfuerzo y límite de mejora).

---

### 17. Diseño orientado a eventos e idempotencia (Ejercicio 3.3, ★★★)

**Pregunta**

Se diseña un flujo sin servidor: al subir una foto al *bucket* `fotos`, una función genera una miniatura de 200 px y registra los metadatos en una tabla. La primera versión guarda la miniatura *en el mismo bucket* con el prefijo `mini-`.

- (a) Explique el defecto grave de esta versión y su efecto en costos.
- (b) El servicio de eventos garantiza entrega *al menos una vez*. Describa qué puede duplicarse y cómo hacer la función idempotente.
- (c) La función tiene la política IAM de abajo. Reescríbala con mínimo privilegio.

  ```json
  { "Effect": "Allow", "Action": "s3:*", "Resource": "*" }
  ```

- (d) La función construye la consulta con `f"INSERT ... VALUES ('{evento['nombre']}')"`. Explique el ataque de *inyección por evento* y su corrección.

**Procedimiento**

(a) La miniatura (`mini-...`) se guarda en el mismo bucket que dispara el evento, por lo que su creación invoca de nuevo la función, que genera la miniatura de la miniatura, y así sin fin (ciclo recursivo). Las invocaciones, el cómputo y el almacenamiento crecen sin límite hasta saturar la cuenta. Solución: escribir en otro bucket (`fotos-mini`) o filtrar el disparador por prefijo/sufijo, y poner un límite de concurrencia y alarmas de presupuesto.

(b) El mismo evento puede llegar dos o más veces, lo que duplica el registro de metadatos (y cualquier efecto colateral, como un correo). La función se hace idempotente con: una clave determinista (por ejemplo bucket + objeto + *ETag*) como llave primaria; una escritura condicional (`INSERT ... ON CONFLICT DO NOTHING` o `attribute_not_exists`); y un nombre de miniatura derivado de la clave, de modo que repetirla sobrescribe el mismo objeto.

(c) Lectura sólo del bucket de origen, escritura sólo del de miniaturas y sólo la operación necesaria en la tabla (ver respuesta).

(d) El nombre del archivo lo controla quien sube la foto y es un dato no confiable. Un archivo llamado `x'); DROP TABLE fotos; --` convierte la consulta interpolada en `INSERT ... VALUES ('x'); DROP TABLE fotos; --')`, que ejecuta SQL arbitrario. Corrección: consulta parametrizada, validación del nombre y un usuario de BD con permiso sólo de INSERT.

**Respuesta**

- (a) Ciclo recursivo infinito (la miniatura dispara la función otra vez), con costos sin límite. Se evita con otro bucket o un filtro de prefijo.
- (b) Puede duplicarse el registro (y los efectos colaterales); se evita con clave determinista y escritura condicional.
- (c) Política de mínimo privilegio:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    { "Effect": "Allow", "Action": "s3:GetObject",
      "Resource": "arn:aws:s3:::fotos/*" },
    { "Effect": "Allow", "Action": "s3:PutObject",
      "Resource": "arn:aws:s3:::fotos-mini/*" },
    { "Effect": "Allow", "Action": "dynamodb:PutItem",
      "Resource": "arn:aws:dynamodb:REGION:CUENTA:table/metadatos" }
  ]
}
```

- (d) Un nombre de archivo malicioso inyecta SQL. Corrección con consulta parametrizada:

```python
cur.execute("INSERT INTO fotos (nombre) VALUES (%s)", (evento["nombre"],))
```

---

### 18. ¿Sin servidor o contenedores? (Ejercicio 3.4, ★★)

**Pregunta**

Para cada carga de trabajo, recomiende FaaS, contenedores en un orquestador, o una combinación. Justifique con al menos dos criterios: duración, estado, patrón de tráfico, latencia o costo.

- (a) Webhook de pagos con 200 eventos al día en horario hábil.
- (b) Servidor de juego multijugador con conexiones WebSocket de 40 minutos promedio.
- (c) Transcodificación de videos de 2 horas subidos por usuarios.
- (d) API de catálogo con tráfico constante de 800 peticiones/s y p99 objetivo de 50 ms.

**Procedimiento**

Se evalúa cada carga según duración de la ejecución, estado en memoria, regularidad del tráfico y latencia exigida, y se compara con las características de FaaS (efímero, sin estado, escalamiento a cero, pago por uso).

**Respuesta**

| Carga | Recomendación | Justificación |
|---|---|---|
| (a) Webhook de pagos, 200 eventos/día | FaaS | Tráfico muy bajo e intermitente: el escalamiento a cero y el pago por invocación hacen el costo casi nulo; tarea corta y sin estado. Requiere idempotencia por la entrega al menos una vez. |
| (b) Servidor de juego con WebSocket de 40 min | Contenedores | Conexiones largas y con estado en memoria; superan los límites de duración de FaaS y exigen baja latencia constante. |
| (c) Transcodificación de videos de 2 h | Combinación | FaaS dispara el flujo al subir el archivo y encola el trabajo; la transcodificación corre en contenedores o trabajos por lotes, porque dura horas, usa mucha CPU/memoria/disco y excede el tiempo máximo de una función. |
| (d) API de catálogo, 800 req/s constantes, p99 de 50 ms | Contenedores | Tráfico constante y alto: 800 × 2 592 000 ≈ 2.07×10⁹ invocaciones/mes, muy por encima del punto de equilibrio de FaaS; los arranques en frío comprometerían el p99 de 50 ms. |

---

## Unidad 4. Agilidad y DevOps

---

### 19. Métricas DORA a partir de una bitácora (Ejercicio 4.1, ★★)

**Pregunta**

Bitácora de dos semanas (10 días hábiles) de un equipo:

| Despliegue | Commit → producción (h) | Resultado | Tiempo de restauración |
|---|---|---|---|
| 1 | 3 | OK | – |
| 2 | 5 | Falla | 40 min |
| 3 | 2 | OK | – |
| 4 | 26 | OK | – |
| 5 | 4 | OK | – |
| 6 | 6 | Falla | 120 min |
| 7 | 3 | OK | – |
| 8 | 8 | OK | – |
| 9 | 1 | OK | – |
| 10 | 30 | Falla | 20 min |

- (a) Calcule las cuatro métricas DORA. Para el tiempo de entrega calcule media y mediana, y explique cuál conviene reportar.
- (b) Las dos fallas con tiempos de entrega de 26 y 30 h, ¿sugieren alguna relación? Proponga una práctica concreta para el problema que encuentre.
- (c) Indique cuál métrica es la más débil y una acción del *pipeline* para mejorarla.

**Procedimiento**

(a)

| Métrica | Cálculo | Resultado |
|---|---|---|
| Frecuencia de despliegue | 10 despliegues / 10 días hábiles | 1 por día |
| Tiempo de entrega | Media = 88 h / 10. Mediana: datos ordenados 1, 2, 3, 3, 4, 5, 6, 8, 26, 30 → (4 + 5) / 2 | Media 8.8 h; mediana 4.5 h |
| Tasa de fallas de cambios | 3 fallas (despliegues 2, 6 y 10) / 10 | 30 % |
| Tiempo de restauración | (40 + 120 + 20) min / 3 fallas | 60 min |

Conviene reportar la mediana: la distribución está sesgada por dos valores atípicos (26 y 30 h) que inflan la media a 8.8 h, mientras que 8 de 10 despliegues tardaron 8 h o menos; la mediana (4.5 h) describe el caso típico.

(b) Precisión: en la bitácora sólo el despliegue 10 (30 h) falló; el 4 (26 h) salió OK. De los dos de mayor tiempo de entrega (más de 24 h) falló 1 de 2 (50 %); de los 8 restantes (8 h o menos) fallaron 2 (25 %). Con 10 datos no es concluyente, pero sugiere que los cambios que esperan mucho se acumulan en lotes grandes y más riesgosos. Práctica: lotes pequeños con integración diaria a la rama principal (*trunk-based development*) y *feature flags*, eliminando esperas manuales con pruebas automáticas.

(c) La métrica más débil es la tasa de fallas de cambios (30 %: 3 de cada 10 despliegues se rompen); la frecuencia diaria y la mediana de 4.5 h son buenas. Acción en el *pipeline*: compuertas de calidad antes de producción (pruebas de integración y *smoke tests* obligatorias) y despliegue canario con *rollback* automático (`kubectl rollout undo` si fallan las sondas), lo que además reduce el tiempo de restauración (la falla 6 tardó 120 min).

**Respuesta**

- (a) Frecuencia: 1 despliegue/día. Tiempo de entrega: media 8.8 h, mediana 4.5 h (se reporta la mediana). Tasa de fallas: 30 %. Tiempo de restauración: 60 min.
- (b) Sugieren que los cambios con espera larga (lotes grandes) son más riesgosos, aunque con 10 datos no es concluyente. Práctica: lotes pequeños, integración diaria a la rama principal y *feature flags*.
- (c) La más débil es la tasa de fallas de cambios (30 %). Acción: compuertas de pruebas antes de producción y canario con *rollback* automático.

---

### 20. Revisión de un pipeline de GitHub Actions (Ejercicio 4.2, ★★★)

**Pregunta**

Identifique **cinco** problemas de seguridad o de diseño en el siguiente flujo y escriba una versión corregida.

```yaml
on: [push]
jobs:
  todo:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: echo "Token: ${{ secrets.REGISTRY_TOKEN }}"
      - run: docker build -t registro.mx/api:latest .
      - run: docker login registro.mx -u ci -p ${{ secrets.REGISTRY_TOKEN }}
      - run: docker push registro.mx/api:latest
      - run: kubectl set image deploy/api api=registro.mx/api:latest
      - run: pytest || true
```

**Procedimiento**

Se revisa el disparador, el manejo del secreto, el orden y control de las pruebas, el etiquetado de la imagen y los permisos.

1. `on: [push]` ejecuta el flujo (incluido el despliegue) en cualquier rama. Corrección: desplegar sólo desde `main`; en *pull requests*, sólo probar.
2. `echo` imprime el secreto `REGISTRY_TOKEN`: queda expuesto en los registros. Corrección: eliminar el paso.
3. `docker login -p` pasa la contraseña como argumento (visible en la lista de procesos). Corrección: `docker/login-action` o `--password-stdin`.
4. `pytest || true` va al final y nunca falla: las pruebas se ejecutan después de desplegar y su resultado se ignora. Corrección: probar antes de construir, sin `|| true`, y encadenar con `needs`.
5. Etiqueta `latest`: no hay trazabilidad ni *rollback*, y `kubectl set image` con el mismo *tag* no dispara *rollout*. Corrección: etiquetar con `github.sha`.
6. Adicional: sin `permissions` mínimos, sin credenciales de `kubectl`, sin verificar el despliegue ni entorno protegido. Corrección: `permissions: contents: read`; kubeconfig desde secreto; `rollout status`; `environment: production`.

**Respuesta**

Versión corregida:

```yaml
name: ci-cd
on:
  push: { branches: [main] }
  pull_request:
permissions:
  contents: read
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with: { python-version: "3.12", cache: pip }
      - run: pip install -r requirements.txt
      - run: pytest
  build-push:
    needs: test
    if: github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: docker/login-action@v3
        with:
          registry: registro.mx
          username: ci
          password: ${{ secrets.REGISTRY_TOKEN }}
      - run: |
          docker build -t registro.mx/api:${{ github.sha }} .
          docker push registro.mx/api:${{ github.sha }}
  deploy:
    needs: build-push
    runs-on: ubuntu-latest
    environment: production
    steps:
      - name: Configurar kubectl
        env: { KUBE_CONFIG_B64: "${{ secrets.KUBE_CONFIG_B64 }}" }
        run: |
          echo "$KUBE_CONFIG_B64" | base64 -d > "$RUNNER_TEMP/kubeconfig"
          echo "KUBECONFIG=$RUNNER_TEMP/kubeconfig" >> "$GITHUB_ENV"
      - run: kubectl set image deploy/api api=registro.mx/api:${{ github.sha }}
      - run: kubectl rollout status deploy/api --timeout=120s
```

---

### 21. Ruta crítica de un pipeline (Ejercicio 4.3, ★★)

**Pregunta**

Etapas con duración en minutos y dependencias: *checkout* (0.5); *lint* (1, después de *checkout*); pruebas unitarias (6, después de *checkout*); construir imagen (4, después de *checkout*); pruebas de integración (8, después de construir imagen); escaneo de seguridad (3, después de construir imagen); publicar imagen (1, después de *lint*, unitarias, integración y escaneo); desplegar a *staging* (2); *smoke tests* (2).

- (a) Calcule la duración secuencial y la duración con máximo paralelismo. Identifique la ruta crítica.
- (b) ¿Qué etapa conviene optimizar primero? Reducir las pruebas unitarias a la mitad, ¿acorta el *pipeline*?

**Procedimiento**

(a) Duración secuencial = 0.5 + 1 + 6 + 4 + 8 + 3 + 1 + 2 + 2 = 27.5 min. Con paralelismo máximo se calcula inicio y fin de cada etapa; holgura = inicio más tardío − inicio más temprano.

| Etapa | Duración | Inicio | Fin | Holgura |
|---|---|---|---|---|
| checkout | 0.5 | 0 | 0.5 | 0 |
| lint | 1 | 0.5 | 1.5 | 11 |
| pruebas unitarias | 6 | 0.5 | 6.5 | 6 |
| construir imagen | 4 | 0.5 | 4.5 | 0 |
| pruebas de integración | 8 | 4.5 | 12.5 | 0 |
| escaneo de seguridad | 3 | 4.5 | 7.5 | 5 |
| publicar imagen (espera a la última de las cuatro anteriores: 1.5, 6.5, 12.5, 7.5) | 1 | 12.5 | 13.5 | 0 |
| desplegar a *staging* | 2 | 13.5 | 15.5 | 0 |
| *smoke tests* | 2 | 15.5 | 17.5 | 0 |

(b) Las pruebas unitarias tienen 6 min de holgura: terminarían en 3.5 min, pero publicar espera a integración, que termina en 12.5 min. En cambio, si integración baja de 8 a 4 min, publicar iniciaría en max(1.5, 6.5, 8.5, 7.5) = 8.5 min y el *pipeline* duraría 13.5 min.

**Respuesta**

- (a) Secuencial: 27.5 min. Con paralelismo: 17.5 min. Ruta crítica: *checkout* → construir imagen → pruebas de integración → publicar → desplegar → *smoke tests* (0.5 + 4 + 8 + 1 + 2 + 2 = 17.5).
- (b) Conviene optimizar primero las pruebas de integración (8 min, en la ruta crítica); reducirlas a 4 min baja el *pipeline* a 13.5 min (−4 min). Reducir las pruebas unitarias a la mitad no lo acorta, porque tienen 6 min de holgura.

---

### 22. Idempotencia en gestión de configuración (Ejercicio 4.4, ★★)

**Pregunta**

```yaml
- name: Ajustar memoria virtual para la BD
  shell: echo "vm.max_map_count=262144" >> /etc/sysctl.conf
```

- (a) ¿Qué ocurre si este *playbook* de Ansible se ejecuta 10 veces? Defina idempotencia y explique por qué es esencial en IaC.
- (b) Reescriba la tarea de forma idempotente.
- (c) Grubor (Cap. 8) describe la *dependencia circular del primer despliegue*: el servidor de CI que despliega la infraestructura se ejecuta en esa misma infraestructura. Explique el problema y una forma de resolverlo.

**Procedimiento**

(a) Con `shell: echo ... >>` cada ejecución agrega otra vez la línea: tras 10 ejecuciones habrá 10 líneas duplicadas en `/etc/sysctl.conf` y Ansible reportará *changed* siempre. Idempotencia: ejecutar la tarea una o muchas veces deja el sistema en el mismo estado final (sin cambios tras la primera). Es esencial en IaC porque permite repetir ejecuciones con seguridad, converger al estado deseado, corregir desviaciones y que `--check` sea confiable.

(b) Se usa el módulo declarativo `sysctl`, que sólo cambia si el valor difiere (ver respuesta).

(c) Para crear la infraestructura hace falta el CI y para tener el CI hace falta la infraestructura. Solución: un *bootstrap* inicial ejecutado desde fuera (la máquina de un administrador o un CI externo) que cree la infraestructura incluyendo el servidor de CI, con ese código versionado; a partir de entonces el CI gestiona los despliegues, incluidos los suyos.

**Respuesta**

- (a) Se agregan 10 líneas duplicadas y siempre reporta *changed*. Idempotencia: aplicar la tarea varias veces produce el mismo estado final que aplicarla una vez.
- (b) Tarea idempotente:

```yaml
- name: Ajustar memoria virtual para la BD
  ansible.posix.sysctl:
    name: vm.max_map_count
    value: "262144"
    sysctl_set: true
    state: present
    reload: true
```

- (c) Dependencia circular entre CI e infraestructura; se resuelve con un *bootstrap* inicial desde fuera, tras el cual el CI se gestiona a sí mismo.

---

### 23. Pronóstico ágil y ley de Little en Kanban (Ejercicio 4.5, ★)

**Pregunta**

- (a) Las velocidades de los últimos cuatro *sprints* fueron 21, 34, 18 y 27 puntos, y quedan 160 puntos en el *backlog*. Dé un pronóstico como rango y explique por qué un solo número es engañoso.
- (b) Un tablero Kanban tiene un WIP promedio de 12 tarjetas y un rendimiento de 3 tarjetas/día. ¿Cuál es el tiempo de ciclo promedio? ¿Qué límite de WIP haría falta para bajarlo a 2 días con el mismo rendimiento?

**Procedimiento**

(a) Velocidad media = (21 + 34 + 18 + 27) / 4 = 100 / 4 = 25 puntos/sprint; mínimo 18, máximo 34.
Esperado: 160 / 25 = 6.4 → 7 sprints. Optimista: 160 / 34 = 4.7 → 5 sprints. Pesimista: 160 / 18 = 8.9 → 9 sprints.
Un solo número es engañoso porque la velocidad varía de un sprint a otro (18 a 34), la muestra es de sólo 4 datos y el alcance del *backlog* puede cambiar; un rango comunica la incertidumbre.

(b) Ley de Little: tiempo de ciclo = WIP / rendimiento = 12 / 3 = 4 días. Para 2 días con el mismo rendimiento: WIP = 2 × 3 = 6 tarjetas.

**Respuesta**

- (a) Entre 5 y 9 sprints, lo más probable 6 a 7.
- (b) Tiempo de ciclo = 4 días; límite de WIP = 6 tarjetas.

---

## Unidad 5. Desarrollo para móviles

---

### 24. El event loop de Dart (Ejercicio 5.1, ★★★)

**Pregunta**

Prediga *exactamente* la salida del siguiente programa y justifique el orden en términos de la cola de microtareas y la cola de eventos.

```dart
import 'dart:async';

void main() async {
  print('A');
  Future(() => print('B'));
  scheduleMicrotask(() => print('C'));
  Future.value().then((_) => print('D'));
  await Future.delayed(Duration.zero);
  print('E');
}
```

**Procedimiento**

Dart ejecuta primero el código síncrono, luego vacía toda la cola de microtareas y sólo entonces toma un evento de la cola de eventos (y vuelve a vaciar las microtareas).

| Fase | Cola de microtareas | Cola de eventos | Salida |
|---|---|---|---|
| Código síncrono de `main` hasta el `await` (`Future(...)` agenda B como evento; `scheduleMicrotask` agenda C; `Future.value().then` agenda D porque el *Future* ya está completo; `Future.delayed(Duration.zero)` crea un temporizador) | C, D | B, T0 | A |
| Se vacía la cola de microtareas | — | B, T0 | C, D |
| Primer evento | — | T0 | B |
| Segundo evento: T0 completa el *Future* y reanuda `main` como microtarea | main | — | E |

**Respuesta**

Salida: **A, C, D, B, E**

---

### 25. Bloqueo del hilo principal en Android (Ejercicio 5.2, ★★)

**Pregunta**

```kotlin
boton.setOnClickListener {
    val json = URL("https://api.biblio.mx/libros/").readText()
    lista.adapter = LibrosAdapter(parsear(json))
}
```

- (a) ¿Qué ocurre al pulsar el botón en una app con `targetSdk` moderno? ¿Y si se desactiva esa protección y la red tarda 8 s?
- (b) Reescriba el código con corrutinas, dentro de un `ViewModel`, actualizando la UI en el hilo principal y manejando errores de red.
- (c) Si el usuario rota la pantalla mientras la petición está en curso, ¿qué pasa con la versión original y con la del inciso (b)?

**Procedimiento**

(a) Con `targetSdk` moderno, `URL(...).readText()` en el hilo principal lanza `NetworkOnMainThreadException` y la app se cierra al pulsar el botón. Si se desactiva esa protección (StrictMode) y la red tarda 8 s, el hilo de UI queda bloqueado más de 5 s sin atender eventos de entrada: el sistema muestra el diálogo ANR (*Application Not Responding*).

(b) La red va en `Dispatchers.IO`, el estado se expone con `StateFlow` y la UI lo observa en el hilo principal; los errores se capturan y se convierten en estado (ver respuesta).

(c) Versión original: al rotar, la Activity se destruye y se recrea; la petición bloquea el hilo de UI, por lo que la app ya habría fallado o entrado en ANR, y el resultado se perdería (si la petición corriera en un hilo, éste conservaría una referencia a la Activity destruida: fuga de memoria y riesgo de actualizar una UI inexistente). Versión (b): el ViewModel sobrevive a los cambios de configuración y `viewModelScope` no se cancela con la rotación; la nueva Activity vuelve a suscribirse al `StateFlow` y recibe el estado vigente (cargando o resultado), sin duplicar ni perder la petición.

**Respuesta**

- (a) Con `targetSdk` moderno: `NetworkOnMainThreadException` y cierre de la app. Sin esa protección y con 8 s de red: ANR.
- (b) Versión con corrutinas y ViewModel:

```kotlin
sealed interface Estado {
    object Cargando : Estado
    data class Exito(val libros: List<Libro>) : Estado
    data class Error(val mensaje: String) : Estado
}

class LibrosViewModel : ViewModel() {
    private val _estado = MutableStateFlow<Estado>(Estado.Cargando)
    val estado: StateFlow<Estado> = _estado

    fun cargar() {
        viewModelScope.launch {                            // se inicia en el hilo principal
            _estado.value = Estado.Cargando
            _estado.value = try {
                val json = withContext(Dispatchers.IO) {   // red fuera del hilo de UI
                    URL("https://api.biblio.mx/libros/").readText()
                }
                Estado.Exito(parsear(json))
            } catch (e: IOException) {
                Estado.Error("Sin conexión o servidor no disponible")
            } catch (e: JSONException) {
                Estado.Error("Respuesta inválida del servidor")
            }
        }
    }
}
```

En la Activity (observa el estado sólo mientras está visible):

```kotlin
boton.setOnClickListener { vm.cargar() }
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        vm.estado.collect { e ->
            when (e) {
                is Estado.Exito -> lista.adapter = LibrosAdapter(e.libros)
                is Estado.Error -> mostrarError(e.mensaje)
                Estado.Cargando -> progreso.visibility = View.VISIBLE
            }
        }
    }
}
```

- (c) Original: la app ya falló o entró en ANR y el resultado se pierde. Versión (b): el ViewModel sobrevive a la rotación y la nueva Activity recibe el estado vigente sin duplicar ni perder la petición.

---

### 26. Reintentos con retroceso exponencial (Ejercicio 5.3, ★★)

**Pregunta**

Una app reintenta una petición fallida hasta 5 veces con retroceso exponencial: espera mín(c, b · 2ᵏ) antes del reintento k (k = 0, …, 4), con b = 200 ms y c = 5 s.

- (a) Calcule la espera total en el peor caso. ¿Cambia el resultado con c = 1 s?
- (b) Con *full jitter* cada espera es uniforme en [0, mín(c, b · 2ᵏ)]. Calcule la espera total esperada con c = 5 s y explique qué problema del servidor evita el *jitter* cuando 10 000 apps fallan al mismo tiempo.
- (c) ¿Qué peticiones *no* deben reintentarse automáticamente? Relacione su respuesta con la idempotencia de los métodos HTTP.

**Procedimiento**

(a) Espera por reintento = mín(c, 0.2 · 2ᵏ) segundos:

| k | b · 2ᵏ (s) | Espera con c = 5 s | Espera con c = 1 s |
|---|---|---|---|
| 0 | 0.2 | 0.2 | 0.2 |
| 1 | 0.4 | 0.4 | 0.4 |
| 2 | 0.8 | 0.8 | 0.8 |
| 3 | 1.6 | 1.6 | 1.0 |
| 4 | 3.2 | 3.2 | 1.0 |
| **Total** | | **6.2 s** | **3.4 s** |

El tope de 5 s no interviene (el mayor valor, 3.2 s, es menor). Con c = 1 s sí cambia.

(b) Con *full jitter* el valor esperado de cada espera es la mitad: 6.2 / 2 = 3.1 s. Sin *jitter*, 10 000 apps que fallan a la vez reintentan en los mismos instantes (0.2 s, 0.6 s, 1.4 s…) y generan oleadas de 10 000 peticiones sincronizadas (*thundering herd*) que impiden la recuperación del servidor. El *jitter* reparte los reintentos en el tiempo y suaviza la carga.

(c) No deben reintentarse automáticamente las peticiones no idempotentes, como `POST` (crear un préstamo o un pago), porque repetirlas puede duplicar el efecto (salvo con una llave de idempotencia), ni los errores 4xx del cliente (400, 401, 403, 404), que fallarán igual (excepciones: 408 y 429, respetando `Retry-After`). Son seguros de reintentar los métodos idempotentes: GET, HEAD, PUT, DELETE y OPTIONS.

**Respuesta**

- (a) Peor caso con c = 5 s: 6.2 s. Con c = 1 s: 3.4 s (sí cambia).
- (b) Espera esperada con *full jitter*: 3.1 s. Evita las oleadas sincronizadas de reintentos (*thundering herd*).
- (c) `POST` y demás métodos no idempotentes, y errores 4xx (salvo 408 y 429). Sí son reintentables GET, HEAD, PUT, DELETE y OPTIONS.

---

### 27. Caché HTTP y consumo de datos (Ejercicio 5.4, ★★)

**Pregunta**

El catálogo `GET /libros/` pesa 400 KB. Un usuario abre la app 20 veces al día y el catálogo cambia 2 veces al día. El servidor soporta *ETag*: si el cliente envía `If-None-Match` y no hubo cambios, responde `304 Not Modified` con unos 0.5 KB.

- (a) Calcule el consumo diario con y sin *ETag* en el peor caso.
- (b) Diseñe la estrategia sin conexión: qué se guarda localmente, qué ve el usuario sin red y cómo se resuelve el conflicto si el usuario solicita un préstamo sin conexión.

**Procedimiento**

(a) Sin *ETag*: 20 aperturas × 400 KB = 8 000 KB/día (8 MB).
Con *ETag* (peor caso): el catálogo cambia 2 veces al día → 2 descargas completas = 2 × 400 = 800 KB; las otras 18 aperturas devuelven 304 de 0.5 KB = 9 KB. Total = 809 KB/día. Reducción = 1 − 809 / 8 000 ≈ 89.9 %.

(b) Se guarda localmente el último catálogo recibido, con su *ETag* y fecha de sincronización, en una base local (SQLite/Room/Drift), más una cola de operaciones pendientes. Sin red el usuario ve el catálogo en caché, de sólo lectura, con un indicador de "datos al [fecha]". Un préstamo sin conexión se registra en la cola con un identificador único (llave de idempotencia) y estado "pendiente"; al recuperar la red se envía. En conflicto, el servidor es la fuente de verdad: si el libro ya fue prestado, responde 409 y la app marca la solicitud como rechazada, avisa al usuario y le ofrece una alternativa (apartar o lista de espera).

**Respuesta**

- (a) Sin *ETag*: 8 000 KB/día (8 MB). Con *ETag*: 809 KB/día (≈ 0.8 MB), una reducción de ≈ 89.9 % (≈ 10× menos datos).
- (b) Se guarda el catálogo con su *ETag* y una cola de operaciones pendientes. Sin red se ve el catálogo en caché de sólo lectura con su fecha. El préstamo se encola con un identificador único; si hay conflicto (409), se rechaza, se avisa al usuario y se ofrece una alternativa.

---

### 28. Secretos en aplicaciones móviles (Ejercicio 5.5, ★)

**Pregunta**

Un equipo embebe su llave de una API de pago en `const apiKey = "sk_live_..."` dentro de la app Flutter, "ofuscada" con `--obfuscate`. Explique por qué la llave puede extraerse y proponga una arquitectura correcta.

**Procedimiento**

`--obfuscate` sólo renombra símbolos de Dart; las cadenas siguen en el binario. Un atacante descarga el APK/IPA, lo descomprime y extrae las cadenas (`strings`, herramientas de ingeniería inversa de Flutter), o intercepta el tráfico con un proxy (la llave viaja en una cabecera) o la lee en ejecución con *hooking* (Frida). Además, `sk_live` es una llave secreta con privilegios totales: nunca debe estar en el cliente.

**Respuesta**

La llave puede extraerse del binario, del tráfico o en ejecución; debe revocarse y rotarse de inmediato.

Arquitectura correcta: la app se autentica con el usuario (OAuth/JWT de vida corta, guardado en Keystore/Keychain) y llama por HTTPS a un backend propio. El backend conserva la llave secreta en un gestor de secretos o variables de entorno y es el único que habla con el proveedor de pagos (por ejemplo, crea la intención de pago y entrega a la app sólo un *client secret* de un solo uso). En el cliente sólo puede ir la llave pública (`pk_`) del SDK del proveedor.

---

## Sección 6. Problemas integradores

---

### 29. Monitoreo de invernaderos de extremo a extremo (Ejercicio 6.1, ★★★)

**Pregunta**

Una cooperativa tiene 40 invernaderos con 25 sensores cada uno (temperatura y humedad, una lectura cada 30 s). Requiere: (1) alerta en el celular del encargado en menos de 60 s si la temperatura pasa de 35 °C; (2) históricos de 2 años; (3) una app Flutter con gráficas; (4) presupuesto bajo y un equipo de 3 personas sin experiencia en operación de servidores.

- (a) Proponga la arquitectura y justifique qué partes van en FaaS, cuáles en contenedores y cuáles en servicios administrados.
- (b) Estime los mensajes por segundo y el volumen anual, suponiendo 150 bytes por mensaje.
- (c) Defina el *pipeline* de CI/CD y la estrategia de despliegue sin interrupción para la API.
- (d) Identifique los dos riesgos principales de su diseño y su mitigación.

**Procedimiento**

(a) Flujo: sensores → *gateway* por invernadero → broker MQTT administrado → (reglas) → función de alerta + base de series de tiempo → API → app Flutter. Se privilegian servicios administrados y FaaS (equipo de 3 personas sin experiencia operativa y presupuesto bajo).

(b) 40 × 25 = 1 000 sensores; un mensaje por lectura (temperatura y humedad juntas) cada 30 s.
Mensajes/s = 1 000 / 30 = 33.3. Caudal = 33.3 × 150 B = 5 000 B/s = 5 kB/s (432 MB/día).
Mensajes/año = 1 000 × 31 536 000 / 30 = 1.0512×10⁹; volumen = 1.0512×10⁹ × 150 B = 1.5768×10¹¹ B = 157.7 GB/año (≈ 315 GB en los 2 años de históricos).

(c) Pipeline (entrega continua): (1) en cada *pull request*: *lint*, pruebas unitarias y escaneo de dependencias; (2) al integrar a `main`: construir la imagen, etiquetarla con el SHA del *commit* y publicarla; (3) desplegar a *staging* con IaC (Terraform) y ejecutar pruebas de integración y *smoke tests*; (4) aprobación manual y despliegue a producción. Sin interrupción: versiones inmutables y tráfico trasladado de forma canaria con un alias (10 % → 50 % → 100 %) mientras la versión anterior sigue atendiendo; si las alarmas de errores o latencia se disparan, el alias se revierte solo. El esquema de la BD usa expandir/contraer (ejercicio 30) y los *gateways* se actualizan uno por invernadero, verificando su salud.

**Respuesta**

(a) Arquitectura:

| Componente | Tipo | Justificación |
|---|---|---|
| *Gateway* en cada invernadero (recolecta los 25 sensores, almacena temporalmente, publica por MQTT/TLS) | Contenedor (en el borde) | Corre en sitio; permite búfer sin conexión y actualizar por imagen |
| Ingesta MQTT con autenticación por certificado por dispositivo (por ejemplo AWS IoT Core) | Servicio administrado | Evita operar y asegurar un broker propio |
| Evaluación de umbral (> 35 °C) y envío de notificación *push* | FaaS | Disparada por evento por mensaje; sin estado; escala sola y se paga por uso. Alerta en menos de 60 s: lectura cada 30 s (peor caso) más pocos segundos de procesamiento |
| Históricos de 2 años (con agregación horaria tras 90 días) | Servicio administrado | Retención y consultas de series de tiempo sin administrar BD |
| API de consulta para la app | FaaS tras API Gateway | Tráfico bajo e intermitente; escalamiento a cero |
| Autenticación de usuarios y notificaciones (FCM/SNS) | Servicio administrado | No implementar seguridad ni mensajería propias |

(b) 33.3 mensajes/s (5 kB/s); 1.05×10⁹ mensajes/año; 157.7 GB/año (≈ 315 GB en 2 años).

(c) CI/CD con cuatro etapas (PR, integración y publicación, *staging*, aprobación y producción) y despliegue canario con *rollback* automático por alarmas, como se describe arriba.

(d) Riesgos principales:

| Riesgo | Mitigación |
|---|---|
| Falla de la cadena de alerta (sin enlace o nube caída) | Alarma local en el *gateway* (sirena o SMS por módem GSM), búfer local, alerta de "latido" si un invernadero no reporta en 90 s y reintentos con cola de mensajes fallidos |
| Costo y dependencia del proveedor | Con 1.05×10⁹ mensajes/año: agregar en el *gateway* (un mensaje por invernadero cada 30 s: 25× menos), alarmas de presupuesto y estándares abiertos (MQTT, OpenAPI, IaC) para limitar el *lock-in* |

---

### 30. De Docker Compose a producción (Ejercicio 6.2, ★★★)

**Pregunta**

Un sistema con `nginx`, `api` (FastAPI) y `db` (PostgreSQL) funciona con Docker Compose en la laptop del equipo y debe pasar a producción con 2 000 usuarios.

- (a) Liste las diferencias entre "funciona con `docker compose up`" y "está listo para producción" en al menos seis dimensiones: persistencia, secretos, observabilidad, respaldos, escalamiento y seguridad de red.
- (b) Elija entre Docker Swarm, Kubernetes administrado y un PaaS de contenedores para este caso, y justifique con criterios de Grubor (Cap. 9: necesidades técnicas, popularidad y competencia técnica del equipo).
- (c) Describa cómo migrar el esquema de la base de datos (agregar una columna obligatoria) sin interrumpir el servicio durante un *rolling update*.

**Procedimiento**

(a) Se compara cada dimensión entre la laptop y producción (ver respuesta).

(b) Se contrasta cada opción con las necesidades (3 servicios, 2 000 usuarios, despliegues sin interrupción), su popularidad y la competencia del equipo.

(c) Durante un *rolling update* conviven versiones viejas y nuevas, por lo que el esquema debe ser compatible con ambas. No debe agregarse la columna `NOT NULL` sin valor en un solo paso: los `INSERT` de la versión vieja fallarían. Se usa el patrón expandir/contraer.

**Respuesta**

(a)

| Dimensión | En la laptop (Compose) | En producción |
|---|---|---|
| Persistencia | Volumen local en un solo equipo | BD administrada o almacenamiento replicado con volúmenes persistentes; sin pérdida de datos si cae un nodo |
| Secretos | Archivo `.env` o variables en texto plano | Gestor de secretos (Docker/Kubernetes Secrets, Vault), con rotación y acceso mínimo |
| Observabilidad | `docker logs` manual | Registros centralizados, métricas (Prometheus/Grafana), alertas, *health checks* y trazas |
| Respaldos | Ninguno | Respaldos automáticos y restauración probada; objetivos de RPO y RTO definidos |
| Escalamiento | Una réplica por servicio | Varias réplicas tras un balanceador, escalamiento automático y *pool* de conexiones a la BD |
| Seguridad de red | Todos los puertos publicados en una red plana | Sólo el proxy expone 443 con TLS; la BD en red privada; reglas de red/firewall, contenedores sin root, imágenes escaneadas y actualizadas |

(b)

| Opción | Necesidades técnicas | Popularidad | Competencia del equipo |
|---|---|---|---|
| Docker Swarm | Cubre 3 servicios y *rolling updates*; sin autoescalamiento ni ecosistema amplio; hay que administrar los nodos | Baja y en descenso | Alta: es la más cercana a Compose |
| Kubernetes administrado | Cubre todo y crece sin límites, pero es excesivo para 3 servicios y 2 000 usuarios | Muy alta | Curva de aprendizaje pronunciada |
| PaaS de contenedores + PostgreSQL administrado | Cubre TLS, escalamiento y despliegues progresivos sin administrar nodos | Alta | Alta: casi sin operación |

Elección: **PaaS de contenedores con PostgreSQL administrado.** Menor carga operativa; si el sistema crece, migrar a Kubernetes administrado es natural.

(c) Migración sin interrupción (expandir y contraer):

1. **Expandir:** `ALTER TABLE t ADD COLUMN c tipo NULL` (la versión vieja la ignora).
2. **Desplegar** la versión nueva, que escribe la columna y tolera `NULL` al leer.
3. **Rellenar** los registros existentes por lotes pequeños (`UPDATE ... WHERE id BETWEEN ...`) para no bloquear tablas.
4. **Contraer:** con todas las filas llenas y ninguna réplica vieja activa, `ALTER TABLE t ALTER COLUMN c SET NOT NULL` (en PostgreSQL, antes `CHECK (c IS NOT NULL) NOT VALID` y `VALIDATE CONSTRAINT` para evitar bloqueos largos).
