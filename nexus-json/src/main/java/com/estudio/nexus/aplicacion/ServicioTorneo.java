package com.estudio.nexus.aplicacion;

import com.estudio.nexus.dominio.*;
import com.estudio.nexus.infraestructura.ConexionBD;
import com.estudio.nexus.infraestructura.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServicioTorneo {

    public boolean inscribirEquipoEnTorneo(Torneo torneo, Equipo equipo, Connection conn) throws SQLException {
        if (torneo == null || equipo == null) {
            throw new IllegalArgumentException("Torneo y equipo son obligatorios.");
        }
        if (!"ACTIVO".equals(equipo.getEstado())) {
            throw new IllegalStateException("Solo equipos ACTIVO pueden inscribirse.");
        }
        if (torneo.getEquiposInscritos().size() >= torneo.getMaxParticipantes()) {
            throw new IllegalStateException("El torneo alcanzó el máximo de participantes.");
        }

        String sql = "INSERT INTO torneo_equipos (id_torneo, id_equipo, estado_inscripcion) " +
                     "VALUES (?, ?, 'CONFIRMADO') ON CONFLICT (id_torneo, id_equipo) DO NOTHING";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, torneo.getIdTorneo());
            ps.setInt(2, equipo.getIdEquipo());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                torneo.inscribirEquipo(equipo);
                return true;
            }
            return false;
        }
    }

    public Partida crearEnfrentamiento(Torneo torneo, int idEquipoLocal, int idEquipoVisitante,
                                       LocalDateTime fechaPartida, String ronda, Connection conn) throws SQLException {
        if (torneo == null) {
            throw new IllegalArgumentException("El torneo es obligatorio.");
        }
        if (idEquipoLocal == idEquipoVisitante) {
            throw new IllegalArgumentException("El equipo local y visitante deben ser distintos.");
        }

        String sql = "INSERT INTO partida (id_torneo, equipo_local, equipo_visitante, fecha_partida, ronda, marcador_local, marcador_visitante, estado) " +
                     "VALUES (?, ?, ?, ?, ?, 0, 0, 'PROGRAMADA') RETURNING id_partida";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, torneo.getIdTorneo());
            ps.setInt(2, idEquipoLocal);
            ps.setInt(3, idEquipoVisitante);
            ps.setTimestamp(4, Timestamp.valueOf(fechaPartida));
            ps.setString(5, ronda);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int idGenerado = rs.getInt("id_partida");
                    Partida partida = new Partida(idGenerado, torneo.getIdTorneo(), idEquipoLocal,
                            idEquipoVisitante, fechaPartida, ronda, 0, 0, "PROGRAMADA");
                    torneo.agregarPartida(partida);
                    return partida;
                }
            }
        }
        throw new SQLException("No se pudo crear la partida en la base de datos.");
    }

    public Resultado registrarMarcadorYResultado(Partida partida, int marcadorLocal, int marcadorVisitante,
                                                int puntosGanador, String observaciones, Connection conn) throws SQLException {
        if (partida == null) {
            throw new IllegalArgumentException("La partida es obligatoria.");
        }

        partida.registrarMarcador(marcadorLocal, marcadorVisitante);
        int ganador = partida.determinarEquipoGanador();
        int perdedor = (ganador == partida.getEquipoLocal())
                ? partida.getEquipoVisitante()
                : partida.getEquipoLocal();

        boolean autoCommitOriginal = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            String sqlPartida = "UPDATE partida SET marcador_local = ?, marcador_visitante = ?, estado = 'FINALIZADA' " +
                                "WHERE id_partida = ?";
            try (PreparedStatement psPartida = conn.prepareStatement(sqlPartida)) {
                psPartida.setInt(1, marcadorLocal);
                psPartida.setInt(2, marcadorVisitante);
                psPartida.setInt(3, partida.getIdPartida());
                psPartida.executeUpdate();
            }

            String sqlResultado = "INSERT INTO resultado (id_partida, equipo_ganador, equipo_perdedor, puntos_obtenidos, observaciones) " +
                                  "VALUES (?, ?, ?, ?, ?) " +
                                  "ON CONFLICT (id_partida) DO UPDATE SET " +
                                  "equipo_ganador = EXCLUDED.equipo_ganador, " +
                                  "equipo_perdedor = EXCLUDED.equipo_perdedor, " +
                                  "puntos_obtenidos = EXCLUDED.puntos_obtenidos, " +
                                  "observaciones = EXCLUDED.observaciones " +
                                  "RETURNING id_resultado, fecha_registro";

            int idResultado = 0;
            LocalDateTime fechaReg = LocalDateTime.now();
            try (PreparedStatement psRes = conn.prepareStatement(sqlResultado)) {
                psRes.setInt(1, partida.getIdPartida());
                psRes.setInt(2, ganador);
                psRes.setInt(3, perdedor);
                psRes.setInt(4, puntosGanador);
                psRes.setString(5, observaciones);

                try (ResultSet rs = psRes.executeQuery()) {
                    if (rs.next()) {
                        idResultado = rs.getInt("id_resultado");
                        Timestamp ts = rs.getTimestamp("fecha_registro");
                        if (ts != null) {
                            fechaReg = ts.toLocalDateTime();
                        }
                    }
                }
            }

            conn.commit();
            partida.setEstado("FINALIZADA");

            Resultado resultado = new Resultado(idResultado, partida.getIdPartida(), ganador,
                    perdedor, puntosGanador, observaciones, fechaReg);
            if (!resultado.validarGanador(partida)) {
                throw new IllegalStateException("Inconsistencia al validar ganador del resultado.");
            }
            return resultado;
        } catch (SQLException | RuntimeException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(autoCommitOriginal);
        }
    }

    public List<FilaRanking> consultarRankingTorneo(int idTorneo, Connection conn) throws SQLException {
        Map<Integer, int[]> acumulador = new HashMap<>(); // idEquipo -> [puntos, victorias, derrotas]
        Map<Integer, String> nombres = new HashMap<>();

        String sqlEquipos = "SELECT e.id_equipo, e.nombre_equipo " +
                            "FROM torneo_equipos te " +
                            "JOIN equipo e ON e.id_equipo = te.id_equipo " +
                            "WHERE te.id_torneo = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlEquipos)) {
            ps.setInt(1, idTorneo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idEq = rs.getInt("id_equipo");
                    nombres.put(idEq, rs.getString("nombre_equipo"));
                    acumulador.putIfAbsent(idEq, new int[]{0, 0, 0});
                }
            }
        }

        String sqlResultados = "SELECT r.equipo_ganador, r.equipo_perdedor, r.puntos_obtenidos " +
                               "FROM resultado r " +
                               "JOIN partida p ON p.id_partida = r.id_partida " +
                               "WHERE p.id_torneo = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlResultados)) {
            ps.setInt(1, idTorneo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int ganador = rs.getInt("equipo_ganador");
                    int perdedor = rs.getInt("equipo_perdedor");
                    int pts = rs.getInt("puntos_obtenidos");

                    acumulador.putIfAbsent(ganador, new int[]{0, 0, 0});
                    acumulador.putIfAbsent(perdedor, new int[]{0, 0, 0});

                    acumulador.get(ganador)[0] += pts;
                    acumulador.get(ganador)[1] += 1;
                    acumulador.get(perdedor)[2] += 1;
                }
            }
        }

        List<FilaRanking> filas = new ArrayList<>();
        for (Map.Entry<Integer, int[]> entry : acumulador.entrySet()) {
            int idEq = entry.getKey();
            int[] stats = entry.getValue();
            String nombre = nombres.getOrDefault(idEq, "Equipo #" + idEq);
            filas.add(new FilaRanking(0, idEq, nombre, stats[0], stats[1], stats[2]));
        }

        filas.sort(Comparator
                .comparingInt(FilaRanking::getPuntos).reversed()
                .thenComparingInt(FilaRanking::getVictorias).reversed()
                .thenComparingInt(FilaRanking::getDerrotas));

        List<FilaRanking> rankingOrdenado = new ArrayList<>();
        for (int i = 0; i < filas.size(); i++) {
            FilaRanking f = filas.get(i);
            rankingOrdenado.add(new FilaRanking(
                    i + 1, f.getIdEquipo(), f.getNombreEquipo(),
                    f.getPuntos(), f.getVictorias(), f.getDerrotas()));
        }
        return rankingOrdenado;
    }
}