-- ============================================
-- MUNDO DIGITAL STREAMING - BASE DE DATOS
-- Script SQL para MySQL 8.0+
-- Charset: utf8mb4 (soporte completo Unicode)
-- ============================================

CREATE DATABASE IF NOT EXISTS mundo_digital_streaming
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE mundo_digital_streaming;

-- Tabla de usuarios del sistema
CREATE TABLE usuarios (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    celular VARCHAR(20) NOT NULL,
    correo_personal VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    codigo_unico_sistema VARCHAR(32) NOT NULL UNIQUE,
    rol ENUM('usuario', 'administrador') NOT NULL DEFAULT 'usuario',
    estado ENUM('activo', 'inactivo', 'suspendido') NOT NULL DEFAULT 'activo',
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabla de cuentas de streaming disponibles
CREATE TABLE cuentas (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    servicio VARCHAR(50) NOT NULL,
    correo_streaming VARCHAR(150) NOT NULL,
    password_streaming VARCHAR(255) NOT NULL,
    perfil VARCHAR(50) DEFAULT NULL,
    duracion_dias INT NOT NULL DEFAULT 30,
    fecha_inicio DATE NOT NULL DEFAULT (CURRENT_DATE),
    fecha_vencimiento DATE NOT NULL,
    estado ENUM('disponible', 'asignada', 'vencida', 'bloqueada') NOT NULL DEFAULT 'disponible',
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabla de asignaciones de cuentas a usuarios
CREATE TABLE asignaciones (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    cuenta_id INT NOT NULL,
    fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_vencimiento_asignacion DATE NOT NULL,
    estado ENUM('activa', 'vencida', 'revocada') NOT NULL DEFAULT 'activa',
    UNIQUE KEY uk_usuario_cuenta (usuario_id, cuenta_id),
    CONSTRAINT fk_asignaciones_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_asignaciones_cuenta FOREIGN KEY (cuenta_id) REFERENCES cuentas(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabla de registros de códigos de verificación
CREATE TABLE registros_codigos (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    servicio VARCHAR(50) NOT NULL,
    correo_destino VARCHAR(150) NOT NULL,
    codigo_verificacion VARCHAR(100) NOT NULL,
    metodo_envio ENUM('email', 'manual') NOT NULL DEFAULT 'email',
    estado ENUM('pendiente', 'entregado', 'expirado') NOT NULL DEFAULT 'pendiente',
    intentos_consulta INT NOT NULL DEFAULT 0,
    fecha_solicitud TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_entrega TIMESTAMP NULL,
    fecha_expiracion TIMESTAMP NOT NULL,
    CONSTRAINT fk_registros_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabla de sesiones activas para control de inactividad
CREATE TABLE sesiones_activas (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    token_sesion VARCHAR(128) NOT NULL UNIQUE,
    ip_address VARCHAR(45) NOT NULL,
    user_agent TEXT,
    ultima_actividad TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    fecha_inicio TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('activa', 'cerrada', 'expirada') NOT NULL DEFAULT 'activa',
    CONSTRAINT fk_sesiones_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabla de logs de auditoría del sistema
CREATE TABLE logs_auditoria (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NULL,
    accion VARCHAR(100) NOT NULL,
    tabla_afectada VARCHAR(50) NULL,
    registro_id INT NULL,
    datos_anteriores JSON NULL,
    datos_nuevos JSON NULL,
    ip_address VARCHAR(45) NOT NULL,
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_logs_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Índices para optimización de consultas
-- (correo_personal, codigo_unico_sistema y token_sesion ya tienen índice por UNIQUE)
CREATE INDEX idx_usuarios_rol ON usuarios(rol);
CREATE INDEX idx_cuentas_servicio ON cuentas(servicio);
CREATE INDEX idx_cuentas_estado ON cuentas(estado);
CREATE INDEX idx_asignaciones_usuario ON asignaciones(usuario_id);
CREATE INDEX idx_asignaciones_cuenta ON asignaciones(cuenta_id);
CREATE INDEX idx_registros_usuario ON registros_codigos(usuario_id);
CREATE INDEX idx_registros_estado ON registros_codigos(estado);
CREATE INDEX idx_sesiones_usuario ON sesiones_activas(usuario_id);
CREATE INDEX idx_logs_usuario ON logs_auditoria(usuario_id);
CREATE INDEX idx_logs_fecha ON logs_auditoria(fecha_registro);

-- ============================================
-- ADMINISTRADOR POR DEFECTO
-- IMPORTANTE: Generar el hash antes de ejecutar:
--   php -r "echo password_hash('TuPasswordSeguro', PASSWORD_BCRYPT);"
-- Reemplazar HASH_AQUI con el resultado y cambiar el correo si corresponde.
-- ============================================
-- INSERT INTO usuarios (nombre, celular, correo_personal, password_hash, codigo_unico_sistema, rol)
-- VALUES (
--     'Administrador Principal',
--     '0000000000',
--     'admin@mundodigitalstreaming.com',
--     'HASH_AQUI',
--     'ADMIN-ROOT-001',
--     'administrador'
-- );
