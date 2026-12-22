--
-- PostgreSQL database dump
--

\restrict EAH8kpVRwDD2aljO2fB05SfIGmo7VmLb9ZKccTpPFA4mcxHlYd7yxku1oDpa11A

-- Dumped from database version 18.3
-- Dumped by pg_dump version 18.3

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.torneo_equipos DROP CONSTRAINT IF EXISTS fk_te_torneo;
ALTER TABLE IF EXISTS ONLY public.torneo_equipos DROP CONSTRAINT IF EXISTS fk_te_equipo;
ALTER TABLE IF EXISTS ONLY public.resultado DROP CONSTRAINT IF EXISTS fk_resultado_perdedor;
ALTER TABLE IF EXISTS ONLY public.resultado DROP CONSTRAINT IF EXISTS fk_resultado_partida;
ALTER TABLE IF EXISTS ONLY public.resultado DROP CONSTRAINT IF EXISTS fk_resultado_ganador;
ALTER TABLE IF EXISTS ONLY public.partida DROP CONSTRAINT IF EXISTS fk_partida_visitante;
ALTER TABLE IF EXISTS ONLY public.partida DROP CONSTRAINT IF EXISTS fk_partida_torneo;
ALTER TABLE IF EXISTS ONLY public.partida DROP CONSTRAINT IF EXISTS fk_partida_local;
ALTER TABLE IF EXISTS ONLY public.equipo DROP CONSTRAINT IF EXISTS fk_equipo_capitan;
ALTER TABLE IF EXISTS ONLY public.equipo_integrantes DROP CONSTRAINT IF EXISTS fk_ei_usuario;
ALTER TABLE IF EXISTS ONLY public.equipo_integrantes DROP CONSTRAINT IF EXISTS fk_ei_equipo;
ALTER TABLE IF EXISTS ONLY public.usuario DROP CONSTRAINT IF EXISTS usuario_pkey;
ALTER TABLE IF EXISTS ONLY public.usuario DROP CONSTRAINT IF EXISTS usuario_nombre_usuario_key;
ALTER TABLE IF EXISTS ONLY public.usuario DROP CONSTRAINT IF EXISTS usuario_correo_key;
ALTER TABLE IF EXISTS ONLY public.torneo DROP CONSTRAINT IF EXISTS torneo_pkey;
ALTER TABLE IF EXISTS ONLY public.torneo_equipos DROP CONSTRAINT IF EXISTS torneo_equipos_pkey;
ALTER TABLE IF EXISTS ONLY public.resultado DROP CONSTRAINT IF EXISTS resultado_pkey;
ALTER TABLE IF EXISTS ONLY public.resultado DROP CONSTRAINT IF EXISTS resultado_id_partida_key;
ALTER TABLE IF EXISTS ONLY public.partida DROP CONSTRAINT IF EXISTS partida_pkey;
ALTER TABLE IF EXISTS ONLY public.equipo DROP CONSTRAINT IF EXISTS equipo_pkey;
ALTER TABLE IF EXISTS ONLY public.equipo DROP CONSTRAINT IF EXISTS equipo_nombre_equipo_key;
ALTER TABLE IF EXISTS ONLY public.equipo_integrantes DROP CONSTRAINT IF EXISTS equipo_integrantes_pkey;
ALTER TABLE IF EXISTS public.usuario ALTER COLUMN id_usuario DROP DEFAULT;
ALTER TABLE IF EXISTS public.torneo ALTER COLUMN id_torneo DROP DEFAULT;
ALTER TABLE IF EXISTS public.resultado ALTER COLUMN id_resultado DROP DEFAULT;
ALTER TABLE IF EXISTS public.partida ALTER COLUMN id_partida DROP DEFAULT;
ALTER TABLE IF EXISTS public.equipo ALTER COLUMN id_equipo DROP DEFAULT;
DROP SEQUENCE IF EXISTS public.usuario_id_usuario_seq;
DROP TABLE IF EXISTS public.usuario;
DROP SEQUENCE IF EXISTS public.torneo_id_torneo_seq;
DROP TABLE IF EXISTS public.torneo_equipos;
DROP TABLE IF EXISTS public.torneo;
DROP SEQUENCE IF EXISTS public.resultado_id_resultado_seq;
DROP TABLE IF EXISTS public.resultado;
DROP SEQUENCE IF EXISTS public.partida_id_partida_seq;
DROP TABLE IF EXISTS public.partida;
DROP TABLE IF EXISTS public.equipo_integrantes;
DROP SEQUENCE IF EXISTS public.equipo_id_equipo_seq;
DROP TABLE IF EXISTS public.equipo;
SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: equipo; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.equipo (
    id_equipo integer NOT NULL,
    nombre_equipo character varying(100) NOT NULL,
    descripcion text,
    logo character varying(255),
    fecha_creacion date DEFAULT CURRENT_DATE NOT NULL,
    estado character varying(20) DEFAULT 'ACTIVO'::character varying NOT NULL,
    id_capitan integer NOT NULL,
    CONSTRAINT equipo_estado_check CHECK (((estado)::text = ANY ((ARRAY['ACTIVO'::character varying, 'INACTIVO'::character varying, 'ELIMINADO'::character varying])::text[])))
);


