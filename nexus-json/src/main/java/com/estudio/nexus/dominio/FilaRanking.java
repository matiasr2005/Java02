package com.estudio.nexus.dominio;

public class FilaRanking {
    private int posicion;
    private int idEquipo;
    private String nombreEquipo;
    private int puntos;
    private int victorias;
    private int derrotas;

    public FilaRanking(int posicion, int idEquipo, String nombreEquipo,
                       int puntos, int victorias, int derrotas) {
        this.posicion = posicion;
        this.idEquipo = idEquipo;
        this.nombreEquipo = nombreEquipo;
        this.puntos = puntos;
        this.victorias = victorias;
        this.derrotas = derrotas;
    }

    public int getPosicion() {
        return posicion;
    }

    public int getIdEquipo() {
        return idEquipo;
    }

    public String getNombreEquipo() {
        return nombreEquipo;
    }

    public int getPuntos() {
        return puntos;
    }

    public int getVictorias() {
        return victorias;
    }

    public int getDerrotas() {
        return derrotas;
    }

    @Override
    public String toString() {
        return String.format("#%d | %-20s | Pts: %3d | W: %2d | L: %2d",
                posicion, nombreEquipo, puntos, victorias, derrotas);
    }
}