CREATE DATABASE IF NOT EXISTS parqueadero CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE parqueadero;
SET SQL_SAFE_UPDATES = 0;

CREATE TABLE IF NOT EXISTS roles (
                                     id INT AUTO_INCREMENT PRIMARY KEY,
                                     nombre VARCHAR(50) NOT NULL UNIQUE
    );

INSERT IGNORE INTO roles (nombre) VALUES ('admin'), ('operario');

CREATE TABLE IF NOT EXISTS empleados (
                                         id INT AUTO_INCREMENT PRIMARY KEY,
                                         nombre VARCHAR(100) NOT NULL,
    usuario VARCHAR(50) NOT NULL UNIQUE,
    contrasena VARCHAR(255) NOT NULL,
    rol_id INT NOT NULL,
    FOREIGN KEY (rol_id) REFERENCES roles(id)
    );

INSERT INTO empleados (nombre, usuario, contrasena, rol_id)
VALUES ('Administrador General', 'admin', 'admin123', 1)
    ON DUPLICATE KEY UPDATE nombre = VALUES(nombre);

CREATE TABLE IF NOT EXISTS cupos (
                                     id INT AUTO_INCREMENT PRIMARY KEY,
                                     codigo VARCHAR(10) NOT NULL UNIQUE,
    disponible BOOLEAN DEFAULT TRUE,
    estado ENUM('Libre','Ocupado','Reservado','Mantenimiento') DEFAULT 'Libre'
    );

-- Los cupos se crean automáticamente al crear parqueaderos, no se insertan manualmente aquí

CREATE TABLE IF NOT EXISTS usuarios (
                                        id INT AUTO_INCREMENT PRIMARY KEY,
                                        placa VARCHAR(10) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(191) NOT NULL UNIQUE,
    tipo_vehiculo ENUM('Carro','Moto','Bicicleta') NOT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1
    );

CREATE TABLE IF NOT EXISTS tickets (
                                       id INT AUTO_INCREMENT PRIMARY KEY,
                                       placa VARCHAR(10) NOT NULL,
    fecha_entrada DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_salida DATETIME DEFAULT NULL,
    valor_pagado DECIMAL(10,2) DEFAULT NULL,
    estado ENUM('Abierto','Cerrado','Anulado') NOT NULL DEFAULT 'Abierto',
    motivo_anulacion VARCHAR(255) DEFAULT NULL,
    cupo_id INT,
    usuario_id INT,
    empleado_id INT,
    FOREIGN KEY (cupo_id) REFERENCES cupos(id),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    FOREIGN KEY (empleado_id) REFERENCES empleados(id)
    );

-- Tarifa simple
CREATE TABLE IF NOT EXISTS tarifa (
                                      id INT AUTO_INCREMENT PRIMARY KEY,
                                      minutos INT NOT NULL,
                                      precio DECIMAL(10,2) NOT NULL
    );
INSERT IGNORE INTO tarifa (minutos, precio) VALUES (30, 2000.00);

-- Trigger para liberar cupos al eliminar tickets manualmente
DELIMITER //
CREATE TRIGGER trg_tickets_after_delete
    AFTER DELETE ON tickets
    FOR EACH ROW
BEGIN
    IF OLD.cupo_id IS NOT NULL THEN
    UPDATE cupos
    SET disponible = TRUE,
        estado = 'Libre'
    WHERE id = OLD.cupo_id;
END IF;
END//
DELIMITER ;

-- Tabla para manejar usuarios con mensualidad
CREATE TABLE IF NOT EXISTS mensualidades (
                                             id INT AUTO_INCREMENT PRIMARY KEY,
                                             usuario_id INT NOT NULL,
                                             cupo_id INT NOT NULL,
                                             fecha_inicio DATE NULL,
                                             fecha_fin DATE NULL,
                                             activo TINYINT(1) NOT NULL DEFAULT 1,
    valor_pagado DECIMAL(10,2) NOT NULL DEFAULT 0,
    fecha_pago DATETIME NOT NULL DEFAULT NOW(),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    FOREIGN KEY (cupo_id) REFERENCES cupos(id),
    UNIQUE KEY uk_mensualidad_usuario (usuario_id),
    UNIQUE KEY uk_mensualidad_cupo (cupo_id)
    );

