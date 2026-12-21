package com.estudio.nexus.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Torneo {
    private int idTorneo;
    private String nombre;
    private String videojuego;
    private String descripcion;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private String modalidad;
    private int maxParticipantes;
    private BigDecimal premio;
    private String estado;
    private final List<Equipo> equiposInscritos;
    private final List<Partida> partidas;

    public Torneo(int idTorneo, String nombre, String videojuego, String descripcion,
                  LocalDateTime fechaInicio, LocalDateTime fechaFin, String modalidad,
                  int maxParticipantes, BigDecimal premio, String estado) {
        this.idTorneo = idTorneo;
        setNombre(nombre);
        setVideojuego(videojuego);
        this.descripcion = (descripcion != null) ? descripcion.trim() : "";
        setFechas(fechaInicio, fechaFin);
        setModalidad(modalidad);
        setMaxParticipantes(maxParticipantes);
        setPremio(premio);
        setEstado(estado);
        this.equiposInscritos = new ArrayList<>();
        this.partidas = new ArrayList<>();
    }

    public boolean inscribirEquipo(Equipo equipo) {
        if (equipo == null || !"ACTIVO".equals(equipo.getEstado())) {
            return false;
        }
        if (equiposInscritos.size() >= maxParticipantes || equiposInscritos.contains(equipo)) {
            return false;
        }
        return equiposInscritos.add(equipo);
    }

    public void agregarPartida(Partida partida) {
        if (partida != null && !partidas.contains(partida)) {
            partidas.add(partida);
        }
    }

    public List<Equipo> getEquiposInscritos() {
        return Collections.unmodifiableList(equiposInscritos);
    }

    public List<Partida> getPartidas() {
        return Collections.unmodifiableList(partidas);
    }

    public int getIdTorneo() {
        return idTorneo;
    }

    public void setIdTorneo(int idTorneo) {
        this.idTorneo = idTorneo;
    }

    public String getNombre() {
        return nombre;
    }

    public final void setNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del torneo es obligatorio.");
        }
        this.nombre = nombre.trim();
    }

    public String getVideojuego() {
        return videojuego;
    }

    public final void setVideojuego(String videojuego) {
        if (videojuego == null || videojuego.isBlank()) {
            throw new IllegalArgumentException("El videojuego es obligatorio.");
        }
        this.videojuego = videojuego.trim();
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = (descripcion != null) ? descripcion.trim() : "";
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public final void setFechas(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        if (fechaInicio == null || fechaFin == null || fechaFin.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("Las fechas del torneo no son válidas.");
        }
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
    }

    public String getModalidad() {
        return modalidad;
    }

    public final void setModalidad(String modalidad) {
        if (modalidad == null || modalidad.isBlank()) {
            throw new IllegalArgumentException("La modalidad es obligatoria.");
        }
        this.modalidad = modalidad.trim();
    }

    public int getMaxParticipantes() {
        return maxParticipantes;
    }

    public final void setMaxParticipantes(int maxParticipantes) {
        if (maxParticipantes < 2) {
            throw new IllegalArgumentException("El torneo requiere al menos 2 participantes.");
        }
        this.maxParticipantes = maxParticipantes;
    }

    public BigDecimal getPremio() {
        return premio;
    }

    public final void setPremio(BigDecimal premio) {
        if (premio == null || premio.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El premio no puede ser negativo.");
        }
        this.premio = premio;
    }

    public String getEstado() {
        return estado;
    }

    public final void setEstado(String estado) {
        if (estado == null || (!estado.equals("PROGRAMADO") && !estado.equals("INSCRIPCIONES")
                && !estado.equals("EN_CURSO") && !estado.equals("FINALIZADO") && !estado.equals("CANCELADO"))) {
            throw new IllegalArgumentException("Estado no válido para TORNEO.");
        }
        this.estado = estado;
    }
}