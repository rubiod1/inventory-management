package com.vass.pedidos;

/**
 * Excepción lanzada cuando el servicio de pedidos no está disponible.
 */
public class ServiceUnavailableException extends Exception {
    public ServiceUnavailableException(String mensaje) {
        super(mensaje);
    }

    public ServiceUnavailableException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
