package com.estudio.nexus.aplicacion;

import com.estudio.nexus.dominio.*;
import com.estudio.nexus.infraestructura.ConexionBD;
import com.estudio.nexus.infraestructura.ConexionBD;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class DemoPaso3 {
    public static void main(String[] args) {
        Usuario jugador1 = new Jugador(3, "Lucas", "Vega", "lucas.vega@nexus.gg",
                "hash_jug_1", "lucas_gg", LocalDateTime.now(), "ACTIVO");
        Usuario organizador = new Organizador(2, "Camila", "Ruales", "org@nexus.gg",
                "hash_org_seguro", "camila_org", LocalDateTime.now(), "ACTIVO");

        System.out.println(jugador1.obtenerNivelAcceso());
        System.out.println(organizador.obtenerNivelAcceso());

        ServicioTorneo servicio = new ServicioTorneo();
        try (Connection conn = ConexionBD.obtenerConexion()) {
            System.out.println("Conexión a PostgreSQL establecida correctamente.");
            List<FilaRanking> ranking = servicio.consultarRankingTorneo(1, conn);
            System.out.println("--- RANKING TORNEO #1 ---");
            for (FilaRanking fila : ranking) {
                System.out.println(fila);
            }
        } catch (SQLException e) {
            System.out.println("Error de BD (verifica driver PostgreSQL JDBC y credenciales): " + e.getMessage());
        }
    }
}