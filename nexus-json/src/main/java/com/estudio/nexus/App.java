package com.estudio.nexus;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.estudio.nexus.aplicacion.ServicioTorneo;
import com.estudio.nexus.dominio.FilaRanking;
import com.estudio.nexus.dominio.Partida;
import com.estudio.nexus.infraestructura.ConexionBD;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class App {
    private static final int PUERTO = 8080;
    private static final Path CARPETA_FRONTEND = Paths.get("..", "frontend").normalize();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PUERTO), 0);
        ServicioTorneo servicio = new ServicioTorneo();

        server.createContext("/api/estado", exchange -> manejarEstado(exchange));
        server.createContext("/api/torneos", exchange -> manejarTorneos(exchange));
        server.createContext("/api/equipos", exchange -> manejarEquipos(exchange));
        server.createContext("/api/partidas", exchange -> manejarPartidas(exchange, servicio));
        server.createContext("/api/ranking", exchange -> manejarRanking(exchange, servicio));
        server.createContext("/api/login", exchange -> manejarLogin(exchange));
        server.createContext("/api/jugadores", exchange -> manejarJugadores(exchange));
        server.createContext("/api/inscripciones", exchange -> manejarInscripciones(exchange));
        server.createContext("/api/patrocinadores", exchange -> manejarPatrocinadores(exchange));
        server.createContext("/api/premios", exchange -> manejarPremios(exchange));
        server.createContext("/api/perfil", exchange -> manejarPerfil(exchange));
        server.createContext("/", exchange -> manejarEstaticos(exchange));

        server.setExecutor(null);
        server.start();
        System.out.println("Servidor NEXUS activo en http://localhost:" + PUERTO);
        System.out.println("Sirviendo frontend desde: " + CARPETA_FRONTEND.toAbsolutePath());
    }

    private static void manejarEstado(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }
        try (Connection conn = ConexionBD.obtenerConexion()) {
            int torneos = contarFilas(conn, "torneo");
            int equipos = contarFilas(conn, "equipo");
            int partidas = contarFilas(conn, "partida");
            String json = String.format(
                    Locale.ROOT,
                    "{\"ok\":true,\"bd\":\"nexus_db\",\"torneos\":%d,\"equipos\":%d,\"partidas\":%d}",
                    torneos, equipos, partidas);
            responderJson(exchange, 200, json);
        } catch (SQLException e) {
            responderJson(exchange, 500, "{\"ok\":false,\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
        }
    }

    private static void manejarTorneos(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(metodo)) {
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT id_torneo, nombre, videojuego, modalidad, max_participantes, premio, estado " +
                         "FROM torneo ORDER BY id_torneo")) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    int id = rs.getInt("id_torneo");
                    List<Integer> inscritos = obtenerInscritosTorneo(conn, id);
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id\":%d,\"nombre\":\"%s\",\"videojuego\":\"%s\",\"modalidad\":\"%s\"," +
                            "\"maxParticipantes\":%d,\"premio\":%.2f,\"estado\":\"%s\",\"inscritos\":%s}",
                            id,
                            escaparJson(rs.getString("nombre")),
                            escaparJson(rs.getString("videojuego")),
                            escaparJson(rs.getString("modalidad")),
                            rs.getInt("max_participantes"),
                            rs.getDouble("premio"),
                            escaparJson(rs.getString("estado")),
                            listaEnterosJson(inscritos)));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para crear torneos\"}");
                return;
            }
            String body = leerBody(exchange);
            String nombre = extraerJsonString(body, "nombre").trim();
            String videojuego = extraerJsonString(body, "videojuego").trim();
            String modalidad = extraerJsonString(body, "modalidad").trim();
            int maxPart = extraerJsonInt(body, "maxParticipantes", 8);
            double premio = extraerJsonDouble(body, "premio", 0.0);
            String estado = extraerJsonString(body, "estado").trim();
            if (estado.isBlank()) estado = "INSCRIPCIONES";

            if (nombre.isBlank() || videojuego.isBlank() || modalidad.isBlank()) {
                responderJson(exchange, 400, "{\"error\":\"Nombre, videojuego y modalidad son obligatorios\"}");
                return;
            }
            if (premio < 0) {
                responderJson(exchange, 400, "{\"error\":\"El premio no puede ser negativo\"}");
                return;
            }

            String sql = "INSERT INTO torneo (nombre, videojuego, descripcion, fecha_inicio, fecha_fin, modalidad, max_participantes, premio, estado) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id_torneo";
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setString(2, videojuego);
                ps.setString(3, "Torneo creado desde NEXUS");
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusDays(1)));
                ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now().plusDays(5)));
                ps.setString(6, modalidad);
                ps.setInt(7, Math.max(2, maxPart));
                ps.setDouble(8, premio);
                ps.setString(9, estado);
                try (ResultSet rs = ps.executeQuery()) {
                    int nuevoId = rs.next() ? rs.getInt("id_torneo") : 0;
                    responderJson(exchange, 201, "{\"id\":" + nuevoId + ",\"ok\":true}");
                }
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("DELETE".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para eliminar torneos\"}");
                return;
            }
            Integer id = extraerIdRuta(exchange, "/api/torneos/");
            if (id == null) {
                responderJson(exchange, 400, "{\"error\":\"ID de torneo inválido\"}");
                return;
            }
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM torneo WHERE id_torneo = ?")) {
                ps.setInt(1, id);
                int filas = ps.executeUpdate();
                if (filas == 0) {
                    responderJson(exchange, 404, "{\"error\":\"Torneo no encontrado\"}");
                    return;
                }
                responderJson(exchange, 200, "{\"ok\":true,\"eliminado\":" + id + "}");
            } catch (SQLException e) {
                responderJson(exchange, 409, "{\"error\":\"No se puede eliminar el torneo (tiene registros relacionados)\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarEquipos(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(metodo)) {
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT id_equipo, nombre_equipo, descripcion, estado FROM equipo ORDER BY id_equipo")) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id\":%d,\"nombre\":\"%s\",\"capitan\":\"capitan_eq\",\"integrantes\":[\"roster_1\"]," +
                            "\"descripcion\":\"%s\",\"estado\":\"%s\"}",
                            rs.getInt("id_equipo"),
                            escaparJson(rs.getString("nombre_equipo")),
                            escaparJson(rs.getString("descripcion")),
                            escaparJson(rs.getString("estado"))));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR", "JUGADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para crear equipos\"}");
                return;
            }
            String body = leerBody(exchange);
            String nombre = extraerJsonString(body, "nombre").trim();
            String descripcion = extraerJsonString(body, "descripcion").trim();
            int idCapitan = extraerJsonInt(body, "idCapitan", -1);

            if (nombre.isBlank()) {
                responderJson(exchange, 400, "{\"error\":\"El nombre del equipo es obligatorio\"}");
                return;
            }

            String sqlConId = "INSERT INTO equipo (nombre_equipo, descripcion, id_capitan, estado) " +
                              "VALUES (?, ?, ?, 'ACTIVO') RETURNING id_equipo";
            String sqlAutoCapitan = "INSERT INTO equipo (nombre_equipo, descripcion, id_capitan, estado) " +
                                  "VALUES (?, ?, (SELECT id_usuario FROM usuario ORDER BY id_usuario LIMIT 1), 'ACTIVO') " +
                                  "RETURNING id_equipo";

            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = idCapitan > 0
                         ? conn.prepareStatement(sqlConId)
                         : conn.prepareStatement(sqlAutoCapitan)) {
                ps.setString(1, nombre);
                ps.setString(2, descripcion);
                if (idCapitan > 0) {
                    ps.setInt(3, idCapitan);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    int nuevoId = rs.next() ? rs.getInt("id_equipo") : 0;
                    responderJson(exchange, 201, "{\"id\":" + nuevoId + ",\"ok\":true}");
                }
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("DELETE".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para eliminar equipos\"}");
                return;
            }
            Integer id = extraerIdRuta(exchange, "/api/equipos/");
            if (id == null) {
                responderJson(exchange, 400, "{\"error\":\"ID de equipo inválido\"}");
                return;
            }
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM equipo WHERE id_equipo = ?")) {
                ps.setInt(1, id);
                int filas = ps.executeUpdate();
                if (filas == 0) {
                    responderJson(exchange, 404, "{\"error\":\"Equipo no encontrado\"}");
                    return;
                }
                responderJson(exchange, 200, "{\"ok\":true,\"eliminado\":" + id + "}");
            } catch (SQLException e) {
                responderJson(exchange, 409, "{\"error\":\"No se puede eliminar el equipo (tiene partidas o inscripciones)\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarPartidas(HttpExchange exchange, ServicioTorneo servicio) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(metodo)) {
            String sql = "SELECT p.id_partida, p.id_torneo, p.ronda, p.equipo_local, p.equipo_visitante, " +
                         "p.marcador_local, p.marcador_visitante, p.estado, COALESCE(r.puntos_obtenidos, 3) AS pts " +
                         "FROM partida p LEFT JOIN resultado r ON r.id_partida = p.id_partida ORDER BY p.id_partida";
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id\":%d,\"idTorneo\":%d,\"ronda\":\"%s\",\"equipoLocal\":%d,\"equipoVisitante\":%d," +
                            "\"marcadorLocal\":%d,\"marcadorVisitante\":%d,\"estado\":\"%s\",\"puntosGanador\":%d}",
                            rs.getInt("id_partida"),
                            rs.getInt("id_torneo"),
                            escaparJson(rs.getString("ronda")),
                            rs.getInt("equipo_local"),
                            rs.getInt("equipo_visitante"),
                            rs.getInt("marcador_local"),
                            rs.getInt("marcador_visitante"),
                            escaparJson(rs.getString("estado")),
                            rs.getInt("pts")));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para programar partidas\"}");
                return;
            }
            String body = leerBody(exchange);
            int idTorneo = extraerJsonInt(body, "idTorneo", 1);
            int local = extraerJsonInt(body, "equipoLocal", 1);
            int visitante = extraerJsonInt(body, "equipoVisitante", 2);
            String ronda = extraerJsonString(body, "ronda");
            if (ronda.isBlank()) ronda = "Ronda 1";

            String sql = "INSERT INTO partida (id_torneo, equipo_local, equipo_visitante, fecha_partida, ronda, marcador_local, marcador_visitante, estado) " +
                         "VALUES (?, ?, ?, ?, ?, 0, 0, 'PROGRAMADA') RETURNING id_partida";
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idTorneo);
                ps.setInt(2, local);
                ps.setInt(3, visitante);
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusHours(2)));
                ps.setString(5, ronda);
                try (ResultSet rs = ps.executeQuery()) {
                    int nuevoId = rs.next() ? rs.getInt("id_partida") : 0;
                    responderJson(exchange, 201, "{\"id\":" + nuevoId + ",\"ok\":true}");
                }
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("PUT".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para registrar resultados\"}");
                return;
            }
            String body = leerBody(exchange);
            int idPartida = extraerJsonInt(body, "idPartida", 0);
            int ml = extraerJsonInt(body, "marcadorLocal", 0);
            int mv = extraerJsonInt(body, "marcadorVisitante", 0);
            int pts = extraerJsonInt(body, "puntosGanador", 3);

            if (ml == mv) {
                responderJson(exchange, 400, "{\"error\":\"No se permiten empates para determinar ganador.\"}");
                return;
            }

            try (Connection conn = ConexionBD.obtenerConexion()) {
                Partida partida = buscarPartida(conn, idPartida);
                if (partida == null) {
                    responderJson(exchange, 404, "{\"error\":\"Partida no encontrada.\"}");
                    return;
                }
                servicio.registrarMarcadorYResultado(partida, ml, mv, pts, "Registrado desde NEXUS Web", conn);
                responderJson(exchange, 200, "{\"ok\":true}");
            } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarRanking(HttpExchange exchange, ServicioTorneo servicio) throws IOException {
        if (manejarPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }
        int idTorneo = 1;
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null && query.contains("idTorneo=")) {
            for (String param : query.split("&")) {
                if (param.startsWith("idTorneo=")) {
                    try {
                        idTorneo = Integer.parseInt(param.substring("idTorneo=".length()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        try (Connection conn = ConexionBD.obtenerConexion()) {
            List<FilaRanking> filas = servicio.consultarRankingTorneo(idTorneo, conn);
            List<String> jsonFilas = new ArrayList<>();
            for (FilaRanking f : filas) {
                jsonFilas.add(String.format(
                        Locale.ROOT,
                        "{\"posicion\":%d,\"idEquipo\":%d,\"nombreEquipo\":\"%s\",\"puntos\":%d,\"victorias\":%d,\"derrotas\":%d}",
                        f.getPosicion(), f.getIdEquipo(), escaparJson(f.getNombreEquipo()),
                        f.getPuntos(), f.getVictorias(), f.getDerrotas()));
            }
            responderJson(exchange, 200, "[" + String.join(",", jsonFilas) + "]");
        } catch (SQLException e) {
            responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
        }
    }

    private static void manejarLogin(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }

        String body = leerBody(exchange);
        String identificador = extraerJsonString(body, "usuario");
        if (identificador.isBlank()) identificador = extraerJsonString(body, "correo");
        String clave = extraerJsonString(body, "password");
        if (clave.isBlank()) clave = extraerJsonString(body, "contrasena");

        if (identificador.isBlank()) {
            responderJson(exchange, 400, "{\"ok\":false,\"error\":\"Debe indicar usuario o correo\"}");
            return;
        }

        String sql = "SELECT id_usuario, nombre, apellido, correo, nombre_usuario, rol, estado, \"contraseña\" " +
                     "FROM usuario WHERE LOWER(nombre_usuario) = LOWER(?) OR LOWER(correo) = LOWER(?) LIMIT 1";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, identificador.trim());
            ps.setString(2, identificador.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    responderJson(exchange, 401, "{\"ok\":false,\"error\":\"Usuario no encontrado\"}");
                    return;
                }
                String estado = rs.getString("estado");
                if (!"ACTIVO".equalsIgnoreCase(estado)) {
                    responderJson(exchange, 403, "{\"ok\":false,\"error\":\"Usuario no activo\"}");
                    return;
                }
                String stored = rs.getString("contraseña");
                if (!clave.isBlank() && !clave.equals(stored)) {
                    responderJson(exchange, 401, "{\"ok\":false,\"error\":\"Credenciales inválidas\"}");
                    return;
                }
                String json = String.format(
                        Locale.ROOT,
                        "{\"ok\":true,\"usuario\":{\"id_usuario\":%d,\"nombre\":\"%s\",\"apellido\":\"%s\"," +
                        "\"correo\":\"%s\",\"nombre_usuario\":\"%s\",\"rol\":\"%s\",\"estado\":\"%s\"}}",
                        rs.getInt("id_usuario"),
                        escaparJson(rs.getString("nombre")),
                        escaparJson(rs.getString("apellido")),
                        escaparJson(rs.getString("correo")),
                        escaparJson(rs.getString("nombre_usuario")),
                        escaparJson(rs.getString("rol")),
                        escaparJson(estado));
                responderJson(exchange, 200, json);
            }
        } catch (SQLException e) {
            responderJson(exchange, 500, "{\"ok\":false,\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
        }
    }

    private static void manejarJugadores(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);

        if ("GET".equals(metodo)) {
            String sql = "SELECT ei.id_equipo, e.nombre_equipo, u.id_usuario, u.nombre, u.apellido, " +
                         "u.nombre_usuario, u.correo, ei.rol_equipo, ei.fecha_ingreso " +
                         "FROM equipo_integrantes ei " +
                         "JOIN equipo e ON e.id_equipo = ei.id_equipo " +
                         "JOIN usuario u ON u.id_usuario = ei.id_usuario " +
                         "ORDER BY e.nombre_equipo, u.nombre";
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    Date fecha = rs.getDate("fecha_ingreso");
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id_equipo\":%d,\"nombre_equipo\":\"%s\",\"id_usuario\":%d,\"nombre\":\"%s\"," +
                            "\"apellido\":\"%s\",\"nombre_usuario\":\"%s\",\"correo\":\"%s\"," +
                            "\"rol_equipo\":\"%s\",\"fecha_ingreso\":\"%s\"}",
                            rs.getInt("id_equipo"),
                            escaparJson(rs.getString("nombre_equipo")),
                            rs.getInt("id_usuario"),
                            escaparJson(rs.getString("nombre")),
                            escaparJson(rs.getString("apellido")),
                            escaparJson(rs.getString("nombre_usuario")),
                            escaparJson(rs.getString("correo")),
                            escaparJson(rs.getString("rol_equipo")),
                            fecha != null ? fecha.toString() : ""));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR", "JUGADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para registrar jugadores\"}");
                return;
            }
            String body = leerBody(exchange);
            int idEquipo = extraerJsonInt(body, "id_equipo", -1);
            int idUsuario = extraerJsonInt(body, "id_usuario", -1);
            String rolEquipo = extraerJsonString(body, "rol_equipo");
            if (rolEquipo.isBlank()) rolEquipo = "TITULAR";

            try (Connection conn = ConexionBD.obtenerConexion()) {
                if (idUsuario <= 0) {
                    String nombre = extraerJsonString(body, "nombre");
                    String apellido = extraerJsonString(body, "apellido");
                    String correo = extraerJsonString(body, "correo");
                    String nombreUsuario = extraerJsonString(body, "nombre_usuario");
                    if (nombre.isBlank() || correo.isBlank() || nombreUsuario.isBlank()) {
                        responderJson(exchange, 400, "{\"error\":\"Faltan datos del jugador o id_usuario\"}");
                        return;
                    }
                    String insertUser = "INSERT INTO usuario (nombre, apellido, correo, \"contraseña\", nombre_usuario, rol, estado) " +
                                        "VALUES (?, ?, ?, '2005', ?, 'JUGADOR', 'ACTIVO') RETURNING id_usuario";
                    try (PreparedStatement psU = conn.prepareStatement(insertUser)) {
                        psU.setString(1, nombre.trim());
                        psU.setString(2, apellido.isBlank() ? "Jugador" : apellido.trim());
                        psU.setString(3, correo.trim());
                        psU.setString(4, nombreUsuario.trim());
                        try (ResultSet rsU = psU.executeQuery()) {
                            rsU.next();
                            idUsuario = rsU.getInt(1);
                        }
                    }
                }
                if (idEquipo <= 0) {
                    responderJson(exchange, 400, "{\"error\":\"id_equipo es obligatorio\"}");
                    return;
                }
                String insertMiembro = "INSERT INTO equipo_integrantes (id_equipo, id_usuario, rol_equipo) " +
                                       "VALUES (?, ?, ?) ON CONFLICT (id_equipo, id_usuario) " +
                                       "DO UPDATE SET rol_equipo = EXCLUDED.rol_equipo";
                try (PreparedStatement psM = conn.prepareStatement(insertMiembro)) {
                    psM.setInt(1, idEquipo);
                    psM.setInt(2, idUsuario);
                    psM.setString(3, rolEquipo.trim().toUpperCase(Locale.ROOT));
                    psM.executeUpdate();
                }
                responderJson(exchange, 201, String.format(Locale.ROOT,
                        "{\"ok\":true,\"id_equipo\":%d,\"id_usuario\":%d,\"rol_equipo\":\"%s\"}",
                        idEquipo, idUsuario, escaparJson(rolEquipo.toUpperCase(Locale.ROOT))));
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarInscripciones(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);

        if ("GET".equals(metodo)) {
            String sql = "SELECT te.id_torneo, t.nombre AS torneo, te.id_equipo, e.nombre_equipo, " +
                         "te.estado_inscripcion, te.fecha_inscripcion " +
                         "FROM torneo_equipos te " +
                         "JOIN torneo t ON t.id_torneo = te.id_torneo " +
                         "JOIN equipo e ON e.id_equipo = te.id_equipo " +
                         "ORDER BY te.fecha_inscripcion DESC";
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("fecha_inscripcion");
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id_torneo\":%d,\"torneo\":\"%s\",\"id_equipo\":%d,\"nombre_equipo\":\"%s\"," +
                            "\"estado_inscripcion\":\"%s\",\"fecha_inscripcion\":\"%s\"}",
                            rs.getInt("id_torneo"),
                            escaparJson(rs.getString("torneo")),
                            rs.getInt("id_equipo"),
                            escaparJson(rs.getString("nombre_equipo")),
                            escaparJson(rs.getString("estado_inscripcion")),
                            ts != null ? ts.toString() : ""));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR", "JUGADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para inscribir equipos\"}");
                return;
            }
            String body = leerBody(exchange);
            int idTorneo = extraerJsonInt(body, "id_torneo", -1);
            int idEquipo = extraerJsonInt(body, "id_equipo", -1);
            String estado = extraerJsonString(body, "estado_inscripcion");
            if (estado.isBlank()) estado = "CONFIRMADO";
            if (idTorneo <= 0 || idEquipo <= 0) {
                responderJson(exchange, 400, "{\"error\":\"id_torneo e id_equipo son obligatorios\"}");
                return;
            }

            String sql = "INSERT INTO torneo_equipos (id_torneo, id_equipo, estado_inscripcion) VALUES (?, ?, ?) " +
                         "ON CONFLICT (id_torneo, id_equipo) DO UPDATE SET estado_inscripcion = EXCLUDED.estado_inscripcion";
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idTorneo);
                ps.setInt(2, idEquipo);
                ps.setString(3, estado.trim().toUpperCase(Locale.ROOT));
                ps.executeUpdate();
                responderJson(exchange, 201, "{\"ok\":true,\"mensaje\":\"Equipo inscrito correctamente\"}");
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarPatrocinadores(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);

        if ("GET".equals(metodo)) {
            String sql = "SELECT id_patrocinador, nombre, tier, aporte_usd, sitio_web, activo " +
                         "FROM patrocinador ORDER BY aporte_usd DESC, id_patrocinador";
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    String web = rs.getString("sitio_web");
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id_patrocinador\":%d,\"nombre\":\"%s\",\"tier\":\"%s\",\"aporte_usd\":%.2f," +
                            "\"sitio_web\":\"%s\",\"activo\":%s}",
                            rs.getInt("id_patrocinador"),
                            escaparJson(rs.getString("nombre")),
                            escaparJson(rs.getString("tier")),
                            rs.getDouble("aporte_usd"),
                            escaparJson(web == null ? "" : web),
                            rs.getBoolean("activo")));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR", "PATROCINADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para gestionar patrocinadores\"}");
                return;
            }
            String body = leerBody(exchange);
            String nombre = extraerJsonString(body, "nombre").trim();
            String tier = extraerJsonString(body, "tier").trim();
            double aporte = extraerJsonDouble(body, "aporte_usd", 0.0);
            String web = extraerJsonString(body, "sitio_web").trim();
            if (nombre.isBlank()) {
                responderJson(exchange, 400, "{\"error\":\"El nombre del patrocinador es obligatorio\"}");
                return;
            }
            if (aporte < 0) {
                responderJson(exchange, 400, "{\"error\":\"El aporte no puede ser negativo\"}");
                return;
            }
            String sql = "INSERT INTO patrocinador (nombre, tier, aporte_usd, sitio_web, activo) " +
                         "VALUES (?, ?, ?, ?, TRUE) " +
                         "ON CONFLICT (nombre) DO UPDATE SET tier = EXCLUDED.tier, " +
                         "aporte_usd = EXCLUDED.aporte_usd, sitio_web = EXCLUDED.sitio_web " +
                         "RETURNING id_patrocinador";
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setString(2, tier.isBlank() ? "SILVER" : tier.toUpperCase(Locale.ROOT));
                ps.setDouble(3, aporte);
                ps.setString(4, web);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    responderJson(exchange, 201, "{\"ok\":true,\"id_patrocinador\":" + rs.getInt(1) + "}");
                }
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("DELETE".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para eliminar patrocinadores\"}");
                return;
            }
            Integer id = extraerIdRuta(exchange, "/api/patrocinadores/");
            if (id == null) {
                responderJson(exchange, 400, "{\"error\":\"ID de patrocinador inválido\"}");
                return;
            }
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM patrocinador WHERE id_patrocinador = ?")) {
                ps.setInt(1, id);
                int filas = ps.executeUpdate();
                if (filas == 0) {
                    responderJson(exchange, 404, "{\"error\":\"Patrocinador no encontrado\"}");
                    return;
                }
                responderJson(exchange, 200, "{\"ok\":true,\"eliminado\":" + id + "}");
            } catch (SQLException e) {
                responderJson(exchange, 409, "{\"error\":\"No se puede eliminar el patrocinador\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarPremios(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);

        if ("GET".equals(metodo)) {
            String sql = "SELECT pr.id_premio, pr.id_torneo, t.nombre AS torneo, pr.id_patrocinador, " +
                         "COALESCE(pa.nombre, 'Organización NEXUS') AS patrocinador, " +
                         "pr.puesto, pr.descripcion, pr.monto_usd " +
                         "FROM premio pr " +
                         "JOIN torneo t ON t.id_torneo = pr.id_torneo " +
                         "LEFT JOIN patrocinador pa ON pa.id_patrocinador = pr.id_patrocinador " +
                         "ORDER BY pr.id_torneo, pr.id_premio";
            try (Connection conn = ConexionBD.obtenerConexion();
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<String> items = new ArrayList<>();
                while (rs.next()) {
                    int idPat = rs.getInt("id_patrocinador");
                    String idPatJson = rs.wasNull() ? "null" : Integer.toString(idPat);
                    items.add(String.format(
                            Locale.ROOT,
                            "{\"id_premio\":%d,\"id_torneo\":%d,\"torneo\":\"%s\",\"id_patrocinador\":%s," +
                            "\"patrocinador\":\"%s\",\"puesto\":\"%s\",\"descripcion\":\"%s\",\"monto_usd\":%.2f}",
                            rs.getInt("id_premio"),
                            rs.getInt("id_torneo"),
                            escaparJson(rs.getString("torneo")),
                            idPatJson,
                            escaparJson(rs.getString("patrocinador")),
                            escaparJson(rs.getString("puesto")),
                            escaparJson(rs.getString("descripcion")),
                            rs.getDouble("monto_usd")));
                }
                responderJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (SQLException e) {
                responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equals(metodo)) {
            if (!rolPermitido(exchange, "ADMINISTRADOR", "ORGANIZADOR", "PATROCINADOR")) {
                responderJson(exchange, 403, "{\"error\":\"Rol sin permiso para crear premios\"}");
                return;
            }
            String body = leerBody(exchange);
            int idTorneo = extraerJsonInt(body, "id_torneo", -1);
            int idPatrocinador = extraerJsonInt(body, "id_patrocinador", -1);
            String puesto = extraerJsonString(body, "puesto");
            String descripcion = extraerJsonString(body, "descripcion");
            double monto = extraerJsonDouble(body, "monto_usd", 0.0);
            if (idTorneo <= 0 || puesto.isBlank() || descripcion.isBlank()) {
                responderJson(exchange, 400, "{\"error\":\"id_torneo, puesto y descripcion son obligatorios\"}");
                return;
            }
            String sql = "INSERT INTO premio (id_torneo, id_patrocinador, puesto, descripcion, monto_usd) " +
                         "VALUES (?, ?, ?, ?, ?) RETURNING id_premio";
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idTorneo);
                if (idPatrocinador > 0) ps.setInt(2, idPatrocinador); else ps.setNull(2, Types.INTEGER);
                ps.setString(3, puesto.trim());
                ps.setString(4, descripcion.trim());
                ps.setDouble(5, Math.max(0.0, monto));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    responderJson(exchange, 201, "{\"ok\":true,\"id_premio\":" + rs.getInt(1) + "}");
                }
            } catch (SQLException e) {
                responderJson(exchange, 400, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
            }
            return;
        }

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarPerfil(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
            return;
        }
        String query = exchange.getRequestURI().getRawQuery();
        int idUsuario = 1;
        if (query != null && query.contains("id_usuario=")) {
            Matcher m = Pattern.compile("id_usuario=(\\d+)").matcher(query);
            if (m.find()) {
                try {
                    idUsuario = Integer.parseInt(m.group(1));
                } catch (NumberFormatException ignored) { }
            }
        }

        String sqlUsuario = "SELECT id_usuario, nombre, apellido, correo, nombre_usuario, rol, estado " +
                          "FROM usuario WHERE id_usuario = ?";
        String sqlEquipos = "SELECT e.id_equipo, e.nombre_equipo, ei.rol_equipo " +
                          "FROM equipo_integrantes ei JOIN equipo e ON e.id_equipo = ei.id_equipo " +
                          "WHERE ei.id_usuario = ?";
        String sqlVictorias = "SELECT COUNT(*) FROM resultado r " +
                            "JOIN equipo_integrantes ei ON ei.id_equipo = r.equipo_ganador " +
                            "WHERE ei.id_usuario = ?";

        try (Connection conn = ConexionBD.obtenerConexion()) {
            String uJson = "{}";
            try (PreparedStatement ps = conn.prepareStatement(sqlUsuario)) {
                ps.setInt(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        uJson = String.format(Locale.ROOT,
                                "{\"id_usuario\":%d,\"nombre\":\"%s\",\"apellido\":\"%s\",\"correo\":\"%s\"," +
                                "\"nombre_usuario\":\"%s\",\"rol\":\"%s\",\"estado\":\"%s\"}",
                                rs.getInt("id_usuario"), escaparJson(rs.getString("nombre")),
                                escaparJson(rs.getString("apellido")), escaparJson(rs.getString("correo")),
                                escaparJson(rs.getString("nombre_usuario")), escaparJson(rs.getString("rol")),
                                escaparJson(rs.getString("estado")));
                    }
                }
            }
            List<String> eqs = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlEquipos)) {
                ps.setInt(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        eqs.add(String.format(Locale.ROOT,
                                "{\"id_equipo\":%d,\"nombre_equipo\":\"%s\",\"rol_equipo\":\"%s\"}",
                                rs.getInt("id_equipo"), escaparJson(rs.getString("nombre_equipo")),
                                escaparJson(rs.getString("rol_equipo"))));
                    }
                }
            }
            int victorias = 0;
            try (PreparedStatement ps = conn.prepareStatement(sqlVictorias)) {
                ps.setInt(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) victorias = rs.getInt(1);
                }
            }
            responderJson(exchange, 200, String.format(Locale.ROOT,
                    "{\"usuario\":%s,\"equipos\":[%s],\"estadisticas\":{\"victorias_equipo\":%d,\"equipos_activos\":%d}}",
                    uJson, String.join(",", eqs), victorias, eqs.size()));
        } catch (SQLException e) {
            responderJson(exchange, 500, "{\"error\":\"" + escaparJson(e.getMessage()) + "\"}");
        }
    }

    private static Integer extraerIdRuta(HttpExchange exchange, String prefijo) {
        String path = exchange.getRequestURI().getPath();
        if (path == null || !path.startsWith(prefijo)) return null;
        String resto = path.substring(prefijo.length());
        if (resto.isBlank() || resto.contains("/")) return null;
        try {
            int id = Integer.parseInt(resto);
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Partida buscarPartida(Connection conn, int idPartida) throws SQLException {
        String sql = "SELECT id_partida, id_torneo, equipo_local, equipo_visitante, fecha_partida, ronda, " +
                     "marcador_local, marcador_visitante, estado FROM partida WHERE id_partida = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPartida);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp("fecha_partida");
                    LocalDateTime fecha = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                    return new Partida(
                            rs.getInt("id_partida"),
                            rs.getInt("id_torneo"),
                            rs.getInt("equipo_local"),
                            rs.getInt("equipo_visitante"),
                            fecha,
                            rs.getString("ronda"),
                            rs.getInt("marcador_local"),
                            rs.getInt("marcador_visitante"),
                            rs.getString("estado"));
                }
            }
        }
        return null;
    }

    private static List<Integer> obtenerInscritosTorneo(Connection conn, int idTorneo) throws SQLException {
        List<Integer> lista = new ArrayList<>();
        String sql = "SELECT id_equipo FROM torneo_equipos WHERE id_torneo = ? ORDER BY id_equipo";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTorneo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(rs.getInt("id_equipo"));
                }
            }
        }
        return lista;
    }

    private static int contarFilas(Connection conn, String tabla) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void manejarEstaticos(HttpExchange exchange) throws IOException {
        if (manejarPreflight(exchange)) return;
        String ruta = exchange.getRequestURI().getPath();
        if ("/".equals(ruta)) {
            ruta = "/index.html";
        }
        Path archivo = CARPETA_FRONTEND.resolve(ruta.substring(1)).normalize();
        if (!archivo.startsWith(CARPETA_FRONTEND) || !Files.exists(archivo) || Files.isDirectory(archivo)) {
            responderJson(exchange, 404, "{\"error\":\"Recurso no encontrado\"}");
            return;
        }

        String nombre = archivo.getFileName().toString();
        String contentType = "text/plain; charset=UTF-8";
        if (nombre.endsWith(".html")) contentType = "text/html; charset=UTF-8";
        else if (nombre.endsWith(".css")) contentType = "text/css; charset=UTF-8";
        else if (nombre.endsWith(".js")) contentType = "application/javascript; charset=UTF-8";

        byte[] bytes = Files.readAllBytes(archivo);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static boolean manejarPreflight(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type,X-Rol");
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return true;
        }
        return false;
    }

    private static boolean rolPermitido(HttpExchange exchange, String... permitidos) {
        String rol = exchange.getRequestHeaders().getFirst("X-Rol");
        if (rol == null || rol.isBlank()) return true;
        for (String p : permitidos) {
            if (p.equalsIgnoreCase(rol.trim())) return true;
        }
        return false;
    }

    private static void responderJson(HttpExchange exchange, int codigo, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type,X-Rol");
        exchange.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String leerBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String extraerJsonString(String json, String campo) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(campo) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static int extraerJsonInt(String json, String campo, int defecto) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(campo) + "\"\\s*:\\s*(-?[0-9]+)").matcher(json);
        if (!m.find()) return defecto;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException e) { return defecto; }
    }

    private static double extraerJsonDouble(String json, String campo, double defecto) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(campo) + "\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)").matcher(json);
        if (!m.find()) return defecto;
        try { return Double.parseDouble(m.group(1)); } catch (NumberFormatException e) { return defecto; }
    }

    private static String escaparJson(String texto) {
        if (texto == null) return "";
        return texto
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", " ")
                .replace("\n", " ")
                .replace("\t", " ");
    }

    private static String listaEnterosJson(List<Integer> nums) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < nums.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(nums.get(i));
        }
        sb.append("]");
        return sb.toString();
    }
}