-- Tarifas por tipo de vehículo (factor sobre tarifa base y precio mensual opcional)
CREATE TABLE IF NOT EXISTS tarifas_vehiculo (
                                                id INT AUTO_INCREMENT PRIMARY KEY,
                                                tipo_vehiculo VARCHAR(20) NOT NULL UNIQUE,
    factor DECIMAL(10,3) NOT NULL DEFAULT 1.0,
    precio_mensual DECIMAL(10,2) NULL
    );

-- Valores por defecto
INSERT IGNORE INTO tarifas_vehiculo (tipo_vehiculo, factor, precio_mensual) VALUES
('Carro', 1.0, NULL),
('Moto', 0.7, NULL),
('Bicicleta', 0.5, NULL);

-- ==========================
--  NUEVAS ENTIDADES: CAJAS, TURNOS, CIERRES
-- ==========================

CREATE TABLE IF NOT EXISTS cajas (
                                     id INT AUTO_INCREMENT PRIMARY KEY,
                                     nombre VARCHAR(100) NOT NULL UNIQUE,
    activa TINYINT(1) NOT NULL DEFAULT 1
    );

-- Restricción lógica: 1 turno abierto/pendiente por caja
CREATE TABLE IF NOT EXISTS turnos (
                                      id INT AUTO_INCREMENT PRIMARY KEY,
                                      empleado_id INT NOT NULL,
                                      caja_id INT NOT NULL,
                                      fecha_inicio DATETIME NOT NULL DEFAULT NOW(),
    fecha_cierre DATETIME NULL,
    monto_inicial DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    monto_final DECIMAL(10,2) NULL,
    estado VARCHAR(30) NOT NULL,
    CONSTRAINT fk_turno_empleado FOREIGN KEY (empleado_id) REFERENCES empleados(id),
    CONSTRAINT fk_turno_caja FOREIGN KEY (caja_id) REFERENCES cajas(id)
    );

CREATE TABLE IF NOT EXISTS cierres_caja (
                                            id INT AUTO_INCREMENT PRIMARY KEY,
                                            turno_id INT NOT NULL UNIQUE,
                                            monto_esperado DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    monto_contado DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    diferencia DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    observaciones_operario TEXT NULL,
    estado_aprobacion VARCHAR(20) NOT NULL DEFAULT 'Pendiente',
    administrador_id INT NULL,
    fecha_aprobacion DATETIME NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_cierre_turno FOREIGN KEY (turno_id) REFERENCES turnos(id),
    CONSTRAINT fk_cierre_admin FOREIGN KEY (administrador_id) REFERENCES empleados(id),
    monto_corregido DOUBLE NULL,
    observacion_correccion VARCHAR(300) NULL,
    fecha_correccion DATETIME NULL
    );

-- Relación de transacciones con turno
ALTER TABLE tickets
    ADD COLUMN turno_id INT NULL,
    ADD CONSTRAINT fk_ticket_turno FOREIGN KEY (turno_id) REFERENCES turnos(id);

ALTER TABLE mensualidades
    ADD COLUMN turno_id INT NULL,
    ADD CONSTRAINT fk_mensualidad_turno FOREIGN KEY (turno_id) REFERENCES turnos(id);

