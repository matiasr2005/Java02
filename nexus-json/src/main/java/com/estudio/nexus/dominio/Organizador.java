package com.estudio.nexus.dominio;

import java.time.LocalDateTime;

public class Organizador extends Usuario {
    public Organizador(int idUsuario, String nombre, String apellido, String correo,
                      String contraseña, String nombreUsuario, LocalDateTime fechaRegistro, String estado) {
        super(idUsuario, nombre, apellido, correo, contraseña, nombreUsuario, "ORGANIZADOR", fechaRegistro, estado);
    }

    @Override
    public String obtenerNivelAcceso() {
        return "ORGANIZADOR: puede crear/editar torneos, programar partidas y registrar resultados.";
    }

    @Override
    public boolean puedeGestionarTorneos() {
        return true;
    }
}