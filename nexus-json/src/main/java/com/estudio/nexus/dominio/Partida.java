package com.estudio.nexus.dominio;

import java.time.LocalDateTime;

public class Partida {
    private int idPartida;
    private int idTorneo;
    private int equipoLocal;
    private int equipoVisitante;
    private LocalDateTime fechaPartida;
    private String ronda;
    private int marcadorLocal;
    private int marcadorVisitante;
    private String estado;

    public Partida(int idPartida, int idTorneo, int equipoLocal, int equipoVisitante,
                   LocalDateTime fechaPartida, String ronda, int marcadorLocal,
                   int marcadorVisitante, String estado) {
        this.idPartida = idPartida;
        setIdTorneo(idTorneo);
        setEquipos(equipoLocal, equipoVisitante);
        this.fechaPartida = (fechaPartida != null) ? fechaPartida : LocalDateTime.now();
        setRonda(ronda);
        registrarMarcador(marcadorLocal, marcadorVisitante);
        setEstado(estado);
    }

    public void registrarMarcador(int marcadorLocal, int marcadorVisitante) {
        if (marcadorLocal < 0 || marcadorVisitante < 0) {
            throw new IllegalArgumentException("Los marcadores no pueden ser negativos.");
        }
        this.marcadorLocal = marcadorLocal;
        this.marcadorVisitante = marcadorVisitante;
    }

    public int determinarEquipoGanador() {
        if (marcadorLocal > marcadorVisitante) {
            return equipoLocal;
        }
        if (marcadorVisitante > marcadorLocal) {
            return equipoVisitante;
        }
        throw new IllegalStateException("La partida está empatada; no hay ganador único definido.");
    }

    public int getIdPartida() {
        return idPartida;
    }

    public void setIdPartida(int idPartida) {
        this.idPartida = idPartida;
    }

    public int getIdTorneo() {
        return idTorneo;
    }

    public final void setIdTorneo(int idTorneo) {
        if (idTorneo <= 0) {
            throw new IllegalArgumentException("El torneo de la partida es obligatorio.");
        }
        this.idTorneo = idTorneo;
    }

    public int getEquipoLocal() {
        return equipoLocal;
    }

    public int getEquipoVisitante() {
        return equipoVisitante;
    }

    public final void setEquipos(int equipoLocal, int equipoVisitante) {
        if (equipoLocal <= 0 || equipoVisitante <= 0 || equipoLocal == equipoVisitante) {
            throw new IllegalArgumentException("Deben participar dos equipos distintos y válidos.");
        }
        this.equipoLocal = equipoLocal;
        this.equipoVisitante = equipoVisitante;
    }

    public LocalDateTime getFechaPartida() {
        return fechaPartida;
    }

    public void setFechaPartida(LocalDateTime fechaPartida) {
        if (fechaPartida != null) {
            this.fechaPartida = fechaPartida;
        }
    }

    public String getRonda() {
        return ronda;
    }

    public final void setRonda(String ronda) {
        if (ronda == null || ronda.isBlank()) {
            throw new IllegalArgumentException("La ronda es obligatoria.");
        }
        this.ronda = ronda.trim();
    }

    public int getMarcadorLocal() {
        return marcadorLocal;
    }

    public int getMarcadorVisitante() {
        return marcadorVisitante;
    }

    public String getEstado() {
        return estado;
    }

    public final void setEstado(String estado) {
        if (estado == null || (!estado.equals("PROGRAMADA") && !estado.equals("EN_JUEGO")
                && !estado.equals("FINALIZADA") && !estado.equals("CANCELADA"))) {
            throw new IllegalArgumentException("Estado no válido para PARTIDA.");
        }
        this.estado = estado;
    }
}