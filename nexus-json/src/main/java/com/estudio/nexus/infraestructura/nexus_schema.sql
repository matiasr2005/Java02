-- ============================================================
-- NEXUS - Gaming Tournament Platform
-- Paso 1: Esquema Relacional (5 Entidades Principales) y Datos
-- ============================================================

-- 1. ENTIDAD PRINCIPAL: USUARIO
CREATE TABLE usuario (
    id_usuario SERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    apellido VARCHAR(80) NOT NULL,
    correo VARCHAR(150) NOT NULL UNIQUE,
    contraseña VARCHAR(255) NOT NULL,
    nombre_usuario VARCHAR(50) NOT NULL UNIQUE,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('JUGADOR', 'ORGANIZADOR', 'ADMINISTRADOR')),
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO' CHECK (estado IN ('ACTIVO', 'INACTIVO', 'SUSPENDIDO'))
);

-- 2. ENTIDAD PRINCIPAL: EQUIPO
CREATE TABLE equipo (
    id_equipo SERIAL PRIMARY KEY,
    nombre_equipo VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT,
    logo VARCHAR(255),
    fecha_creacion DATE NOT NULL DEFAULT CURRENT_DATE,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO' CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    id_capitan INT NOT NULL,
    CONSTRAINT fk_equipo_capitan FOREIGN KEY (id_capitan)
        REFERENCES usuario (id_usuario)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

-- Tabla intermedia para administrar integrantes de un equipo
-- (sin crear una 6.a entidad principal)
CREATE TABLE equipo_integrantes (
    id_equipo INT NOT NULL,
    id_usuario INT NOT NULL,
    rol_equipo VARCHAR(30) NOT NULL DEFAULT 'TITULAR',
    fecha_ingreso DATE NOT NULL DEFAULT CURRENT_DATE,
    PRIMARY KEY (id_equipo, id_usuario),
    CONSTRAINT fk_ei_equipo FOREIGN KEY (id_equipo)
        REFERENCES equipo (id_equipo)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_ei_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario (id_usuario)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

-- 3. ENTIDAD PRINCIPAL: TORNEO
CREATE TABLE torneo (
    id_torneo SERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    videojuego VARCHAR(80) NOT NULL,
    descripcion TEXT,
    fecha_inicio TIMESTAMP NOT NULL,
    fecha_fin TIMESTAMP NOT NULL,
    modalidad VARCHAR(40) NOT NULL,
    max_participantes INT NOT NULL CHECK (max_participantes >= 2),
    premio DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (premio >= 0),
    estado VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADO'
        CHECK (estado IN ('PROGRAMADO', 'INSCRIPCIONES', 'EN_CURSO', 'FINALIZADO', 'CANCELADO')),
    CONSTRAINT chk_torneo_fechas CHECK (fecha_fin >= fecha_inicio)
);

-- Tabla intermedia: relación muchos a muchos entre TORNEO y EQUIPO
CREATE TABLE torneo_equipos (
    id_torneo INT NOT NULL,
    id_equipo INT NOT NULL,
    fecha_inscripcion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado_inscripcion VARCHAR(20) NOT NULL DEFAULT 'CONFIRMADO'
        CHECK (estado_inscripcion IN ('PENDIENTE', 'CONFIRMADO', 'RETIRADO', 'DESCALIFICADO')),
    PRIMARY KEY (id_torneo, id_equipo),
    CONSTRAINT fk_te_torneo FOREIGN KEY (id_torneo)
        REFERENCES torneo (id_torneo)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_te_equipo FOREIGN KEY (id_equipo)
        REFERENCES equipo (id_equipo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

-- 4. ENTIDAD PRINCIPAL: PARTIDA
CREATE TABLE partida (
    id_partida SERIAL PRIMARY KEY,
    id_torneo INT NOT NULL,
    equipo_local INT NOT NULL,
    equipo_visitante INT NOT NULL,
    fecha_partida TIMESTAMP NOT NULL,
    ronda VARCHAR(50) NOT NULL,
    marcador_local INT NOT NULL DEFAULT 0 CHECK (marcador_local >= 0),
    marcador_visitante INT NOT NULL DEFAULT 0 CHECK (marcador_visitante >= 0),
    estado VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADA'
        CHECK (estado IN ('PROGRAMADA', 'EN_JUEGO', 'FINALIZADA', 'CANCELADA')),
    CONSTRAINT fk_partida_torneo FOREIGN KEY (id_torneo)
        REFERENCES torneo (id_torneo)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_partida_local FOREIGN KEY (equipo_local)
        REFERENCES equipo (id_equipo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_partida_visitante FOREIGN KEY (equipo_visitante)
        REFERENCES equipo (id_equipo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_equipos_distintos CHECK (equipo_local <> equipo_visitante)
);

-- 5. ENTIDAD PRINCIPAL: RESULTADO
CREATE TABLE resultado (
    id_resultado SERIAL PRIMARY KEY,
    id_partida INT NOT NULL UNIQUE,
    equipo_ganador INT NOT NULL,
    equipo_perdedor INT NOT NULL,
    puntos_obtenidos INT NOT NULL DEFAULT 3 CHECK (puntos_obtenidos >= 0),
    observaciones TEXT,
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resultado_partida FOREIGN KEY (id_partida)
        REFERENCES partida (id_partida)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_resultado_ganador FOREIGN KEY (equipo_ganador)
        REFERENCES equipo (id_equipo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_resultado_perdedor FOREIGN KEY (equipo_perdedor)
        REFERENCES equipo (id_equipo)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT chk_ganador_distinto_perdedor CHECK (equipo_ganador <> equipo_perdedor)
);

-- ============================================================
-- DATOS DE PRUEBA (SEED)
-- ============================================================

INSERT INTO usuario (nombre, apellido, correo, contraseña, nombre_usuario, rol, estado) VALUES
('Matías', 'Ruales', 'admin@nexus.gg', 'hash_admin_seguro', 'mat_admin', 'ADMINISTRADOR', 'ACTIVO'),
('Camila', 'Ruales', 'org@nexus.gg', 'hash_org_seguro', 'camila_org', 'ORGANIZADOR', 'ACTIVO'),
('Lucas', 'Vega', 'lucas.vega@nexus.gg', 'hash_jug_1', 'lucas_gg', 'JUGADOR', 'ACTIVO'),
('Sofía', 'Mendoza', 'sofia.m@nexus.gg', 'hash_jug_2', 'sofia_aim', 'JUGADOR', 'ACTIVO'),
('Diego', 'Paz', 'diego.paz@nexus.gg', 'hash_jug_3', 'diego_mid', 'JUGADOR', 'ACTIVO'),
('Valentina', 'Cruz', 'val.cruz@nexus.gg', 'hash_jug_4', 'val_supp', 'JUGADOR', 'ACTIVO');

INSERT INTO equipo (nombre_equipo, descripcion, logo, estado, id_capitan) VALUES
('Vanguard Esports', 'Escuadra competitiva enfocada en shooters tácticos y torneos LAN.', 'vanguard_logo.png', 'ACTIVO', 3),
('Nebula Gaming', 'Equipo multidisciplinario con roster sólido en arenas competitivas.', 'nebula_logo.png', 'ACTIVO', 5);

INSERT INTO equipo_integrantes (id_equipo, id_usuario, rol_equipo) VALUES
(1, 3, 'CAPITAN'),
(1, 4, 'TITULAR'),
(2, 5, 'CAPITAN'),
(2, 6, 'TITULAR');

INSERT INTO torneo (nombre, videojuego, descripcion, fecha_inicio, fecha_fin, modalidad, max_participantes, premio, estado) VALUES
('NEXUS Winter Championship', 'Valorant', 'Torneo eliminatorio y fase de grupos con transmisión oficial.', '2026-12-18 15:00:00', '2026-12-22 22:00:00', '5v5 Eliminación', 16, 1500.00, 'INSCRIPCIONES'),
('NEXUS Clash Cup', 'League of Legends', 'Copa competitiva regional con arbitraje en vivo.', '2027-01-10 14:00:00', '2027-01-12 21:00:00', '5v5 Bracket', 8, 1000.00, 'PROGRAMADO');

INSERT INTO torneo_equipos (id_torneo, id_equipo, estado_inscripcion) VALUES
(1, 1, 'CONFIRMADO'),
(1, 2, 'CONFIRMADO');

INSERT INTO partida (id_torneo, equipo_local, equipo_visitante, fecha_partida, ronda, marcador_local, marcador_visitante, estado) VALUES
(1, 1, 2, '2026-12-18 17:00:00', 'Cuartos de Final', 13, 9, 'FINALIZADA');

INSERT INTO resultado (id_partida, equipo_ganador, equipo_perdedor, puntos_obtenidos, observaciones) VALUES
(1, 1, 2, 3, 'Victoria limpia de Vanguard Esports en el mapa decisivo.');

SELECT column_name, data_type
FROM information_schema.columns
WHERE table_name = 'torneo'
ORDER BY ordinal_position;
