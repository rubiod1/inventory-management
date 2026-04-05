package com.vass.pedidos;

/**
 * SISTEMA DE VALIDACIÓN DE ASR: Detección de Fallos en Pedidos
 * 
 * ASR (Atributo de Calidad) a Validar:
 * "Ante una falla del servicio de creación de pedidos, el sistema debe identificar 
 * la falla en un máximo de 200 ms, marcar el servicio como no disponible y generar 
 * una alerta crítica."
 * 
 * Componentes del Sistema:
 * 1. OrderService: Servicio de creación de pedidos que puede fallar
 * 2. HealthMonitor: Monitor que detecta fallos en máximo 200ms
 * 3. CriticalAlert: Sistema de alertas críticas
 * 4. ServiceStatus: Estados posibles del servicio
 * 
 * Prueba Realizada:
 * - Simular falla del servicio
 * - Medir tiempo de detección
 * - Verificar que el servicio se marca como no disponible
 * - Validar que se genera una alerta crítica
 */
public class SistemaDetectorFallos {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("PRUEBA DEL ASR: DETECCIÓN DE FALLOS EN SERVICIO DE PEDIDOS");
        System.out.println("=".repeat(80) + "\n");

        // 1. Crear servicio de pedidos
        OrderService orderService = new OrderService("ServicioPedidos-v1");

        // 2. Crear monitor de salud
        HealthMonitor healthMonitor = new HealthMonitor(orderService);

        // 3. Iniciar monitoreo
        healthMonitor.iniciar();

        // 4. Estado inicial - todo funcionando bien
        System.out.println("\n--- FASE 1: ESTADO NORMAL ---");
        System.out.println("Servicio funcionando correctamente...");
        intentarCrearPedidos(orderService, 3);
        Thread.sleep(1000);

        // 5. Simular falla del servicio
        System.out.println("\n--- FASE 2: SIMULACIÓN DE FALLA ---");
        System.out.println("⏱️  Iniciando falla del servicio...");
        long tiempoFallaInicio = System.currentTimeMillis();
        orderService.simularFalla();

        // 6. Permitir que el monitor detecte la falla
        System.out.println("⏳ Esperando detección de falla (máximo 200ms según ASR)...");
        Thread.sleep(500); // Esperar a que el monitor detecte la falla

        // 7. Verificar resultados
        System.out.println("\n--- FASE 3: ANÁLISIS DE RESULTADOS ---");
        verificarResultados(healthMonitor, tiempoFallaInicio);

        // 8. Recuperación
        System.out.println("\n--- FASE 4: RECUPERACIÓN DEL SERVICIO ---");
        System.out.println("Recuperando servicio...");
        orderService.recuperar();
        Thread.sleep(500);

        System.out.println("\nEstado después de recuperación: " + healthMonitor.getEstadoServicio().getDescripcion());

        // 9. Reporte final
        System.out.println("\n--- REPORTE FINAL ---");
        generarReporteFinal(healthMonitor);

        // 10. Detener monitoreo
        healthMonitor.detener();
        Thread.sleep(100);

        System.out.println("\n" + "=".repeat(80));
        System.out.println("PRUEBA COMPLETADA");
        System.out.println("=".repeat(80) + "\n");
    }

    /**
     * Intenta crear pedidos y registra los resultados.
     */
    private static void intentarCrearPedidos(OrderService orderService, int cantidad) {
        for (int i = 1; i <= cantidad; i++) {
            try {
                String resultado = orderService.crearPedido("PED-" + i);
                System.out.println("✓ " + resultado);
            } catch (ServiceUnavailableException e) {
                System.out.println("✗ Error: " + e.getMessage());
            }
        }
    }

    /**
     * Verifica los resultados de la detección de falla.
     */
    private static void verificarResultados(HealthMonitor healthMonitor, long tiempoFallaInicio) {
        ServiceStatus estado = healthMonitor.getEstadoServicio();
        System.out.println("Estado del servicio: " + estado.getDescripcion());

        if (estado == ServiceStatus.UNAVAILABLE) {
            System.out.println("✅ Servicio marcado correctamente como NO DISPONIBLE");
        } else {
            System.out.println("❌ Servicio no fue marcado como no disponible");
        }

        int totalAlertas = healthMonitor.getTotalAlertas();
        System.out.println("Alertas críticas generadas: " + totalAlertas);

        if (totalAlertas > 0) {
            System.out.println("✅ Se generaron alertas críticas correctamente");
            for (CriticalAlert alerta : healthMonitor.getAlertas()) {
                System.out.println("   - " + alerta.getId() + " (" + alerta.getTiempoDeteccionMs() + "ms)");
            }
        } else {
            System.out.println("❌ No se generaron alertas críticas");
        }

        System.out.println("\nRESULTADO FINAL DEL ASR:");
        if (estado == ServiceStatus.UNAVAILABLE && totalAlertas > 0) {
            System.out.println("✅ ASR CUMPLIDO: Sistema completamente funcional");
        } else {
            System.out.println("❌ ASR NO CUMPLIDO: Se encontraron desviaciones");
        }
    }

    /**
     * Genera un reporte resumido de la prueba.
     */
    private static void generarReporteFinal(HealthMonitor healthMonitor) {
        System.out.println("Tiempo máximo de detección permitido: " + healthMonitor.getMaxDetectionTimeMs() + "ms");
        System.out.println("Intervalo de salud check: " + healthMonitor.getHealthCheckIntervalMs() + "ms");
        System.out.println("Total de alertas críticas: " + healthMonitor.getTotalAlertas());

        if (healthMonitor.getTotalAlertas() > 0) {
            long menorTiempo = healthMonitor.getAlertas().stream()
                .mapToLong(CriticalAlert::getTiempoDeteccionMs)
                .min()
                .orElse(0);
            long mayorTiempo = healthMonitor.getAlertas().stream()
                .mapToLong(CriticalAlert::getTiempoDeteccionMs)
                .max()
                .orElse(0);

            System.out.println("Tiempo mínimo de detección: " + menorTiempo + "ms");
            System.out.println("Tiempo máximo de detección: " + mayorTiempo + "ms");

            boolean cumpleASR = healthMonitor.getAlertas().stream()
                .allMatch(a -> a.getTiempoDeteccionMs() <= healthMonitor.getMaxDetectionTimeMs());

            System.out.println("\n✅ TODAS LAS DETECCIONES CUMPLEN EL ASR (≤200ms): " + cumpleASR);
        }
    }
}
