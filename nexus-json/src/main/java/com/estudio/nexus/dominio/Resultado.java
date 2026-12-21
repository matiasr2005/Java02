package com.estudio.nexus.dominio;

import java.time.LocalDateTime;

public class Resultado {
    private int idResultado;
    private int idPartida;
    private int equipoGanador;
    private int equipoPerdedor;
    private int puntosObtenidos;
    private String observaciones;
    private LocalDateTime fechaRegistro;

    public Resultado(int idResultado, int idPartida, int equipoGanador, int equipoPerdedor,
                     int puntosObtenidos, String observaciones, LocalDateTime fechaRegistro) {
        this.idResultado = idResultado;
        setIdPartida(idPartida);
        setEquiposResultado(equipoGanador, equipoPerdedor);
        setPuntosObtenidos(puntosObtenidos);
        this.observaciones = (observaciones != null) ? observaciones.trim() : "";
        this.fechaRegistro = (fechaRegistro != null) ? fechaRegistro : LocalDateTime.now();
    }

    public boolean validarGanador(Partida partida) {
        if (partida == null || partida.getIdPartida() != this.idPartida) {
            return false;
        }
        return partida.determinarEquipoGanador() == this.equipoGanador;
    }

    public int getIdResultado() {
        return idResultado;
    }

    public void setIdResultado(int idResultado) {
        this.idResultado = idResultado;
    }

    public int getIdPartida() {
        return idPartida;
    }

    public final void setIdPartida(int idPartida) {
        if (idPartida <= 0) {
            throw new IllegalArgumentException("La partida del resultado es obligatoria.");
        }
        this.idPartida = idPartida;
    }

    public int getEquipoGanador() {
        return equipoGanador;
    }

    public int getEquipoPerdedor() {
        return equipoPerdedor;
    }

    public final void setEquiposResultado(int equipoGanador, int equipoPerdedor) {
        if (equipoGanador <= 0 || equipoPerdedor <= 0 || equipoGanador == equipoPerdedor) {
            throw new IllegalArgumentException("El equipo ganador y el perdedor deben ser distintos.");
        }
        this.equipoGanador = equipoGanador;
        this.equipoPerdedor = equipoPerdedor;
    }

    public int getPuntosObtenidos() {
        return puntosObtenidos;
    }

    public final void setPuntosObtenidos(int puntosObtenidos) {
        if (puntosObtenidos < 0) {
            throw new IllegalArgumentException("Los puntos obtenidos no pueden ser negativos.");
        }
        this.puntosObtenidos = puntosObtenidos;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = (observaciones != null) ? observaciones.trim() : "";
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }
}