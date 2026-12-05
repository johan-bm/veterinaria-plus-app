-- Datos iniciales para los catálogos de Especie y Especialidad.
-- Spring Boot ejecuta este archivo automáticamente al arrancar la
-- aplicación, una vez que Hibernate crea o actualiza las tablas
-- (ddl-auto: update). No se insertan datos en el resto de las tablas,
-- ya que estas dos son las únicas que el sistema necesita como
-- catálogo previo para poder dar de alta mascotas y veterinarios.

INSERT INTO especie (nombre, descripcion, created_at, updated_at)
SELECT 'Canino', 'Perro doméstico', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especie WHERE nombre = 'Canino');

INSERT INTO especie (nombre, descripcion, created_at, updated_at)
SELECT 'Felino', 'Gato doméstico', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especie WHERE nombre = 'Felino');

INSERT INTO especie (nombre, descripcion, created_at, updated_at)
SELECT 'Ave', 'Aves domésticas y de ornato', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especie WHERE nombre = 'Ave');

INSERT INTO especie (nombre, descripcion, created_at, updated_at)
SELECT 'Conejo', 'Conejo doméstico', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especie WHERE nombre = 'Conejo');

INSERT INTO especie (nombre, descripcion, created_at, updated_at)
SELECT 'Roedor', 'Hámster, cobaya, jerbo y similares', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especie WHERE nombre = 'Roedor');

INSERT INTO especie (nombre, descripcion, created_at, updated_at)
SELECT 'Reptil', 'Tortuga, iguana y otros reptiles domésticos', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especie WHERE nombre = 'Reptil');

INSERT INTO especialidad (nombre, descripcion, created_at, updated_at)
SELECT 'Medicina General', 'Consultas y chequeos generales', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especialidad WHERE nombre = 'Medicina General');

INSERT INTO especialidad (nombre, descripcion, created_at, updated_at)
SELECT 'Cirugía', 'Procedimientos quirúrgicos', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especialidad WHERE nombre = 'Cirugía');

INSERT INTO especialidad (nombre, descripcion, created_at, updated_at)
SELECT 'Dermatología', 'Piel y pelaje', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especialidad WHERE nombre = 'Dermatología');

INSERT INTO especialidad (nombre, descripcion, created_at, updated_at)
SELECT 'Odontología', 'Salud dental', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especialidad WHERE nombre = 'Odontología');

INSERT INTO especialidad (nombre, descripcion, created_at, updated_at)
SELECT 'Cardiología', 'Sistema cardiovascular', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especialidad WHERE nombre = 'Cardiología');

INSERT INTO especialidad (nombre, descripcion, created_at, updated_at)
SELECT 'Nutrición', 'Dietas y control de peso', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM especialidad WHERE nombre = 'Nutrición');

-- =========================================================
-- DATOS DE EJEMPLO (para poder probar la aplicacion de inmediato)
-- Cada INSERT usa WHERE NOT EXISTS, por lo que no se duplican al
-- reiniciar. Si se elimina un registro de ejemplo desde la interfaz,
-- se vuelve a crear al reiniciar la aplicacion.
-- =========================================================

-- Propietarios
INSERT INTO propietario (nombre, apellido, telefono, email, direccion, created_at, updated_at)
SELECT 'María', 'González', '722 123 4567', 'maria.gonzalez@example.com', 'Av. Juárez 123, Toluca', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM propietario WHERE email = 'maria.gonzalez@example.com');

INSERT INTO propietario (nombre, apellido, telefono, email, direccion, created_at, updated_at)
SELECT 'Carlos', 'Ramírez', '722 987 6543', 'carlos.ramirez@example.com', 'Calle Hidalgo 45, Metepec', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM propietario WHERE email = 'carlos.ramirez@example.com');

-- Mascotas
INSERT INTO mascota (nombre, especie_id, raza, fecha_nacimiento, sexo, propietario_id, created_at, updated_at)
SELECT 'Firulais',
       (SELECT id FROM especie WHERE nombre = 'Canino'),
       'Labrador', DATE '2020-03-15', 'MACHO',
       (SELECT id FROM propietario WHERE email = 'maria.gonzalez@example.com'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM mascota WHERE nombre = 'Firulais'
                  AND propietario_id = (SELECT id FROM propietario WHERE email = 'maria.gonzalez@example.com'));

INSERT INTO mascota (nombre, especie_id, raza, fecha_nacimiento, sexo, propietario_id, created_at, updated_at)
SELECT 'Michi',
       (SELECT id FROM especie WHERE nombre = 'Felino'),
       'Siamés', DATE '2021-07-20', 'HEMBRA',
       (SELECT id FROM propietario WHERE email = 'carlos.ramirez@example.com'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM mascota WHERE nombre = 'Michi'
                  AND propietario_id = (SELECT id FROM propietario WHERE email = 'carlos.ramirez@example.com'));

-- Veterinarios
INSERT INTO veterinario (nombre, apellido, cedula_profesional, especialidad_id, activo, created_at, updated_at)
SELECT 'Laura', 'López', 'CED-1001',
       (SELECT id FROM especialidad WHERE nombre = 'Medicina General'), TRUE, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM veterinario WHERE cedula_profesional = 'CED-1001');

INSERT INTO veterinario (nombre, apellido, cedula_profesional, especialidad_id, activo, created_at, updated_at)
SELECT 'Andrés', 'Martínez', 'CED-1002',
       (SELECT id FROM especialidad WHERE nombre = 'Cirugía'), TRUE, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM veterinario WHERE cedula_profesional = 'CED-1002');

-- Medicamentos (el segundo tiene stock bajo para mostrar la alerta de inicio)
INSERT INTO medicamento (nombre, principio_activo, stock, stock_minimo, created_at, updated_at)
SELECT 'Amoxicilina 250 mg', 'Amoxicilina', 50, 10, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM medicamento WHERE nombre = 'Amoxicilina 250 mg');

INSERT INTO medicamento (nombre, principio_activo, stock, stock_minimo, created_at, updated_at)
SELECT 'Meloxicam 1.5 mg', 'Meloxicam', 3, 10, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM medicamento WHERE nombre = 'Meloxicam 1.5 mg');

-- Citas de ejemplo (fechas relativas a hoy: manana y pasado manana)
INSERT INTO cita (mascota_id, veterinario_id, fecha_cita, hora_inicio, hora_fin, estado, motivo, created_at, updated_at)
SELECT (SELECT m.id FROM mascota m JOIN propietario p ON p.id = m.propietario_id
        WHERE m.nombre = 'Firulais' AND p.email = 'maria.gonzalez@example.com'),
       (SELECT id FROM veterinario WHERE cedula_profesional = 'CED-1001'),
       CURRENT_DATE + 1, TIME '10:00:00', TIME '10:30:00', 'AGENDADA', 'Vacunación anual (ejemplo)', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE motivo = 'Vacunación anual (ejemplo)');

INSERT INTO cita (mascota_id, veterinario_id, fecha_cita, hora_inicio, hora_fin, estado, motivo, created_at, updated_at)
SELECT (SELECT m.id FROM mascota m JOIN propietario p ON p.id = m.propietario_id
        WHERE m.nombre = 'Michi' AND p.email = 'carlos.ramirez@example.com'),
       (SELECT id FROM veterinario WHERE cedula_profesional = 'CED-1002'),
       CURRENT_DATE + 2, TIME '12:00:00', TIME '13:00:00', 'CONFIRMADA', 'Revisión general (ejemplo)', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM cita WHERE motivo = 'Revisión general (ejemplo)');
