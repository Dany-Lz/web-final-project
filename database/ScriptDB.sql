--
-- PostgreSQL database dump
--

\restrict 0RoVm0ial9Q9Kup9WUivYLFcM4rVhOZC0gFpZPCmD6VIfDbfHeB88gEuOhmKGXx

-- Dumped from database version 18.2
-- Dumped by pg_dump version 18.2

-- Started on 2026-11-21 22:46:17

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- TOC entry 229 (class 1255 OID 16743)
-- Name: check_competencia_estado_inscripcion(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.check_competencia_estado_inscripcion() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM COMPETENCIA WHERE id_comp = NEW.id_comp AND estado = 'Finalizada') THEN
        RAISE EXCEPTION 'No se puede inscribir a un atleta en una competencia que ya ha finalizado.';
    END IF;
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.check_competencia_estado_inscripcion() OWNER TO postgres;

--
-- TOC entry 231 (class 1255 OID 16751)
-- Name: check_competencia_inscripciones(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.check_competencia_inscripciones() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM INSCRIPCION WHERE id_comp = OLD.id_comp) THEN
        RAISE EXCEPTION 'No se puede eliminar la competencia porque ya tiene inscripciones registradas.';
    END IF;
    RETURN OLD;
END;
$$;


ALTER FUNCTION public.check_competencia_inscripciones() OWNER TO postgres;

--
-- TOC entry 230 (class 1255 OID 16749)
-- Name: check_pais_dependencias(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.check_pais_dependencias() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM ATLETA WHERE id_pais = OLD.id_pais) THEN
        RAISE EXCEPTION 'No se puede eliminar el país porque tiene atletas asociados.';
    END IF;
    IF EXISTS (SELECT 1 FROM CIUDAD WHERE id_pais = OLD.id_pais) THEN
        RAISE EXCEPTION 'No se puede eliminar el país porque tiene ciudades asociadas.';
    END IF;
    RETURN OLD;
END;
$$;


ALTER FUNCTION public.check_pais_dependencias() OWNER TO postgres;