ALTER TABLE public.equipo OWNER TO postgres;

--
-- Name: equipo_id_equipo_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.equipo_id_equipo_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.equipo_id_equipo_seq OWNER TO postgres;

--
-- Name: equipo_id_equipo_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.equipo_id_equipo_seq OWNED BY public.equipo.id_equipo;


--
-- Name: equipo_integrantes; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.equipo_integrantes (
    id_equipo integer NOT NULL,
    id_usuario integer NOT NULL,
    rol_equipo character varying(30) DEFAULT 'TITULAR'::character varying NOT NULL,
    fecha_ingreso date DEFAULT CURRENT_DATE NOT NULL
);


ALTER TABLE public.equipo_integrantes OWNER TO postgres;

--
-- Name: partida; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.partida (
    id_partida integer NOT NULL,
    id_torneo integer NOT NULL,
    equipo_local integer NOT NULL,
    equipo_visitante integer NOT NULL,
    fecha_partida timestamp without time zone NOT NULL,
    ronda character varying(50) NOT NULL,
    marcador_local integer DEFAULT 0 NOT NULL,
    marcador_visitante integer DEFAULT 0 NOT NULL,
    estado character varying(20) DEFAULT 'PROGRAMADA'::character varying NOT NULL,
    CONSTRAINT chk_equipos_distintos CHECK ((equipo_local <> equipo_visitante)),
    CONSTRAINT partida_estado_check CHECK (((estado)::text = ANY ((ARRAY['PROGRAMADA'::character varying, 'EN_JUEGO'::character varying, 'FINALIZADA'::character varying, 'CANCELADA'::character varying])::text[]))),
    CONSTRAINT partida_marcador_local_check CHECK ((marcador_local >= 0)),
    CONSTRAINT partida_marcador_visitante_check CHECK ((marcador_visitante >= 0))
);


ALTER TABLE public.partida OWNER TO postgres;

--
-- Name: partida_id_partida_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.partida_id_partida_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.partida_id_partida_seq OWNER TO postgres;

--
-- Name: partida_id_partida_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.partida_id_partida_seq OWNED BY public.partida.id_partida;


--
-- Name: resultado; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.resultado (
    id_resultado integer NOT NULL,
    id_partida integer NOT NULL,
    equipo_ganador integer NOT NULL,
    equipo_perdedor integer NOT NULL,
    puntos_obtenidos integer DEFAULT 3 NOT NULL,
    observaciones text,
    fecha_registro timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_ganador_distinto_perdedor CHECK ((equipo_ganador <> equipo_perdedor)),
    CONSTRAINT resultado_puntos_obtenidos_check CHECK ((puntos_obtenidos >= 0))
);


ALTER TABLE public.resultado OWNER TO postgres;

--
-- Name: resultado_id_resultado_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.resultado_id_resultado_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.resultado_id_resultado_seq OWNER TO postgres;

--
-- Name: resultado_id_resultado_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.resultado_id_resultado_seq OWNED BY public.resultado.id_resultado;


