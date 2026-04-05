package com.vass.pedidos;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Servicio de creación de pedidos.
 * Simula el procesamiento de pedidos y puede fallar bajo ciertas condiciones.
 * 
 * Este servicio es monitoreado para detectar fallos en máximo 200ms.
 */
public class OrderService {
    private final String serviceName;
    private volatile AtomicBoolean isFailing;
    private volatile long failureStartTime;

    public OrderService(String serviceName) {
        this.serviceName = serviceName;
        this.isFailing = new AtomicBoolean(false);
        this.failureStartTime = 0;
    }

    /**
     * Simula la creación de un pedido.
     * Si el servicio está fallando, lanza una excepción.
     * 
     * @param pedidoId El ID del pedido a crear
     * @return El resultado de la creación
     * @throws ServiceUnavailableException Si el servicio está fallando
     */
    public String crearPedido(String pedidoId) throws ServiceUnavailableException {
        if (isFailing.get()) {
            throw new ServiceUnavailableException("El servicio " + serviceName + " no está disponible");
        }
        
        // Simular procesamiento
        try {
            Thread.sleep(50); // Latencia normal de procesamiento
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        return "Pedido " + pedidoId + " creado exitosamente por " + serviceName;
    }

    /**
     * Simula una falla en el servicio.
     * Se usa para las pruebas.
     */
    public void simularFalla() {
        isFailing.set(true);
        this.failureStartTime = System.currentTimeMillis();
        System.out.println("⚠️  FALLA SIMULADA: El servicio " + serviceName + " comenzó a fallar en " + failureStartTime);
    }

    /**
     * Recupera el servicio de una falla.
     */
    public void recuperar() {
        isFailing.set(false);
        long duracion = System.currentTimeMillis() - failureStartTime;
        System.out.println("✓ RECUPERACIÓN: El servicio " + serviceName + " se ha recuperado después de " + duracion + "ms");
    }

    public boolean estoyFallando() {
        return isFailing.get();
    }

    public String getServiceName() {
        return serviceName;
    }
}