-- Tabla para asignar cajas a operarios
CREATE TABLE IF NOT EXISTS empleado_caja (
                                             id INT AUTO_INCREMENT PRIMARY KEY,
                                             empleado_id INT NOT NULL,
                                             caja_id INT NOT NULL,
                                             fecha_asignacion DATETIME NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_empleado_caja_empleado FOREIGN KEY (empleado_id) REFERENCES empleados(id) ON DELETE CASCADE,
    CONSTRAINT fk_empleado_caja_caja FOREIGN KEY (caja_id) REFERENCES cajas(id) ON DELETE CASCADE,
    UNIQUE KEY uk_empleado_caja (empleado_id, caja_id),
    UNIQUE KEY uk_empleado_caja_caja (caja_id)
    );

-- Caja reservada para operaciones del administrador (no asignable a operarios)
INSERT IGNORE INTO cajas (nombre, activa) VALUES ('Caja Administrador', 0);

-- Bitácora de acciones administrativas (registro de auditoría)
CREATE TABLE IF NOT EXISTS bitacora_admin (
                                              id INT AUTO_INCREMENT PRIMARY KEY,
                                              admin_id INT NOT NULL,
                                              accion VARCHAR(100) NOT NULL,
    descripcion TEXT NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bitacora_admin_empleado FOREIGN KEY (admin_id) REFERENCES empleados(id)
    );

-- =====================================================
--  MULTI-SUCURSAL: TABLA PARQUEADEROS Y RELACIONES
-- =====================================================

-- 1) Crear tabla de sucursales / parqueaderos
CREATE TABLE IF NOT EXISTS parqueaderos (
                                            id INT AUTO_INCREMENT PRIMARY KEY,
                                            nombre VARCHAR(100) NOT NULL,
    direccion VARCHAR(200) NULL,
    ciudad VARCHAR(100) NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    cantidad_cupos INT NOT NULL DEFAULT 0
    );

-- Sede principal por defecto (para lo que ya existe)
INSERT INTO parqueaderos (id, nombre, direccion, ciudad, activo, cantidad_cupos)
VALUES (
           1,
           'Parqueadero Principal',
           'Dirección por defecto',
           'Ciudad',
           1,
           0
       )
    ON DUPLICATE KEY UPDATE
                         nombre = VALUES(nombre),
                         direccion = VALUES(direccion),
                         ciudad = VALUES(ciudad),
                         activo = VALUES(activo);

-- ✅ Caja por defecto para la sede principal
-- (la columna parqueadero_id se añadirá después y se rellenará con el UPDATE)
INSERT IGNORE INTO cajas (nombre, activa)
VALUES ('Caja principal', 1);

-- =====================================================
-- 2) EMPLEADOS -> PARQUEADERO
-- =====================================================

-- Agregar columna parqueadero_id (permitimos NULL al inicio)
ALTER TABLE empleados
    ADD COLUMN parqueadero_id INT NULL AFTER rol_id;

-- Agregar relación con parqueaderos
ALTER TABLE empleados
    ADD CONSTRAINT fk_empleado_parqueadero
        FOREIGN KEY (parqueadero_id) REFERENCES parqueaderos(id);

-- Asignar por defecto la sede 1 a los empleados existentes (por ahora operarios)
UPDATE empleados
SET parqueadero_id = 1
WHERE parqueadero_id IS NULL
  AND rol_id = 2;

-- =====================================================
-- 3) CUPOS -> PARQUEADERO
-- =====================================================

-- Agregar columna parqueadero_id (permitimos NULL primero)
ALTER TABLE cupos
    ADD COLUMN parqueadero_id INT NULL AFTER estado;

-- Convertirla a NOT NULL
ALTER TABLE cupos
    MODIFY COLUMN parqueadero_id INT NOT NULL;

-- Agregar relación con parqueaderos
ALTER TABLE cupos
    ADD CONSTRAINT fk_cupo_parqueadero
        FOREIGN KEY (parqueadero_id) REFERENCES parqueaderos(id);

-- =====================================================
-- 4) CAJAS -> PARQUEADERO
-- =====================================================

-- Cada caja pertenece a una sucursal
ALTER TABLE cajas
    ADD COLUMN parqueadero_id INT NULL AFTER nombre;