--
-- Name: torneo; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.torneo (
    id_torneo integer NOT NULL,
    nombre character varying(120) NOT NULL,
    videojuego character varying(80) NOT NULL,
    descripcion text,
    fecha_inicio timestamp without time zone NOT NULL,
    fecha_fin timestamp without time zone NOT NULL,
    modalidad character varying(40) NOT NULL,
    max_participantes integer NOT NULL,
    premio numeric(10,2) DEFAULT 0.00 NOT NULL,
    estado character varying(20) DEFAULT 'PROGRAMADO'::character varying NOT NULL,
    CONSTRAINT chk_torneo_fechas CHECK ((fecha_fin >= fecha_inicio)),
    CONSTRAINT torneo_estado_check CHECK (((estado)::text = ANY ((ARRAY['PROGRAMADO'::character varying, 'INSCRIPCIONES'::character varying, 'EN_CURSO'::character varying, 'FINALIZADO'::character varying, 'CANCELADO'::character varying])::text[]))),
    CONSTRAINT torneo_max_participantes_check CHECK ((max_participantes >= 2)),
    CONSTRAINT torneo_premio_check CHECK ((premio >= (0)::numeric))
);


ALTER TABLE public.torneo OWNER TO postgres;

--
-- Name: torneo_equipos; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.torneo_equipos (
    id_torneo integer NOT NULL,
    id_equipo integer NOT NULL,
    fecha_inscripcion timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    estado_inscripcion character varying(20) DEFAULT 'CONFIRMADO'::character varying NOT NULL,
    CONSTRAINT torneo_equipos_estado_inscripcion_check CHECK (((estado_inscripcion)::text = ANY ((ARRAY['PENDIENTE'::character varying, 'CONFIRMADO'::character varying, 'RETIRADO'::character varying, 'DESCALIFICADO'::character varying])::text[])))
);


ALTER TABLE public.torneo_equipos OWNER TO postgres;

--
-- Name: torneo_id_torneo_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.torneo_id_torneo_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.torneo_id_torneo_seq OWNER TO postgres;

--
-- Name: torneo_id_torneo_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.torneo_id_torneo_seq OWNED BY public.torneo.id_torneo;


--
-- Name: usuario; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.usuario (
    id_usuario integer NOT NULL,
    nombre character varying(80) NOT NULL,
    apellido character varying(80) NOT NULL,
    correo character varying(150) NOT NULL,
    "contraseña" character varying(255) NOT NULL,
    nombre_usuario character varying(50) NOT NULL,
    rol character varying(20) NOT NULL,
    fecha_registro timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    estado character varying(20) DEFAULT 'ACTIVO'::character varying NOT NULL,
    CONSTRAINT usuario_estado_check CHECK (((estado)::text = ANY ((ARRAY['ACTIVO'::character varying, 'INACTIVO'::character varying, 'SUSPENDIDO'::character varying])::text[]))),
    CONSTRAINT usuario_rol_check CHECK (((rol)::text = ANY ((ARRAY['JUGADOR'::character varying, 'ORGANIZADOR'::character varying, 'ADMINISTRADOR'::character varying])::text[])))
);


ALTER TABLE public.usuario OWNER TO postgres;

--
-- Name: usuario_id_usuario_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.usuario_id_usuario_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.usuario_id_usuario_seq OWNER TO postgres;

--
-- Name: usuario_id_usuario_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.usuario_id_usuario_seq OWNED BY public.usuario.id_usuario;


--
-- Name: equipo id_equipo; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo ALTER COLUMN id_equipo SET DEFAULT nextval('public.equipo_id_equipo_seq'::regclass);


--
-- Name: partida id_partida; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.partida ALTER COLUMN id_partida SET DEFAULT nextval('public.partida_id_partida_seq'::regclass);


--
-- Name: resultado id_resultado; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.resultado ALTER COLUMN id_resultado SET DEFAULT nextval('public.resultado_id_resultado_seq'::regclass);


--
-- Name: torneo id_torneo; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.torneo ALTER COLUMN id_torneo SET DEFAULT nextval('public.torneo_id_torneo_seq'::regclass);


--
-- Name: usuario id_usuario; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.usuario ALTER COLUMN id_usuario SET DEFAULT nextval('public.usuario_id_usuario_seq'::regclass);


--
-- Data for Name: equipo; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.equipo (id_equipo, nombre_equipo, descripcion, logo, fecha_creacion, estado, id_capitan) FROM stdin;
1	Vanguard Esports	Escuadra competitiva enfocada en shooters tácticos y torneos LAN.	vanguard_logo.png	2026-12-14	ACTIVO	3
2	Nebula Gaming	Equipo multidisciplinario con roster sólido en arenas competitivas.	nebula_logo.png	2026-12-14	ACTIVO	5
10	Nasuria	Escuadra entretenida y con buena comunicación	\N	2026-12-15	ACTIVO	1
\.


