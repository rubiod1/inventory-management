package com.vass.pedidos;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Monitor de Salud del Servicio de Pedidos.
 * 
 * REQUISITO CRÍTICO: Detectar fallos en máximo 200ms
 * 
 * Responsabilidades:
 * - Monitorear continuamente la salud del servicio
 * - Detectar fallos dentro del límite de tiempo de 200ms
 * - Marcar el servicio como no disponible
 * - Generar alertas críticas
 * 
 * Arquitectura:
 * - Thread dedicado que ejecuta health checks cada 50ms
 * - Umbral configurable para considerar un servicio come fallido
 */
public class HealthMonitor {
    private static final long MAX_DETECTION_TIME_MS = 200;
    private static final long HEALTH_CHECK_INTERVAL_MS = 50;
    private static final int FAILURE_THRESHOLD = 3; // Fallos consecutivos antes de marcar como no disponible

    private final OrderService orderService;
    private volatile ServiceStatus currentStatus;
    private volatile boolean isMonitoring;
    private volatile int consecutiveFailures;
    private final List<CriticalAlert> alertas;
    private Thread monitorThread;
    private long failureDetectedTime;

    public HealthMonitor(OrderService orderService) {
        this.orderService = orderService;
        this.currentStatus = ServiceStatus.AVAILABLE;
        this.isMonitoring = false;
        this.consecutiveFailures = 0;
        this.alertas = new ArrayList<>();
        this.failureDetectedTime = 0;
    }

    /**
     * Inicia el monitoreo del servicio en un thread separado.
     */
    public void iniciar() {
        if (isMonitoring) {
            System.out.println("El monitoreo ya está activo");
            return;
        }

        isMonitoring = true;
        monitorThread = new Thread(this::ejecutarHealthCheck, "HealthMonitor-" + orderService.getServiceName());
        monitorThread.setDaemon(true);
        monitorThread.start();
        System.out.println("✓ Monitor de Salud iniciado para: " + orderService.getServiceName());
        System.out.println("  • Intervalo de chequeo: " + HEALTH_CHECK_INTERVAL_MS + "ms");
        System.out.println("  • Tiempo máximo de detección: " + MAX_DETECTION_TIME_MS + "ms");
        System.out.println("  • Umbral de fallos: " + FAILURE_THRESHOLD);
    }

    /**
     * Detiene el monitoreo del servicio.
     */
    public void detener() {
        isMonitoring = false;
        if (monitorThread != null) {
            try {
                monitorThread.join(1000);
                System.out.println("✓ Monitor de Salud detenido");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Ejecuta el health check en intervalos regulares.
     * Este es el corazón del sistema de detección de fallos.
     */
    private void ejecutarHealthCheck() {
        while (isMonitoring) {
            try {
                long startTime = System.currentTimeMillis();

                // Intentar llamar al servicio
                try {
                    orderService.crearPedido("HEALTH_CHECK_" + System.currentTimeMillis());
                    consecutiveFailures = 0; // Reset contador de fallos

                    if (currentStatus != ServiceStatus.AVAILABLE) {
                        currentStatus = ServiceStatus.AVAILABLE;
                        System.out.println("✓ Servicio recuperado a estado DISPONIBLE");
                    }

                } catch (ServiceUnavailableException e) {
                    long detectionTime = System.currentTimeMillis() - startTime;

                    if (failureDetectedTime == 0) {
                        failureDetectedTime = startTime; // Marca el inicio de la falla
                    }

                    consecutiveFailures++;

                    System.out.println("⚠️  Health Check FALLIDO (intento " + consecutiveFailures + ")");
                    System.out.println("   Tiempo de detección: " + detectionTime + "ms (límite: " + MAX_DETECTION_TIME_MS + "ms)");

                    // Si alcanzamos el umbral de fallos
                    if (consecutiveFailures >= FAILURE_THRESHOLD) {
                        long totalFailureTime = System.currentTimeMillis() - failureDetectedTime;

                        if (currentStatus != ServiceStatus.UNAVAILABLE) {
                            marcarNoDisponible(totalFailureTime);
                        }
                    }
                }

                Thread.sleep(HEALTH_CHECK_INTERVAL_MS);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * Marca el servicio como no disponible y genera una alerta crítica.
     * Esta es la acción más importante del ASR.
     * 
     * @param tiempoDeteccion Tiempo total en ms desde que comenzó la falla
     */
    private void marcarNoDisponible(long tiempoDeteccion) {
        long tiempoActual = System.currentTimeMillis() - failureDetectedTime;

        ServiceStatus estadoAnterior = currentStatus;
        currentStatus = ServiceStatus.UNAVAILABLE;

        // Generar alerta crítica
        CriticalAlert alerta = new CriticalAlert(
            "FALLA_SERVICIO_PEDIDOS",
            "El servicio " + orderService.getServiceName() + " no está respondiendo correctamente",
            tiempoActual,
            currentStatus
        );

        alertas.add(alerta);

        // Registrar la alerta
        System.out.println("\n" + "=".repeat(80));
        System.out.println("🚨 ALERTA CRÍTICA GENERADA");
        System.out.println("=".repeat(80));
        alerta.registrar();
        System.out.println();

        // Validar ASR
        if (tiempoActual <= MAX_DETECTION_TIME_MS) {
            System.out.println("✅ ASR CUMPLIDO: Falla detectada en " + tiempoActual + "ms (máximo permitido: " + MAX_DETECTION_TIME_MS + "ms)");
        } else {
            System.out.println("❌ ASR NO CUMPLIDO: Falla detectada en " + tiempoActual + "ms (máximo permitido: " + MAX_DETECTION_TIME_MS + "ms)");
        }
        System.out.println("✅ Servicio marcado como: " + currentStatus.getDescripcion());
        System.out.println("✅ Alerta Crítica generada: " + alerta.getId());
        System.out.println("=".repeat(80) + "\n");
    }

    /**
     * Reinicia el contador de fallos cuando el servicio se recupera.
     */
    private void reiniciarContadoresAlFalla() {
        consecutiveFailures = 0;
        failureDetectedTime = 0;
    }

    // Getters
    public ServiceStatus getEstadoServicio() {
        return currentStatus;
    }

    public List<CriticalAlert> getAlertas() {
        return new ArrayList<>(alertas);
    }

    public int getTotalAlertas() {
        return alertas.size();
    }

    public long getMaxDetectionTimeMs() {
        return MAX_DETECTION_TIME_MS;
    }

    public long getHealthCheckIntervalMs() {
        return HEALTH_CHECK_INTERVAL_MS;
    }
}
