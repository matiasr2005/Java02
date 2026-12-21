package com.estudio.nexus.dominio;

import java.time.LocalDateTime;

public class Administrador extends Usuario {
    public Administrador(int idUsuario, String nombre, String apellido, String correo,
                         String contraseña, String nombreUsuario, LocalDateTime fechaRegistro, String estado) {
        super(idUsuario, nombre, apellido, correo, contraseña, nombreUsuario, "ADMINISTRADOR", fechaRegistro, estado);
    }

    @Override
    public String obtenerNivelAcceso() {
        return "ADMINISTRADOR: acceso global a usuarios, equipos, torneos, partidas y resultados.";
    }

    @Override
    public boolean puedeGestionarTorneos() {
        return true;
    }
}