--
-- Data for Name: equipo_integrantes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.equipo_integrantes (id_equipo, id_usuario, rol_equipo, fecha_ingreso) FROM stdin;
1	3	CAPITAN	2026-12-14
1	4	TITULAR	2026-12-14
2	5	CAPITAN	2026-12-14
2	6	TITULAR	2026-12-14
\.


--
-- Data for Name: partida; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.partida (id_partida, id_torneo, equipo_local, equipo_visitante, fecha_partida, ronda, marcador_local, marcador_visitante, estado) FROM stdin;
1	1	1	2	2026-12-18 17:00:00	Cuartos de Final	13	9	FINALIZADA
\.


--
-- Data for Name: resultado; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.resultado (id_resultado, id_partida, equipo_ganador, equipo_perdedor, puntos_obtenidos, observaciones, fecha_registro) FROM stdin;
1	1	1	2	3	Victoria limpia de Vanguard Esports en el mapa decisivo.	2026-12-14 10:08:43.016125
\.


--
-- Data for Name: torneo; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.torneo (id_torneo, nombre, videojuego, descripcion, fecha_inicio, fecha_fin, modalidad, max_participantes, premio, estado) FROM stdin;
1	NEXUS Winter Championship	Valorant	Torneo eliminatorio y fase de grupos con transmisión oficial.	2026-12-18 15:00:00	2026-12-22 22:00:00	5v5 Eliminación	16	1500.00	INSCRIPCIONES
2	NEXUS Clash Cup	League of Legends	Copa competitiva regional con arbitraje en vivo.	2027-01-10 14:00:00	2027-01-12 21:00:00	5v5 Bracket	8	1000.00	PROGRAMADO
3	CupMash	Free Fire, Call of Duty	Torneo creado desde NEXUS Web	2026-12-16 00:48:55.707341	2026-12-20 00:48:55.708696	4v4 Eliminaciones	8	1000.00	INSCRIPCIONES
\.


--
-- Data for Name: torneo_equipos; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.torneo_equipos (id_torneo, id_equipo, fecha_inscripcion, estado_inscripcion) FROM stdin;
1	1	2026-12-14 10:08:42.996184	CONFIRMADO
1	2	2026-12-14 10:08:42.996184	CONFIRMADO
\.


--
-- Data for Name: usuario; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.usuario (id_usuario, nombre, apellido, correo, "contraseña", nombre_usuario, rol, fecha_registro, estado) FROM stdin;
1	Matías	Ruales	admin@nexus.gg	hash_admin_seguro	mat_admin	ADMINISTRADOR	2026-12-14 10:08:42.905785	ACTIVO
2	Camila	Ruales	org@nexus.gg	hash_org_seguro	camila_org	ORGANIZADOR	2026-12-14 10:08:42.905785	ACTIVO
3	Lucas	Vega	lucas.vega@nexus.gg	hash_jug_1	lucas_gg	JUGADOR	2026-12-14 10:08:42.905785	ACTIVO
4	Sofía	Mendoza	sofia.m@nexus.gg	hash_jug_2	sofia_aim	JUGADOR	2026-12-14 10:08:42.905785	ACTIVO
5	Diego	Paz	diego.paz@nexus.gg	hash_jug_3	diego_mid	JUGADOR	2026-12-14 10:08:42.905785	ACTIVO
6	Valentina	Cruz	val.cruz@nexus.gg	hash_jug_4	val_supp	JUGADOR	2026-12-14 10:08:42.905785	ACTIVO
\.


--
-- Name: equipo_id_equipo_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.equipo_id_equipo_seq', 10, true);


--
-- Name: partida_id_partida_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.partida_id_partida_seq', 1, true);


--
-- Name: resultado_id_resultado_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.resultado_id_resultado_seq', 1, true);


--
-- Name: torneo_id_torneo_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.torneo_id_torneo_seq', 3, true);


--
-- Name: usuario_id_usuario_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.usuario_id_usuario_seq', 6, true);


--
-- Name: equipo_integrantes equipo_integrantes_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo_integrantes
    ADD CONSTRAINT equipo_integrantes_pkey PRIMARY KEY (id_equipo, id_usuario);


--
-- Name: equipo equipo_nombre_equipo_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo
    ADD CONSTRAINT equipo_nombre_equipo_key UNIQUE (nombre_equipo);


--
-- Name: equipo equipo_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo
    ADD CONSTRAINT equipo_pkey PRIMARY KEY (id_equipo);


