-- ============================================
-- MUNDO DIGITAL STREAMING - BASE DE DATOS
-- Script SQL para PostgreSQL/MySQL
-- Convenciones: keywords en minúsculas, sin joins explícitos
-- ============================================

-- Tabla de usuarios del sistema
create table usuarios (
    id serial primary key,
    nombre varchar(100) not null,
    celular varchar(20) not null,
    correo_personal varchar(150) not null unique,
    password_hash varchar(255) not null,
    codigo_unico_sistema varchar(32) not null unique,
    rol varchar(20) not null default 'usuario' check (rol in ('usuario', 'administrador')),
    estado varchar(20) not null default 'activo' check (estado in ('activo', 'inactivo', 'suspendido')),
    fecha_creacion timestamp not null default current_timestamp,
    fecha_actualizacion timestamp not null default current_timestamp
);

-- Tabla de cuentas de streaming disponibles
create table cuentas (
    id serial primary key,
    servicio varchar(50) not null,
    correo_streaming varchar(150) not null,
    password_streaming varchar(255) not null,
    perfil varchar(50) default null,
    duracion_dias integer not null default 30,
    fecha_inicio date not null default current_date,
    fecha_vencimiento date not null,
    estado varchar(20) not null default 'disponible' check (estado in ('disponible', 'asignada', 'vencida', 'bloqueada')),
    fecha_creacion timestamp not null default current_timestamp,
    fecha_actualizacion timestamp not null default current_timestamp
);

-- Tabla de asignaciones de cuentas a usuarios
create table asignaciones (
    id serial primary key,
    usuario_id integer not null references usuarios(id) on delete cascade,
    cuenta_id integer not null references cuentas(id) on delete cascade,
    fecha_asignacion timestamp not null default current_timestamp,
    fecha_vencimiento_asignacion date not null,
    estado varchar(20) not null default 'activa' check (estado in ('activa', 'vencida', 'revocada')),
    unique(usuario_id, cuenta_id)
);

-- Tabla de registros de códigos de verificación
create table registros_codigos (
    id serial primary key,
    usuario_id integer not null references usuarios(id) on delete cascade,
    servicio varchar(50) not null,
    correo_destino varchar(150) not null,
    codigo_verificacion varchar(100) not null,
    metodo_envio varchar(20) not null default 'email' check (metodo_envio in ('email', 'manual')),
    estado varchar(20) not null default 'pendiente' check (estado in ('pendiente', 'entregado', 'expirado')),
    intentos_consulta integer not null default 0,
    fecha_solicitud timestamp not null default current_timestamp,
    fecha_entrega timestamp null,
    fecha_expiracion timestamp not null
);

-- Tabla de sesiones activas para control de inactividad
create table sesiones_activas (
    id serial primary key,
    usuario_id integer not null references usuarios(id) on delete cascade,
    token_sesion varchar(128) not null unique,
    ip_address varchar(45) not null,
    user_agent text,
    ultima_actividad timestamp not null default current_timestamp,
    fecha_inicio timestamp not null default current_timestamp,
    estado varchar(20) not null default 'activa' check (estado in ('activa', 'cerrada', 'expirada'))
);

-- Tabla de logs de auditoría del sistema
create table logs_auditoria (
    id serial primary key,
    usuario_id integer null references usuarios(id) on delete set null,
    accion varchar(100) not null,
    tabla_afectada varchar(50) null,
    registro_id integer null,
    datos_anteriores jsonb null,
    datos_nuevos jsonb null,
    ip_address varchar(45) not null,
    fecha_registro timestamp not null default current_timestamp
);

-- Índices para optimización de consultas
create index idx_usuarios_correo on usuarios(correo_personal);
create index idx_usuarios_codigo on usuarios(codigo_unico_sistema);
create index idx_usuarios_rol on usuarios(rol);
create index idx_cuentas_servicio on cuentas(servicio);
create index idx_cuentas_estado on cuentas(estado);
create index idx_asignaciones_usuario on asignaciones(usuario_id);
create index idx_asignaciones_cuenta on asignaciones(cuenta_id);
create index idx_registros_usuario on registros_codigos(usuario_id);
create index idx_registros_estado on registros_codigos(estado);
create index idx_sesiones_usuario on sesiones_activas(usuario_id);
create index idx_sesiones_token on sesiones_activas(token_sesion);
create index idx_logs_usuario on logs_auditoria(usuario_id);
create index idx_logs_fecha on logs_auditoria(fecha_registro);

-- Insertar administrador por defecto
-- Password: Admin123! (hash generado con PASSWORD_BCRYPT)
insert into usuarios (nombre, celular, correo_personal, password_hash, codigo_unico_sistema, rol) 
values (
    'Administrador Principal',
    '0000000000',
    'admin@mundodigitalstreaming.com',
    '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
    'ADMIN-ROOT-001',
    'administrador'
);