-- Asignar cajas existentes (Caja Administrador + Caja principal) a la Sede Principal
UPDATE cajas
SET parqueadero_id = 1
WHERE id > 0
  AND parqueadero_id IS NULL;

ALTER TABLE cajas
    MODIFY COLUMN parqueadero_id INT NOT NULL;

ALTER TABLE cajas
    ADD CONSTRAINT fk_caja_parqueadero
        FOREIGN KEY (parqueadero_id) REFERENCES parqueaderos(id);

-- =====================================================
-- 5) TICKETS -> PARQUEADERO
-- =====================================================

-- Agregar columna parqueadero_id a tickets
ALTER TABLE tickets
    ADD COLUMN parqueadero_id INT NULL AFTER empleado_id;

-- Rellenar parqueadero_id en tickets usando el cupo asociado
UPDATE tickets t
    JOIN cupos c ON t.cupo_id = c.id
    SET t.parqueadero_id = c.parqueadero_id
WHERE t.parqueadero_id IS NULL
  AND t.cupo_id IS NOT NULL;

-- Relación con parqueaderos (dejamos NULL permitido por si hay tickets sin cupo)
ALTER TABLE tickets
    ADD CONSTRAINT fk_ticket_parqueadero
        FOREIGN KEY (parqueadero_id) REFERENCES parqueaderos(id);

-- =====================================================
-- 6) MENSUALIDADES -> PARQUEADERO
-- =====================================================

-- Agregar columna parqueadero_id (permitimos NULL primero)
ALTER TABLE mensualidades
    ADD COLUMN parqueadero_id INT NULL AFTER turno_id;

SET SQL_SAFE_UPDATES = 0;

-- Rellenar parqueadero_id usando el cupo
UPDATE mensualidades m
    JOIN cupos c ON m.cupo_id = c.id
    SET m.parqueadero_id = c.parqueadero_id
WHERE m.parqueadero_id IS NULL;

-- Hacerla obligatoria (NOT NULL) porque una mensualidad siempre tiene cupo
ALTER TABLE mensualidades
    MODIFY COLUMN parqueadero_id INT NOT NULL;

-- Relación con parqueaderos
ALTER TABLE mensualidades
    ADD CONSTRAINT fk_mensualidad_parqueadero
        FOREIGN KEY (parqueadero_id) REFERENCES parqueaderos(id);

CREATE TABLE IF NOT EXISTS auditoria (
                                         id INT AUTO_INCREMENT PRIMARY KEY,
                                         empleado_id INT NOT NULL,
                                         empleado_nombre VARCHAR(100) NOT NULL,
    empleado_usuario VARCHAR(50) NOT NULL,
    rol VARCHAR(50) NOT NULL,
    tipo_evento VARCHAR(50) NOT NULL,
    categoria VARCHAR(50) NOT NULL,
    accion VARCHAR(100) NOT NULL,
    descripcion TEXT NULL,
    entidad_tipo VARCHAR(50) NULL,
    entidad_id INT NULL,
    datos_anteriores TEXT NULL,
    datos_nuevos TEXT NULL,
    ip_address VARCHAR(45) NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    parqueadero_id INT NULL,
    CONSTRAINT fk_auditoria_empleado FOREIGN KEY (empleado_id) REFERENCES empleados(id),
    CONSTRAINT fk_auditoria_parqueadero FOREIGN KEY (parqueadero_id) REFERENCES parqueaderos(id),
    INDEX idx_fecha_registro (fecha_registro),
    INDEX idx_empleado_id (empleado_id),
    INDEX idx_tipo_evento (tipo_evento),
    INDEX idx_categoria (categoria),
    INDEX idx_entidad (entidad_tipo, entidad_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Comentarios para documentación
ALTER TABLE auditoria COMMENT = 'Tabla centralizada de auditoría para registrar todas las acciones del sistema';
