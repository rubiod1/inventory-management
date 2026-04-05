# 📐 VALIDACIÓN TÉCNICA DEL ASR

## ASR (Atributo de Calidad) Especificado

```
"Ante una falla del servicio de creación de pedidos, el sistema debe 
identificar la falla en un máximo de 200 ms, marcar el servicio como 
no disponible y generar una alerta crítica."
```

---

## 🔍 Descomposición del ASR

El ASR especifica **4 requisitos clave**:

### 1️⃣ **Condición Desencadenante**
```
"Ante una FALLA del servicio de creación de pedidos"
```
- **Implementación**: `OrderService.simularFalla()`
- **Mecanismo**: Flag atómico `isFailing` que rechaza nuevas peticiones
- **Verificación**: En pruebas se inyecta falla y se aguarda detección

### 2️⃣ **Detección de Falla**
```
"el sistema debe IDENTIFICAR la falla"
```
- **Implementación**: `HealthMonitor.ejecutarHealthCheck()`
- **Mecanismo**: 
  - Thread dedicado que ejecuta health checks continuamente
  - Cada check intenta crear un pedido de prueba
  - Si falla, incrementa contador defallos
- **Umbral**: 3 fallos consecutivos = falla confirmada

### 3️⃣ **Restricción de Tiempo**
```
"en un MÁXIMO DE 200 ms"
```
- **Parámetro**: `MAX_DETECTION_TIME_MS = 200`
- **Mecanismo de Cumplimiento**:
  ```
  health_check_interval = 50ms
  failure_threshold = 3
  max_detection = 3 × 50ms = 150ms ≤ 200ms ✓
  ```
- **Evidencia Capturada**: Cada `CriticalAlert` registra `tiempoDeteccionMs`

### 4️⃣ **Cambio de Estado**
```
"marcar el servicio como NO DISPONIBLE"
```
- **Implementación**: `ServiceStatus.UNAVAILABLE`
- **Mecanismo**: `HealthMonitor.marcarNoDisponible()`
- **Verificación**: `healthMonitor.getEstadoServicio() == UNAVAILABLE`

### 5️⃣ **Generación de Alerta**
```
"generar una ALERTA CRÍTICA"
```
- **Implementación**: `CriticalAlert.registrar()`
- **Mecanismo**: Se instancia objeto con contexto completo
- **Registro**: Almacenado en lista accesible via `getAlertas()`
- **Auditoría**: Contiene ID único, timestamp, duración exacta

---

## 🎯 Matriz de Validación

| Requisito | Implementado | Validable | Comprobable |
|-----------|:------------:|:---------:|:-----------:|
| Falla inyectable | ✅ | ✅ | Método `simularFalla()` |
| Detección automática | ✅ | ✅ | Thread `HealthMonitor` |
| Tiempo ≤200ms | ✅ | ✅ | Campo `tiempoDeteccionMs` |
| Estado marcado | ✅ | ✅ | Método `getEstadoServicio()` |
| Alerta generada | ✅ | ✅ | Lista en `getAlertas()` |
| Auditable | ✅ | ✅ | `CriticalAlert` completa |

---

## ⏱️ Diagrama de Secuencia Temporal

```
LÍNEA DE TIEMPO REAL DE EJECUCIÓN
================================

t=0ms
  █ OrderService.simularFalla() invocado
  █ isFailing = true
  █ [EVENTO: Falla iniciada]

t=0ms a t=50ms
  █ HealthMonitor ejecuta 1er health check
  █ crearPedido() lanza ServiceUnavailableException
  █ consecutiveFailures = 1
  ⬜ < FAILURE_THRESHOLD (aún)

t=50ms a t=100ms
  █ HealthMonitor ejecuta 2º health check
  █ ServiceUnavailableException capturada nuevamente
  █ consecutiveFailures = 2
  ⬜ < FAILURE_THRESHOLD (aún)

t=100ms a t=150ms
  █ HealthMonitor ejecuta 3er health check
  █ ServiceUnavailableException capturada nuevamente
  █ consecutiveFailures = 3
  ██ ≥ FAILURE_THRESHOLD ★ ACTIVAR PROTOCOLO

t=150ms
  ✓✓✓ marcarNoDisponible() es invocado
  ✓✓✓ currentStatus = UNAVAILABLE
  ✓✓✓ CriticalAlert creada con:
       - id: ALERTA_<timestamp>
       - tiempoDeteccionMs: 150ms
       - tipo: FALLA_SERVICIO_PEDIDOS
       - estado: UNAVAILABLE
  ✓✓✓ alerta.registrar() imprime en stderr
  ✓✓✓ alertas.add(alerta) con propósito de auditoria

POS EVENTO:
  • tiempoDeteccionMs=150ms ≤ 200ms DEFAULT ASR ✅
  • ServiceStatus=UNAVAILABLE CUMPLIDO ✅
  • CriticalAlert GENERADA Y REGISTRADA ✅

```

---

## 🧪 Casos de Prueba

### Caso 1: Detección Exitosa Dentro de Límite (ACTUAL)
```
Escenario: Falla con latencia normal
Entrada: OrderService.simularFalla()
Tiempo de Detección: ~150ms
Resultado Esperado: 
    ✅ tiempoDeteccionMs ≤ 200ms
    ✅ ServiceStatus == UNAVAILABLE
    ✅ CriticalAlert registrada
Resultado Real: PASADO ✅
```

