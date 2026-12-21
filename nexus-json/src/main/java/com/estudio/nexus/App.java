package com.estudio.nexus;

import com.estudio.nexus.aplicacion.ServicioTorneo;
import com.estudio.nexus.dominio.*;
import com.estudio.nexus.infraestructura.ConexionBD;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        server.createContext("/", exchange -> manejarEstaticos(exchange));

        server.setExecutor(null);
        server.start();
        System.out.println("Servidor NEXUS activo en http://localhost:" + PUERTO);
        System.out.println("Sirviendo frontend desde: " + CARPETA_FRONTEND.toAbsolutePath());
    }

    private static void manejarEstado(HttpExchange exchange) throws IOException {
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
            String body = leerCuerpo(exchange);
            String nombre = extraerTexto(body, "nombre");
            String videojuego = extraerTexto(body, "videojuego");
            String modalidad = extraerTexto(body, "modalidad");
            int maxPart = extraerEntero(body, "maxParticipantes", 8);
            double premio = extraerDecimal(body, "premio", 0.0);
            String estado = extraerTexto(body, "estado");
            if (estado.isEmpty()) estado = "INSCRIPCIONES";

            String sql = "INSERT INTO torneo (nombre, videojuego, descripcion, fecha_inicio, fecha_fin, modalidad, max_participantes, premio, estado) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id_torneo";
            try (Connection conn = ConexionBD.obtenerConexion();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, nombre);
                ps.setString(2, videojuego);
                ps.setString(3, "Torneo creado desde NEXUS Web");
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().plusDays(1)));
                ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now().plusDays(5)));
                ps.setString(6, modalidad);
                ps.setInt(7, maxPart);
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

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarEquipos(HttpExchange exchange) throws IOException {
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
            String body = leerCuerpo(exchange);
            String nombre = extraerTexto(body, "nombre");
            String descripcion = extraerTexto(body, "descripcion");
            int idCapitan = extraerEntero(body, "idCapitan", -1);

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

        responderJson(exchange, 405, "{\"error\":\"Método no permitido\"}");
    }

    private static void manejarPartidas(HttpExchange exchange, ServicioTorneo servicio) throws IOException {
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
            String body = leerCuerpo(exchange);
            int idTorneo = extraerEntero(body, "idTorneo", 1);
            int local = extraerEntero(body, "equipoLocal", 1);
            int visitante = extraerEntero(body, "equipoVisitante", 2);
            String ronda = extraerTexto(body, "ronda");
            if (ronda.isEmpty()) ronda = "Ronda 1";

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
            String body = leerCuerpo(exchange);
            int idPartida = extraerEntero(body, "idPartida", 0);
            int ml = extraerEntero(body, "marcadorLocal", 0);
            int mv = extraerEntero(body, "marcadorVisitante", 0);
            int pts = extraerEntero(body, "puntosGanador", 3);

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
        String ruta = exchange.getRequestURI().getPath();
        if ("/".equals(ruta)) {
            ruta = "/index.html";
        }
        Path archivo = CARPETA_FRONTEND.resolve(ruta.substring(1)).normalize();
        if (!archivo.startsWith(CARPETA_FRONTEND) || !Files.exists(archivo) || Files.isDirectory(archivo)) {
            archivo = CARPETA_FRONTEND.resolve("index.html");
        }

        String nombre = archivo.getFileName().toString();
        String contentType = "text/plain; charset=UTF-8";
        if (nombre.endsWith(".html")) contentType = "text/html; charset=UTF-8";
        else if (nombre.endsWith(".css")) contentType = "text/css; charset=UTF-8";
        else if (nombre.endsWith(".js")) contentType = "application/javascript; charset=UTF-8";

        byte[] bytes = Files.readAllBytes(archivo);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void responderJson(HttpExchange exchange, int codigo, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String leerCuerpo(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String extraerTexto(String json, String clave) {
        Matcher m = Pattern.compile("\"" + clave + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static int extraerEntero(String json, String clave, int defecto) {
        Matcher m = Pattern.compile("\"" + clave + "\"\\s*:\\s*(-?\\d+)").matcher(json);
        return m.find() ? Integer.parseInt(m.group(1)) : defecto;
    }

    private static double extraerDecimal(String json, String clave, double defecto) {
        Matcher m = Pattern.compile("\"" + clave + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(json);
        return m.find() ? Double.parseDouble(m.group(1)) : defecto;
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