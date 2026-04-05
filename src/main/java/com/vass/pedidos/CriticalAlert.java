package com.vass.pedidos;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Representa una alerta crítica del sistema.
 * Contiene información sobre el tipo de alerta, timestamp y detalles del incidente.
 */
public class CriticalAlert {
    private final String id;
    private final String tipo;
    private final String mensaje;
    private final LocalDateTime timestamp;
    private final long tiempoDeteccionMs;
    private final ServiceStatus estado;

    public CriticalAlert(String tipo, String mensaje, long tiempoDeteccionMs, ServiceStatus estado) {
        this.id = "ALERTA_" + System.currentTimeMillis();
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.timestamp = LocalDateTime.now();
        this.tiempoDeteccionMs = tiempoDeteccionMs;
        this.estado = estado;
    }

    public void registrar() {
        String formato = String.format(
            "[ALERTA CRÍTICA] ID: %s | Tipo: %s | Timestamp: %s | Tiempo Detección: %d ms | Estado: %s | Mensaje: %s",
            id,
            tipo,
            timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")),
            tiempoDeteccionMs,
            estado.getDescripcion(),
            mensaje
        );
        System.err.println(formato);
    }

    @Override
    public String toString() {
        return "CriticalAlert{" +
                "id='" + id + '\'' +
                ", tipo='" + tipo + '\'' +
                ", tiempoDeteccionMs=" + tiempoDeteccionMs +
                ", estado=" + estado.getDescripcion() +
                ", mensaje='" + mensaje + '\'' +
                '}';
    }

    // Getters
    public String getId() { return id; }
    public String getTipo() { return tipo; }
    public String getMensaje() { return mensaje; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public long getTiempoDeteccionMs() { return tiempoDeteccionMs; }
    public ServiceStatus getEstado() { return estado; }
}