--
-- TOC entry 233 (class 1255 OID 17074)
-- Name: update_esta_completa(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.update_esta_completa() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    
    IF NEW.fecha_fin_real IS NOT NULL THEN
        NEW.esta_completa := TRUE;
    ELSE
        NEW.esta_completa := FALSE;
    END IF;
    
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.update_esta_completa() OWNER TO postgres;

--
-- TOC entry 246 (class 1255 OID 17167)
-- Name: validar_fecha_fin_inscripcion(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.validar_fecha_fin_inscripcion() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    estado_comp VARCHAR(20);
    fecha_fin_comp DATE;
BEGIN
    -- Si se está intentando asignar una fecha de fin real
    IF NEW.fecha_fin_real IS NOT NULL THEN
        
        -- Obtener estado y fecha de fin de la competencia
        SELECT estado, fecha_fin_prevista INTO estado_comp, fecha_fin_comp
        FROM COMPETENCIA WHERE id_comp = NEW.id_comp;
        
        -- Regla 1: La competencia debe estar en curso o finalizada
        IF estado_comp = 'Programada' THEN
            RAISE EXCEPTION 'No se puede registrar fecha de fin: la competencia aún está Programada.';
        END IF;

        -- Regla 2: La fecha real no puede superar a la prevista (opcional pero recomendado)
        IF NEW.fecha_fin_real > fecha_fin_comp THEN
            RAISE EXCEPTION 'La fecha de fin real (%) no puede ser posterior a la fecha de fin prevista de la competencia (%).', NEW.fecha_fin_real, fecha_fin_comp;
        END IF;
        
    END IF;

    RETURN NEW;
END;
$$;


ALTER FUNCTION public.validar_fecha_fin_inscripcion() OWNER TO postgres;

--
-- TOC entry 247 (class 1255 OID 17169)
-- Name: validar_fechas_inscripcion(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.validar_fechas_inscripcion() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    estado_comp VARCHAR(20);
    fecha_fin_comp DATE;
BEGIN
    -- 1. Validar que la fecha de fin no sea anterior a la de inicio
    IF NEW.fecha_fin_real IS NOT NULL AND NEW.fecha_fin_real < NEW.fecha_inicio_insc THEN
        RAISE EXCEPTION 'La fecha de fin real (%) no puede ser anterior a la fecha de inicio de la inscripción (%).', NEW.fecha_fin_real, NEW.fecha_inicio_insc;
    END IF;
    
    -- 2. Validaciones solo si se está intentando asignar una fecha de fin real
    IF NEW.fecha_fin_real IS NOT NULL THEN
        
        -- Obtener estado y fecha de fin de la competencia
        SELECT estado, fecha_fin_prevista INTO estado_comp, fecha_fin_comp
        FROM competencia WHERE id_comp = NEW.id_comp;
        
        -- Regla 1: La competencia debe estar en curso o finalizada
        IF estado_comp = 'Programada' THEN
            RAISE EXCEPTION 'No se puede registrar fecha de fin: la competencia aún está Programada.';
        END IF;

        -- Regla 2: La fecha real no puede superar a la prevista
        IF NEW.fecha_fin_real > fecha_fin_comp THEN
            RAISE EXCEPTION 'La fecha de fin real (%) no puede ser posterior a la fecha de fin prevista de la competencia (%).', NEW.fecha_fin_real, fecha_fin_comp;
        END IF;
        
    END IF;

    RETURN NEW;
END;
$$;


ALTER FUNCTION public.validar_fechas_inscripcion() OWNER TO postgres;

--
-- TOC entry 248 (class 1255 OID 17055)
-- Name: validar_inscripcion(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.validar_inscripcion() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    estado_comp VARCHAR(20);
    fecha_inicio_comp DATE;
    fecha_fin_prevista DATE;
BEGIN
    SELECT c.estado, c.fecha_inicio_comp, c.fecha_fin_prevista 
    INTO estado_comp, fecha_inicio_comp, fecha_fin_prevista
    FROM COMPETENCIA c 
    WHERE c.id_comp = NEW.id_comp;
    
    --SOLO PARA INSERT: la competencia debe estar PROGRAMADA
    IF TG_OP = 'INSERT' AND estado_comp != 'Programada' THEN
        RAISE EXCEPTION 'Solo se permiten inscripciones para competencias PROGRAMADAS. Estado actual: %', estado_comp;
    END IF;
    
    --Fecha inicio inscripción debe estar dentro del período (solo para INSERT o si cambia la fecha)
    IF (TG_OP = 'INSERT' OR NEW.fecha_inicio_insc IS DISTINCT FROM OLD.fecha_inicio_insc) THEN
        IF NEW.fecha_inicio_insc < fecha_inicio_comp THEN
            RAISE EXCEPTION 'La fecha de inscripción (%) es anterior al inicio de la competencia (%).', NEW.fecha_inicio_insc, fecha_inicio_comp;
        END IF;
        
        IF NEW.fecha_inicio_insc > fecha_fin_prevista THEN
            RAISE EXCEPTION 'La fecha de inscripción (%) es posterior a la fecha de fin de la competencia (%).', NEW.fecha_inicio_insc, fecha_fin_prevista;
        END IF;
    END IF;
    
    --Fecha fin real no puede ser anterior a fecha inicio inscripción
    IF NEW.fecha_fin_real IS NOT NULL AND NEW.fecha_fin_real < NEW.fecha_inicio_insc THEN
        RAISE EXCEPTION 'La fecha de fin real (%) no puede ser anterior a la fecha de inicio de inscripción (%).', NEW.fecha_fin_real, NEW.fecha_inicio_insc;
    END IF;
    
    --Ganador o Finalista requieren fecha fin real
    IF NEW.resultado IN ('Ganador', 'Finalista') AND NEW.fecha_fin_real IS NULL THEN
        RAISE EXCEPTION 'Para asignar resultado "%" debe registrar la fecha de fin real.', NEW.resultado;
    END IF;
    
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.validar_inscripcion() OWNER TO postgres;

--
-- TOC entry 234 (class 1255 OID 17031)
-- Name: validar_inscripcion_competencia(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.validar_inscripcion_competencia() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    estado_comp VARCHAR(20);
BEGIN
    -- Obtener el estado de la competencia
    SELECT estado INTO estado_comp FROM COMPETENCIA WHERE id_comp = NEW.id_comp;
    
    -- Solo permitir inscripción si la competencia está PROGRAMADA
    IF estado_comp != 'Programada' THEN
        RAISE EXCEPTION 'No se puede inscribir un atleta a una competencia en estado "%". Solo se permiten inscripciones para competencias PROGRAMADAS.', estado_comp;
    END IF;
    
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.validar_inscripcion_competencia() OWNER TO postgres;

--
-- TOC entry 232 (class 1255 OID 17165)
-- Name: validar_inscripcion_estado(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.validar_inscripcion_estado() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    estado_comp VARCHAR(20);
BEGIN
    SELECT estado INTO estado_comp FROM competencia WHERE id_comp = NEW.id_comp;
    
    IF TG_OP = 'INSERT' AND estado_comp != 'Programada' THEN
        RAISE EXCEPTION 'No se puede inscribir: la competencia no está en estado Programada.';
    END IF;
    
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.validar_inscripcion_estado() OWNER TO postgres;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 222 (class 1259 OID 16425)
-- Name: atleta; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.atleta (
    id_atleta character varying(255) NOT NULL,
    nombre_atl character varying(255) NOT NULL,
    apellidos_atl character varying(255) NOT NULL,
    sexo character varying(255),
    contacto character varying(255),
    categ_deport character varying(255),
    id_pais character varying(255) NOT NULL,
    fecha_nacimiento date NOT NULL,
    CONSTRAINT check_apellidos_atl CHECK (((apellidos_atl)::text ~ '^[A-Za-zÁÉÍÓÚáéíóúÑñ\s]{2,50}$'::text)),
    CONSTRAINT check_atleta_apellidos CHECK ((length(TRIM(BOTH FROM apellidos_atl)) > 0)),
    CONSTRAINT check_atleta_categoria CHECK (((categ_deport)::text = ANY (ARRAY[('Principiante'::character varying)::text, ('Amateur'::character varying)::text, ('Profesional'::character varying)::text]))),
    CONSTRAINT check_atleta_contacto CHECK (((contacto)::text ~ '^[0-9\-\(\)\s\+]{5,20}$'::text)),
    CONSTRAINT check_atleta_nombre CHECK ((length(TRIM(BOTH FROM nombre_atl)) > 0)),
    CONSTRAINT check_atleta_sexo CHECK (((sexo)::bpchar = ANY (ARRAY['M'::bpchar, 'F'::bpchar]))),
    CONSTRAINT check_id_atleta_numeros CHECK (((id_atleta)::text ~ '^[0-9]{11}$'::text)),
    CONSTRAINT check_nombre_atl CHECK (((nombre_atl)::text ~ '^[A-Za-zÁÉÍÓÚáéíóúÑñ\s]{2,50}$'::text))
);


ALTER TABLE public.atleta OWNER TO postgres;

--
-- TOC entry 220 (class 1259 OID 16399)
-- Name: ciudad; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.ciudad (
    id_ciudad character varying(5) NOT NULL,
    nombre_ciudad character varying(100) NOT NULL,
    id_pais character varying(3) NOT NULL,
    CONSTRAINT check_ciudad_nombre CHECK ((length(TRIM(BOTH FROM nombre_ciudad)) > 0))
);


ALTER TABLE public.ciudad OWNER TO postgres;

--
-- TOC entry 223 (class 1259 OID 16439)
-- Name: competencia; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.competencia (
    id_comp character varying(5) NOT NULL,
    nombre_comp character varying(100) NOT NULL,
    estado character varying(20),
    fecha_inicio_comp date,
    fecha_fin_prevista date,
    id_sede character varying(5) NOT NULL,
    CONSTRAINT check_competencia_estado CHECK (((estado)::text = ANY ((ARRAY['Programada'::character varying, 'En curso'::character varying, 'Finalizada'::character varying])::text[]))),
    CONSTRAINT check_competencia_fechas CHECK ((fecha_fin_prevista >= fecha_inicio_comp)),
    CONSTRAINT check_competencia_nombre CHECK ((length(TRIM(BOTH FROM nombre_comp)) > 0))
);


ALTER TABLE public.competencia OWNER TO postgres;

--
-- TOC entry 224 (class 1259 OID 16452)
-- Name: entrenador; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.entrenador (
    ci_entren character varying(11) CONSTRAINT entrenador_id_entren_not_null NOT NULL,
    nombre_entren character varying(100) NOT NULL,
    apellidos_entren character varying(100) NOT NULL,
    direccion_entren character varying(200),
    CONSTRAINT check_apellidos_entren CHECK (((apellidos_entren)::text ~ '^[A-Za-zÁÉÍÓÚáéíóúÑñ\s]{2,50}$'::text)),
    CONSTRAINT check_ci_entren_numeros CHECK (((ci_entren)::text ~ '^[0-9]{11}$'::text)),
    CONSTRAINT check_entrenador_apellidos CHECK ((length(TRIM(BOTH FROM apellidos_entren)) > 0)),
    CONSTRAINT check_entrenador_nombre CHECK ((length(TRIM(BOTH FROM nombre_entren)) > 0)),
    CONSTRAINT check_nombre_entren CHECK (((nombre_entren)::text ~ '^[A-Za-zÁÉÍÓÚáéíóúÑñ\s]{2,50}$'::text))
);


ALTER TABLE public.entrenador OWNER TO postgres;

--
-- TOC entry 225 (class 1259 OID 16462)
-- Name: inscripcion; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.inscripcion (
    id_atleta character varying(11) NOT NULL,
    id_comp character varying(5) NOT NULL,
    fecha_inicio_insc date,
    fecha_fin_real date,
    resultado character varying(50) DEFAULT 'Participante'::character varying,
    esta_completa boolean,
    cant_medallas integer,
    ci_entren character varying(11),
    CONSTRAINT check_inscripcion_fechas CHECK (((fecha_fin_real IS NULL) OR (fecha_fin_real >= fecha_inicio_insc))),
    CONSTRAINT check_inscripcion_medallas CHECK ((cant_medallas >= 0)),
    CONSTRAINT check_inscripcion_resultado CHECK (((resultado IS NULL) OR (length(TRIM(BOTH FROM resultado)) > 0))),
    CONSTRAINT check_resultado_valido CHECK (((resultado)::text = ANY ((ARRAY['Participante'::character varying, 'Finalista'::character varying, 'Ganador'::character varying])::text[])))
);


ALTER TABLE public.inscripcion OWNER TO postgres;

--
-- TOC entry 226 (class 1259 OID 16484)
-- Name: marca; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.marca (
    id_marca character varying(5) NOT NULL,
    id_atleta character varying(11) NOT NULL,
    id_comp character varying(5) NOT NULL,
    valor_marca numeric(10,2),
    puesto integer,
    fecha_reg_marca date,
    id_tipo_prueba integer NOT NULL,
    CONSTRAINT check_marca_puesto CHECK ((puesto >= 1)),
    CONSTRAINT check_marca_valor_not_empty CHECK (((valor_marca IS NULL) OR (valor_marca > (0)::numeric)))
);


ALTER TABLE public.marca OWNER TO postgres;

--
-- TOC entry 219 (class 1259 OID 16392)
-- Name: pais; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.pais (
    id_pais character varying(255) NOT NULL,
    nombre_pais character varying(255) NOT NULL,
    CONSTRAINT check_pais_nombre CHECK ((length(TRIM(BOTH FROM nombre_pais)) > 0))
);


ALTER TABLE public.pais OWNER TO postgres;

--
-- TOC entry 221 (class 1259 OID 16412)
-- Name: sede; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.sede (
    id_sede character varying(5) NOT NULL,
    nombre_sede character varying(100) NOT NULL,
    id_ciudad character varying(5) NOT NULL,
    CONSTRAINT check_sede_nombre CHECK ((length(TRIM(BOTH FROM nombre_sede)) > 0))
);


ALTER TABLE public.sede OWNER TO postgres;

--
-- TOC entry 228 (class 1259 OID 17146)
-- Name: tipo_prueba; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.tipo_prueba (
    id_tipo_prueba integer NOT NULL,
    nombre character varying(100) NOT NULL,
    unidad_medida character varying(20) NOT NULL,
    CONSTRAINT check_unidad_valida CHECK (((unidad_medida)::text = ANY ((ARRAY['segundos'::character varying, 'metros'::character varying, 'minutos'::character varying, 'puntos'::character varying])::text[])))
);


ALTER TABLE public.tipo_prueba OWNER TO postgres;

--
-- TOC entry 227 (class 1259 OID 17145)
-- Name: tipo_prueba_id_tipo_prueba_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.tipo_prueba_id_tipo_prueba_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.tipo_prueba_id_tipo_prueba_seq OWNER TO postgres;

--
-- TOC entry 5079 (class 0 OID 0)
-- Dependencies: 227
-- Name: tipo_prueba_id_tipo_prueba_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.tipo_prueba_id_tipo_prueba_seq OWNED BY public.tipo_prueba.id_tipo_prueba;


--
-- TOC entry 4851 (class 2604 OID 17149)
-- Name: tipo_prueba id_tipo_prueba; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tipo_prueba ALTER COLUMN id_tipo_prueba SET DEFAULT nextval('public.tipo_prueba_id_tipo_prueba_seq'::regclass);


--
-- TOC entry 5067 (class 0 OID 16425)
-- Dependencies: 222
-- Data for Name: atleta; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.atleta (id_atleta, nombre_atl, apellidos_atl, sexo, contacto, categ_deport, id_pais, fecha_nacimiento) FROM stdin;
95051200123	Juan	Pérez Rodríguez	M	5551234567	Profesional	CUB	1997-11-21
98032000234	María	López Hernández	F	5557654321	Amateur	CUB	2000-11-21
94081500345	Carlos	Rodríguez García	M	5551112222	Profesional	MEX	1996-11-21
97010100456	Ana	Martínez Sánchez	F	5553334444	Amateur	MEX	1999-11-21
92021000567	Luis	Fernández Díaz	M	5555556666	Profesional	ESP	1994-11-21
99120100678	Laura	Gómez Ruiz	F	5557778888	Amateur	ESP	2002-11-21
98071500890	Sofía	Ramírez Morales	F	5551212121	Amateur	MEX	2000-11-21
05062167287	Danilo	Clausell Sánchez	M	56084199	Amateur	CUB	2006-11-21
\.


--
-- TOC entry 5065 (class 0 OID 16399)
-- Dependencies: 220
-- Data for Name: ciudad; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.ciudad (id_ciudad, nombre_ciudad, id_pais) FROM stdin;
HAB	La Habana	CUB
SCU	Santiago de Cuba	CUB
CDMX	Ciudad de México	MEX
GDL	Guadalajara	MEX
MAD	Madrid	ESP
BCN	Barcelona	ESP
\.


--
-- TOC entry 5068 (class 0 OID 16439)
-- Dependencies: 223
-- Data for Name: competencia; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.competencia (id_comp, nombre_comp, estado, fecha_inicio_comp, fecha_fin_prevista, id_sede) FROM stdin;
C004	Juegos Nacionales	En curso	2024-06-01	2024-06-10	ESTSC
C005	Copa de Campeones	En curso	2024-06-05	2024-06-12	ESTGL
C006	Campeonato Mundial	Finalizada	2024-01-15	2024-01-20	ESTBC
C003	Torneo Internacional	Programada	2026-10-05	2026-10-10	ESTMD
C001	Copa de la Amistad	Finalizada	2026-08-15	2026-08-20	ESTHB
C002	Campeonato Nacional	Finalizada	2026-09-10	2026-09-15	ESTCM
\.


--
-- TOC entry 5069 (class 0 OID 16452)
-- Dependencies: 224
-- Data for Name: entrenador; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.entrenador (ci_entren, nombre_entren, apellidos_entren, direccion_entren) FROM stdin;
75031000001	Roberto	García Martínez	Calle 1 No. 123, La Habana
80122500002	Ana	Rodríguez López	Avenida 2 No. 456, Ciudad de México
78110100003	Carlos	Fernández Sánchez	Calle 3 No. 789, Madrid
85060500004	María	López Pérez	Carrera 4 No. 101, Guadalajara
82111900005	José	Martínez Ruiz	Calle 5 No. 112, Barcelona
\.


--
-- TOC entry 5070 (class 0 OID 16462)
-- Dependencies: 225
-- Data for Name: inscripcion; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.inscripcion (id_atleta, id_comp, fecha_inicio_insc, fecha_fin_real, resultado, esta_completa, cant_medallas, ci_entren) FROM stdin;
95051200123	C001	2025-08-15	\N	Participante	f	0	75031000001
98032000234	C001	2025-08-15	\N	Participante	f	0	75031000001
94081500345	C002	2025-09-10	\N	Participante	f	0	80122500002
97010100456	C002	2025-09-10	\N	Participante	f	0	85060500004
92021000567	C003	2025-10-05	\N	Participante	f	0	78110100003
99120100678	C003	2025-10-05	\N	Participante	f	0	78110100003
99120100678	C006	2024-01-15	2024-01-19	Participante	t	0	78110100003
98071500890	C002	2025-09-10	\N	Participante	f	0	85060500004
98071500890	C005	2024-06-05	\N	Participante	f	0	85060500004
97010100456	C001	2026-08-15	\N	Participante	f	0	\N
05062167287	C001	2026-08-15	\N	Participante	f	0	\N
94081500345	C005	2024-06-05	\N	Participante	t	2	80122500002
95051200123	C004	2024-06-01	\N	Participante	t	3	75031000001
97010100456	C005	2024-06-05	\N	Participante	t	1	85060500004
98032000234	C004	2024-06-01	\N	Participante	t	1	75031000001
92021000567	C006	2024-01-15	2024-01-31	Ganador	t	0	78110100003
\.


--
-- TOC entry 5071 (class 0 OID 16484)
-- Dependencies: 226
-- Data for Name: marca; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.marca (id_marca, id_atleta, id_comp, valor_marca, puesto, fecha_reg_marca, id_tipo_prueba) FROM stdin;
M002	95051200123	C004	9.92	1	2024-06-04	1
M004	98032000234	C004	10.35	2	2024-06-04	1
M006	94081500345	C005	11.45	1	2024-06-08	1
M008	97010100456	C005	12.25	2	2024-06-08	1
M010	92021000567	C006	9.80	2	2024-01-16	1
M012	99120100678	C006	10.10	4	2024-01-16	1
\.


--
-- TOC entry 5064 (class 0 OID 16392)
-- Dependencies: 219
-- Data for Name: pais; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.pais (id_pais, nombre_pais) FROM stdin;
CUB	Cuba
MEX	México
ESP	España
\.


--
-- TOC entry 5066 (class 0 OID 16412)
-- Dependencies: 221
-- Data for Name: sede; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.sede (id_sede, nombre_sede, id_ciudad) FROM stdin;
ESTHB	Estadio Panamericano	HAB
COLHB	Coliseo de la Ciudad Deportiva	HAB
ESTSC	Estadio Guillermón Moncada	SCU
POLSC	Polideportivo Marte	SCU
ESTCM	Estadio Olímpico Universitario	CDMX
PALCM	Palacio de los Deportes	CDMX
ESTGL	Estadio Akron	GDL
POLGL	Polideportivo Revolución	GDL
ESTMD	Estadio Santiago Bernabéu	MAD
PALMD	Palacio de Vistalegre	MAD
ESTBC	Estadio Olímpico Lluís Companys	BCN
PALBC	Palau Sant Jordi	BCN
\.


--
-- TOC entry 5073 (class 0 OID 17146)
-- Dependencies: 228
-- Data for Name: tipo_prueba; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.tipo_prueba (id_tipo_prueba, nombre, unidad_medida) FROM stdin;
1	100m planos	segundos
2	200m planos	segundos
3	Salto largo	metros
4	Salto alto	metros
5	Lanzamiento de bala	metros
\.


--
-- TOC entry 5080 (class 0 OID 0)
-- Dependencies: 227
-- Name: tipo_prueba_id_tipo_prueba_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.tipo_prueba_id_tipo_prueba_seq', 5, true);


--
-- TOC entry 4885 (class 2606 OID 17094)
-- Name: atleta atleta_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.atleta
    ADD CONSTRAINT atleta_pkey PRIMARY KEY (id_atleta);


--
-- TOC entry 4881 (class 2606 OID 16890)
-- Name: ciudad ciudad_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.ciudad
    ADD CONSTRAINT ciudad_pkey PRIMARY KEY (id_ciudad);


--
-- TOC entry 4887 (class 2606 OID 16926)
-- Name: competencia competencia_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competencia
    ADD CONSTRAINT competencia_pkey PRIMARY KEY (id_comp);


--
-- TOC entry 4889 (class 2606 OID 16972)
-- Name: entrenador entrenador_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.entrenador
    ADD CONSTRAINT entrenador_pkey PRIMARY KEY (ci_entren);


--
-- TOC entry 4893 (class 2606 OID 16948)
-- Name: inscripcion inscripcion_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.inscripcion
    ADD CONSTRAINT inscripcion_pkey PRIMARY KEY (id_atleta, id_comp);


--
-- TOC entry 4896 (class 2606 OID 17050)
-- Name: marca marca_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.marca
    ADD CONSTRAINT marca_pkey PRIMARY KEY (id_marca);


--
-- TOC entry 4879 (class 2606 OID 17077)
-- Name: pais pais_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.pais
    ADD CONSTRAINT pais_pkey PRIMARY KEY (id_pais);


--
-- TOC entry 4883 (class 2606 OID 16902)
-- Name: sede sede_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sede
    ADD CONSTRAINT sede_pkey PRIMARY KEY (id_sede);


--
-- TOC entry 4898 (class 2606 OID 17157)
-- Name: tipo_prueba tipo_prueba_nombre_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tipo_prueba
    ADD CONSTRAINT tipo_prueba_nombre_key UNIQUE (nombre);


--
-- TOC entry 4900 (class 2606 OID 17155)
-- Name: tipo_prueba tipo_prueba_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.tipo_prueba
    ADD CONSTRAINT tipo_prueba_pkey PRIMARY KEY (id_tipo_prueba);


--
-- TOC entry 4890 (class 1259 OID 16956)
-- Name: fki_inscripcion_ci_entren_fkey; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX fki_inscripcion_ci_entren_fkey ON public.inscripcion USING btree (ci_entren);


--
-- TOC entry 4891 (class 1259 OID 16939)
-- Name: fki_inscripcion_id_atleta_fkey; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX fki_inscripcion_id_atleta_fkey ON public.inscripcion USING btree (id_atleta);


--
-- TOC entry 4894 (class 1259 OID 16964)
-- Name: fki_marca_id_atleta_id_comp_fkey; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX fki_marca_id_atleta_id_comp_fkey ON public.marca USING btree (id_atleta, id_comp);


--
-- TOC entry 4912 (class 2620 OID 16744)
-- Name: inscripcion trigger_check_competencia_estado; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_check_competencia_estado BEFORE INSERT ON public.inscripcion FOR EACH ROW EXECUTE FUNCTION public.check_competencia_estado_inscripcion();


--
-- TOC entry 4911 (class 2620 OID 16752)
-- Name: competencia trigger_check_competencia_inscripciones; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_check_competencia_inscripciones BEFORE DELETE ON public.competencia FOR EACH ROW EXECUTE FUNCTION public.check_competencia_inscripciones();


--
-- TOC entry 4910 (class 2620 OID 16750)
-- Name: pais trigger_check_pais_dependencias; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_check_pais_dependencias BEFORE DELETE ON public.pais FOR EACH ROW EXECUTE FUNCTION public.check_pais_dependencias();


--
-- TOC entry 4913 (class 2620 OID 17075)
-- Name: inscripcion trigger_update_esta_completa; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_update_esta_completa BEFORE INSERT OR UPDATE OF fecha_fin_real ON public.inscripcion FOR EACH ROW EXECUTE FUNCTION public.update_esta_completa();


--
-- TOC entry 4914 (class 2620 OID 17168)
-- Name: inscripcion trigger_validar_fecha_fin_inscripcion; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_validar_fecha_fin_inscripcion BEFORE INSERT OR UPDATE OF fecha_fin_real ON public.inscripcion FOR EACH ROW EXECUTE FUNCTION public.validar_fecha_fin_inscripcion();


--
-- TOC entry 4915 (class 2620 OID 17170)
-- Name: inscripcion trigger_validar_fechas_inscripcion; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_validar_fechas_inscripcion BEFORE INSERT OR UPDATE OF fecha_fin_real ON public.inscripcion FOR EACH ROW EXECUTE FUNCTION public.validar_fechas_inscripcion();


--
-- TOC entry 4916 (class 2620 OID 17166)
-- Name: inscripcion trigger_validar_inscripcion_estado; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trigger_validar_inscripcion_estado BEFORE INSERT ON public.inscripcion FOR EACH ROW EXECUTE FUNCTION public.validar_inscripcion_estado();


--
-- TOC entry 4903 (class 2606 OID 17120)
-- Name: atleta atleta_id_pais_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.atleta
    ADD CONSTRAINT atleta_id_pais_fkey FOREIGN KEY (id_pais) REFERENCES public.pais(id_pais);


--
-- TOC entry 4901 (class 2606 OID 17079)
-- Name: ciudad ciudad_id_pais_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.ciudad
    ADD CONSTRAINT ciudad_id_pais_fkey FOREIGN KEY (id_pais) REFERENCES public.pais(id_pais);


--
-- TOC entry 4904 (class 2606 OID 16990)
-- Name: competencia competencia_id_sede_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.competencia
    ADD CONSTRAINT competencia_id_sede_fkey FOREIGN KEY (id_sede) REFERENCES public.sede(id_sede);


--
-- TOC entry 4905 (class 2606 OID 17005)
-- Name: inscripcion inscripcion_ci_entren_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.inscripcion
    ADD CONSTRAINT inscripcion_ci_entren_fkey FOREIGN KEY (ci_entren) REFERENCES public.entrenador(ci_entren);


--
-- TOC entry 4906 (class 2606 OID 17097)
-- Name: inscripcion inscripcion_id_atleta_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.inscripcion
    ADD CONSTRAINT inscripcion_id_atleta_fkey FOREIGN KEY (id_atleta) REFERENCES public.atleta(id_atleta) ON DELETE CASCADE;


--
-- TOC entry 4907 (class 2606 OID 17000)
-- Name: inscripcion inscripcion_id_comp_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.inscripcion
    ADD CONSTRAINT inscripcion_id_comp_fkey FOREIGN KEY (id_comp) REFERENCES public.competencia(id_comp) ON DELETE CASCADE;


--
-- TOC entry 4908 (class 2606 OID 17057)
-- Name: marca marca_id_atleta_id_comp_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.marca
    ADD CONSTRAINT marca_id_atleta_id_comp_fkey FOREIGN KEY (id_atleta, id_comp) REFERENCES public.inscripcion(id_atleta, id_comp) ON DELETE CASCADE;


--
-- TOC entry 4909 (class 2606 OID 17158)
-- Name: marca marca_tipo_prueba_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.marca
    ADD CONSTRAINT marca_tipo_prueba_fkey FOREIGN KEY (id_tipo_prueba) REFERENCES public.tipo_prueba(id_tipo_prueba);


--
-- TOC entry 4902 (class 2606 OID 16980)
-- Name: sede sede_id_ciudad_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sede
    ADD CONSTRAINT sede_id_ciudad_fkey FOREIGN KEY (id_ciudad) REFERENCES public.ciudad(id_ciudad);


-- Completed on 2026-11-21 22:46:18

--
-- PostgreSQL database dump complete
--

\unrestrict 0RoVm0ial9Q9Kup9WUivYLFcM4rVhOZC0gFpZPCmD6VIfDbfHeB88gEuOhmKGXx

