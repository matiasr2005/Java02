package com.estudio.nexus.dominio;

import java.time.LocalDateTime;

public abstract class Usuario {
    private int idUsuario;
    private String nombre;
    private String apellido;
    private String correo;
    private String contraseña;
    private String nombreUsuario;
    private String rol;
    private LocalDateTime fechaRegistro;
    private String estado;

    protected Usuario(int idUsuario, String nombre, String apellido, String correo,
                      String contraseña, String nombreUsuario, String rol,
                      LocalDateTime fechaRegistro, String estado) {
        this.idUsuario = idUsuario;
        setNombre(nombre);
        setApellido(apellido);
        setCorreo(correo);
        setContraseña(contraseña);
        setNombreUsuario(nombreUsuario);
        setRol(rol);
        this.fechaRegistro = (fechaRegistro != null) ? fechaRegistro : LocalDateTime.now();
        setEstado(estado);
    }

    public abstract String obtenerNivelAcceso();

    public abstract boolean puedeGestionarTorneos();

    public void editarPerfil(String nuevoNombre, String nuevoApellido, String nuevoNombreUsuario) {
        setNombre(nuevoNombre);
        setApellido(nuevoApellido);
        setNombreUsuario(nuevoNombreUsuario);
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        if (idUsuario < 0) {
            throw new IllegalArgumentException("El ID de usuario no puede ser negativo.");
        }
        this.idUsuario = idUsuario;
    }

    public String getNombre() {
        return nombre;
    }

    public final void setNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        this.nombre = nombre.trim();
    }

    public String getApellido() {
        return apellido;
    }

    public final void setApellido(String apellido) {
        if (apellido == null || apellido.isBlank()) {
            throw new IllegalArgumentException("El apellido es obligatorio.");
        }
        this.apellido = apellido.trim();
    }

    public String getCorreo() {
        return correo;
    }

    public final void setCorreo(String correo) {
        if (correo == null || !correo.contains("@") || correo.isBlank()) {
            throw new IllegalArgumentException("Correo electrónico inválido.");
        }
        this.correo = correo.trim().toLowerCase();
    }

    public String getContraseña() {
        return contraseña;
    }

    public final void setContraseña(String contraseña) {
        if (contraseña == null || contraseña.length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
        }
        this.contraseña = contraseña;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public final void setNombreUsuario(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        }
        this.nombreUsuario = nombreUsuario.trim();
    }

    public String getRol() {
        return rol;
    }

    protected final void setRol(String rol) {
        if (rol == null || (!rol.equals("JUGADOR") && !rol.equals("ORGANIZADOR") && !rol.equals("ADMINISTRADOR"))) {
            throw new IllegalArgumentException("Rol no válido para USUARIO.");
        }
        this.rol = rol;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public String getEstado() {
        return estado;
    }

    public final void setEstado(String estado) {
        if (estado == null || (!estado.equals("ACTIVO") && !estado.equals("INACTIVO") && !estado.equals("SUSPENDIDO"))) {
            throw new IllegalArgumentException("Estado no válido para USUARIO.");
        }
        this.estado = estado;
    }
}