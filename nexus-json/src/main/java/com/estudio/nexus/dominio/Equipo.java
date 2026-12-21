package com.estudio.nexus.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Equipo {
    private int idEquipo;
    private String nombreEquipo;
    private String descripcion;
    private String logo;
    private LocalDate fechaCreacion;
    private String estado;
    private int idCapitan;
    private final List<Usuario> integrantes;

    public Equipo(int idEquipo, String nombreEquipo, String descripcion, String logo,
                  LocalDate fechaCreacion, String estado, int idCapitan) {
        this.idEquipo = idEquipo;
        setNombreEquipo(nombreEquipo);
        this.descripcion = (descripcion != null) ? descripcion.trim() : "";
        this.logo = (logo != null) ? logo.trim() : "";
        this.fechaCreacion = (fechaCreacion != null) ? fechaCreacion : LocalDate.now();
        setEstado(estado);
        setIdCapitan(idCapitan);
        this.integrantes = new ArrayList<>();
    }

    public boolean agregarIntegrante(Usuario usuario) {
        if (usuario == null || integrantes.contains(usuario)) {
            return false;
        }
        return integrantes.add(usuario);
    }

    public boolean eliminarIntegrante(int idUsuario) {
        if (idUsuario == idCapitan) {
            return false;
        }
        return integrantes.removeIf(u -> u.getIdUsuario() == idUsuario);
    }

    public List<Usuario> getIntegrantes() {
        return Collections.unmodifiableList(integrantes);
    }

    public int getIdEquipo() {
        return idEquipo;
    }

    public void setIdEquipo(int idEquipo) {
        this.idEquipo = idEquipo;
    }

    public String getNombreEquipo() {
        return nombreEquipo;
    }

    public final void setNombreEquipo(String nombreEquipo) {
        if (nombreEquipo == null || nombreEquipo.isBlank()) {
            throw new IllegalArgumentException("El nombre del equipo es obligatorio.");
        }
        this.nombreEquipo = nombreEquipo.trim();
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = (descripcion != null) ? descripcion.trim() : "";
    }

    public String getLogo() {
        return logo;
    }

    public void setLogo(String logo) {
        this.logo = (logo != null) ? logo.trim() : "";
    }

    public LocalDate getFechaCreacion() {
        return fechaCreacion;
    }

    public String getEstado() {
        return estado;
    }

    public final void setEstado(String estado) {
        if (estado == null || (!estado.equals("ACTIVO") && !estado.equals("INACTIVO") && !estado.equals("ELIMINADO"))) {
            throw new IllegalArgumentException("Estado no válido para EQUIPO.");
        }
        this.estado = estado;
    }

    public int getIdCapitan() {
        return idCapitan;
    }

    public final void setIdCapitan(int idCapitan) {
        if (idCapitan <= 0) {
            throw new IllegalArgumentException("El capitán del equipo es obligatorio.");
        }
        this.idCapitan = idCapitan;
    }
}