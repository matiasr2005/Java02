package com.estudio.nexus.dominio;

import java.time.LocalDateTime;

public class Jugador extends Usuario {
    public Jugador(int idUsuario, String nombre, String apellido, String correo,
                   String contraseña, String nombreUsuario, LocalDateTime fechaRegistro, String estado) {
        super(idUsuario, nombre, apellido, correo, contraseña, nombreUsuario, "JUGADOR", fechaRegistro, estado);
    }

    @Override
    public String obtenerNivelAcceso() {
        return "JUGADOR: puede unirse a equipos, consultar torneos e inscribir su escuadra.";
    }

    @Override
    public boolean puedeGestionarTorneos() {
        return false;
    }
}