--
-- Name: partida partida_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.partida
    ADD CONSTRAINT partida_pkey PRIMARY KEY (id_partida);


--
-- Name: resultado resultado_id_partida_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.resultado
    ADD CONSTRAINT resultado_id_partida_key UNIQUE (id_partida);


--
-- Name: resultado resultado_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.resultado
    ADD CONSTRAINT resultado_pkey PRIMARY KEY (id_resultado);


--
-- Name: torneo_equipos torneo_equipos_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.torneo_equipos
    ADD CONSTRAINT torneo_equipos_pkey PRIMARY KEY (id_torneo, id_equipo);


--
-- Name: torneo torneo_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.torneo
    ADD CONSTRAINT torneo_pkey PRIMARY KEY (id_torneo);


--
-- Name: usuario usuario_correo_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.usuario
    ADD CONSTRAINT usuario_correo_key UNIQUE (correo);


--
-- Name: usuario usuario_nombre_usuario_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.usuario
    ADD CONSTRAINT usuario_nombre_usuario_key UNIQUE (nombre_usuario);


--
-- Name: usuario usuario_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.usuario
    ADD CONSTRAINT usuario_pkey PRIMARY KEY (id_usuario);


--
-- Name: equipo_integrantes fk_ei_equipo; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo_integrantes
    ADD CONSTRAINT fk_ei_equipo FOREIGN KEY (id_equipo) REFERENCES public.equipo(id_equipo) ON UPDATE CASCADE ON DELETE CASCADE;


--
-- Name: equipo_integrantes fk_ei_usuario; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo_integrantes
    ADD CONSTRAINT fk_ei_usuario FOREIGN KEY (id_usuario) REFERENCES public.usuario(id_usuario) ON UPDATE CASCADE ON DELETE CASCADE;


--
-- Name: equipo fk_equipo_capitan; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.equipo
    ADD CONSTRAINT fk_equipo_capitan FOREIGN KEY (id_capitan) REFERENCES public.usuario(id_usuario) ON UPDATE CASCADE ON DELETE RESTRICT;


--
-- Name: partida fk_partida_local; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.partida
    ADD CONSTRAINT fk_partida_local FOREIGN KEY (equipo_local) REFERENCES public.equipo(id_equipo) ON UPDATE CASCADE ON DELETE RESTRICT;


--
-- Name: partida fk_partida_torneo; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.partida
    ADD CONSTRAINT fk_partida_torneo FOREIGN KEY (id_torneo) REFERENCES public.torneo(id_torneo) ON UPDATE CASCADE ON DELETE CASCADE;


--
-- Name: partida fk_partida_visitante; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.partida
    ADD CONSTRAINT fk_partida_visitante FOREIGN KEY (equipo_visitante) REFERENCES public.equipo(id_equipo) ON UPDATE CASCADE ON DELETE RESTRICT;


--
-- Name: resultado fk_resultado_ganador; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.resultado
    ADD CONSTRAINT fk_resultado_ganador FOREIGN KEY (equipo_ganador) REFERENCES public.equipo(id_equipo) ON UPDATE CASCADE ON DELETE RESTRICT;


--
-- Name: resultado fk_resultado_partida; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.resultado
    ADD CONSTRAINT fk_resultado_partida FOREIGN KEY (id_partida) REFERENCES public.partida(id_partida) ON UPDATE CASCADE ON DELETE CASCADE;


--
-- Name: resultado fk_resultado_perdedor; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.resultado
    ADD CONSTRAINT fk_resultado_perdedor FOREIGN KEY (equipo_perdedor) REFERENCES public.equipo(id_equipo) ON UPDATE CASCADE ON DELETE RESTRICT;


--
-- Name: torneo_equipos fk_te_equipo; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.torneo_equipos
    ADD CONSTRAINT fk_te_equipo FOREIGN KEY (id_equipo) REFERENCES public.equipo(id_equipo) ON UPDATE CASCADE ON DELETE RESTRICT;


--
-- Name: torneo_equipos fk_te_torneo; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.torneo_equipos
    ADD CONSTRAINT fk_te_torneo FOREIGN KEY (id_torneo) REFERENCES public.torneo(id_torneo) ON UPDATE CASCADE ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict EAH8kpVRwDD2aljO2fB05SfIGmo7VmLb9ZKccTpPFA4mcxHlYd7yxku1oDpa11A

