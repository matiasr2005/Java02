package com.estudio.nexus.infraestructura;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionBD {
    private static final String URL = System.getenv().getOrDefault(
            "NEXUS_DB_URL", "jdbc:postgresql://localhost:5432/nexus_db");
    private static final String USUARIO = System.getenv().getOrDefault(
            "NEXUS_DB_USER", "postgres");
    private static final String CONTRASENA = System.getenv().getOrDefault(
            "NEXUS_DB_PASS", "2005");

    private ConexionBD() {
    }

    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CONTRASENA);
    }
}
