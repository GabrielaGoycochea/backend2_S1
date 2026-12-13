package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;

/**
 * Criterios de autorizacion de citas compartidos por los servicios
 * y las representaciones HATEOAS.
 */
public final class PermisosCita {

    private PermisosCita() {
    }

    public static boolean puedeConsultar(Usuario usuario, Cita cita) {
        return usuario.getRol() == Rol.ADMIN
                || esClientePropietario(usuario, cita)
                || esVeterinarioAsignado(usuario, cita);
    }

    public static boolean puedeActualizarEstado(Usuario usuario, Cita cita) {
        return usuario.getRol() == Rol.ADMIN
                || esVeterinarioAsignado(usuario, cita);
    }

    public static boolean puedeListarPorVeterinario(
            Usuario usuario, Long veterinarioId) {

        return usuario.getRol() == Rol.ADMIN
                || (usuario.getRol() == Rol.VETERINARIO
                    && usuario.getId().equals(veterinarioId));
    }

    public static boolean puedeCancelar(Usuario usuario, Cita cita) {
        if (cita.getMascota() == null
                || cita.getMascota().getPropietario() == null
                || cita.getMascota().getPropietario().getId() == null) {
            return false;
        }

        return AutorizacionService.esPropietarioOAdmin(
                usuario, cita.getMascota().getPropietario().getId());
    }

    private static boolean esClientePropietario(Usuario usuario, Cita cita) {
        return usuario.getRol() == Rol.CLIENTE
                && cita.getMascota() != null
                && cita.getMascota().getPropietario() != null
                && usuario.getId().equals(
                        cita.getMascota().getPropietario().getId());
    }

    public static boolean esVeterinarioAsignado(Usuario usuario, Cita cita) {
        return usuario.getRol() == Rol.VETERINARIO
                && cita.getVeterinario() != null
                && usuario.getId().equals(cita.getVeterinario().getId());
    }
}