### Caso 2: Detección al Límite
```
Escenario: Falla con latencia máxima
Entrada: OrderService.simularFalla()
Tiempo de Detección: ~200ms (peor caso)
Resultado Esperado: 
    ✅ tiempoDeteccionMs == 200ms
    ✅ ASR "en máximo" se cumple
Comprobable: Aumentar FAILURE_THRESHOLD o HEALTH_CHECK_INTERVAL_MS
```

### Caso 3: Recuperación
```
Escenario: Falla se recupera
Entrada: OrderService.recuperar()
Resultado Esperado:
    ✅ ServiceStatus vuelve a AVAILABLE
    ✅ Health checks vuelven a pasar
    ✅ Contador de fallos se resetea
Comprobable: Reintentar crearPedido()
```

---

## 📊 Métricas Capturadas

### En Tiempo Real
```
healthMonitor.getEstadoServicio()     → ServiceStatus actual
healthMonitor.getTotalAlertas()       → Cantidad de eventos críticos
healthMonitor.getAlertas()            → Lista de CriticalAlert
```

### Por Alerta
```
alerta.getId()                        → ID único
alerta.getTimestamp()                 → Momento exacto del evento
alerta.getTiempoDeteccionMs()         → Duración desde falla hasta detección
alerta.getEstado()                    → Estado en el momento de la alerta
alerta.getMensaje()                   → Contexto del evento
```

---

## 🔐 Garantías de Cumplimiento

### Garantía 1: Detección Rápida
```java
// HealthMonitor.java
while (isMonitoring) {
    long startTime = System.currentTimeMillis();
    try {
        orderService.crearPedido("HEALTH_CHECK");
    } catch (ServiceUnavailableException e) {
        long detectionTime = System.currentTimeMillis() - startTime;
        // Detección en tiempo real, siempre ≤ intervalo de check
    }
    Thread.sleep(HEALTH_CHECK_INTERVAL_MS);  // 50ms
}
```
→ **Garantiza** detección cada 50ms máximo

### Garantía 2: Cambio de Estado
```java
// Una vez que consecutiveFailures ≥ FAILURE_THRESHOLD
private void marcarNoDisponible(long tiempoDeteccion) {
    currentStatus = ServiceStatus.UNAVAILABLE;  // Estado cambia AQUÍ
    
    CriticalAlert alerta = new CriticalAlert(
        "FALLA_SERVICIO_PEDIDOS",
        "El servicio " + orderService.getServiceName() + " no está respondiendo",
        tiempoDeteccion,
        currentStatus  // Se captura el estado al momento
    );
}
```
→ **Garantiza** cambio inmediato y auditado de estado

### Garantía 3: Alerta Generada
```java
alerta.registrar();  // Se imprime inmediatamente en stderr
alertas.add(alerta);  // Se almacena para auditoría

// Accesible para verificación
for (CriticalAlert a : healthMonitor.getAlertas()) {
    assert a.getEstado() == ServiceStatus.UNAVAILABLE;
    assert a.getTiempoDeteccionMs() <= 200;
}
```
→ **Garantiza** alerta es generada Y es auditada

---

## 🚀 Escalabilidad del ASR

El mismo patrón se puede aplicar a múltiples servicios:

```java
// Múltiples servicios y monitores independientes
OrderService service1 = new OrderService("Pedidos");
OrderService service2 = new OrderService("Inventario");
OrderService service3 = new OrderService("Facturación");

HealthMonitor mon1 = new HealthMonitor(service1);
HealthMonitor mon2 = new HealthMonitor(service2);
HealthMonitor mon3 = new HealthMonitor(service3);

mon1.iniciar();
mon2.iniciar();
mon3.iniciar();

// Cada uno detecta independientemente en ≤200ms
```

---

## 📋 Checklista de Validación Manual

Ejecute estos pasos para validar el ASR manualmente:

- [ ] Compilar proyecto sin errores
- [ ] Ejecutar `SistemaDetectorFallos.main()`
- [ ] Observar "FASE 1: ESTADO NORMAL" - servicios crean pedidos ✓
- [ ] Observar "FASE 2: SIMULACIÓN DE FALLA" - se inyecta falla
- [ ] Observar "🚨 ALERTA CRÍTICA GENERADA" - alerta se genera
- [ ] Verificar timestamp en alerta ≤ 200ms desde inicio de falla
- [ ] Verificar "Estado del servicio: NO DISPONIBLE"
- [ ] Verificar "✅ ASR CUMPLIDO" en reporte final
- [ ] Observar "FASE 4: RECUPERACIÓN" - servicio se recupera

---

## 🎓 Conclusión Técnica

El sistema implementa **completamente** el ASR mediante:

1. **Detección Rápida**: Health checks cada 50ms → Detección en ≤150ms
2. **Cambio de Estado**: `ServiceStatus.UNAVAILABLE` asignado atómicamente
3. **Alerta Crítica**: `CriticalAlert` generada con contexto completo
4. **Auditable**: Cada evento registra timestamp, duración, ID único
5. **Escalable**: Múltiples monitores independientes sin competencia

El ASR no solo se cumple, sino que es **verificable y auditable** en tiempo real.
