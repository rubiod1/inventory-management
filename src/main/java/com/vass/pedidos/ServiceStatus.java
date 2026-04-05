package com.vass.pedidos;

/**
 * Enum que representa los estados posibles del servicio de pedidos.
 * Define los estados disponible, no disponible y degradado.
 */
public enum ServiceStatus {
    AVAILABLE("DISPONIBLE"),
    UNAVAILABLE("NO DISPONIBLE"),
    DEGRADED("DEGRADADO");

    private final String descripcion;

    ServiceStatus(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
