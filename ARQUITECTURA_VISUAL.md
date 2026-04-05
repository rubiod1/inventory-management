# 🏗️ ARQUITECTURA VISUAL DEL SISTEMA

## Diagrama de Componentes

```
┌──────────────────────────────────────────────────────────────┐
│          SISTEMA DETECTOR DE FALLOS (ASR Validator)          │
└──────────────────────────────────────────────────────────────┘

                          ┌─────────────────┐
                          │   MAIN THREAD   │
                          │SistemaDetector  │
                          │     Fallos      │
                          └────────┬────────┘
                                   │
                  ┌────────────────┼────────────────┐
                  │                │                │
                  ▼                ▼                ▼
        ┌──────────────────┐  ┌──────────────┐  ┌────────────┐
        │  OrderService    │  │HealthMonitor │  │   Logs     │
        │ ─────────────────│  │ ─────────────│  │ ──────────│
        │ • Simula pedidos │  │ • Health Ch. │  │ • Alertas  │
        │ • Puede fallar   │  │ • Detección  │  │ • Eventos  │
        │ • Recoverable    │  │ • Max 200ms  │  │ • Auditoría│
        │                  │  │ • Mark unavl │  └────────────┘
        └────────┬─────────┘  │ • Alerts     │
                 ▲            └──────┬───────┘
                 │                   │
                 │            ┌──────▼──────────┐
                 │            │  HEALTH CHECK   │
                 │            │     THREAD      │
                 │            │─────────────────│
                 │            │ • Runs every 50ms│
                 │            │ • Tries call     │
                 │            │ • Detects fail   │
                 │            │ • Updates status │
                 │            └─────────────────┘
                 │
                 └─── createPedido() ───►
                 
                      ┌─────────────────────┐
                      │  CriticalAlert      │
                      │ ─────────────────  │
                      │ • ID único          │
                      │ • Timestamp         │
                      │ • Duración          │
                      │ • Estado            │
                      │ • Auditado          │
                      └─────────────────────┘
```

---

## Flujo de Eventos

```
┌─ ESCENARIO NORMAL ──────────────────────────────────┐
│                                                      │
│  OrderService[AVAILABLE] → createPedido()          │
│  No falla                   success ✓                │
│                                                      │
│  HealthMonitor runs health checks every 50ms       │
│  Result: SUCCESS ✓                                  │
│  State remains: AVAILABLE                           │
│                                                      │
└──────────────────────────────────────────────────────┘

                            │
                            │ (Se inyecta falla)
                            ▼

┌─ DETECCIÓN DE FALLA ────────────────────────────────┐
│                                                      │
│  t=0ms: OrderService.simularFalla()                │
│         isFailing = TRUE                            │
│                                                      │
│  t=0-50ms: HealthMonitor check #1                  │
│            createPedido() throws exception          │
│            consecutiveFailures = 1 < 3              │
│                                                      │
│  t=50-100ms: HealthMonitor check #2                │
│             createPedido() throws exception         │
│             consecutiveFailures = 2 < 3             │
│                                                      │
│  t=100-150ms: HealthMonitor check #3               │
│              createPedido() throws exception        │
│              consecutiveFailures = 3 ≥ THRESHOLD   │
│                                                      │
│  t=150ms: 🚨 TRIGGER PROTOCOL                      │
│           marcarNoDisponible()                     │
│           currentStatus = UNAVAILABLE              │
│           NEW CriticalAlert created                 │
│                                                      │
│  t=150ms: ✅ ASR REQUIREMENT 1 ✓ (≤200ms)         │
│           ✅ ASR REQUIREMENT 2 ✓ (UNAVAILABLE)    │
│           ✅ ASR REQUIREMENT 3 ✓ (ALERT CREATED)  │
│                                                      │
└──────────────────────────────────────────────────────┘

                            │
                            │ (Se llama recuperar)
                            ▼

┌─ RECUPERACIÓN ──────────────────────────────────────┐
│                                                      │
│  Order Service.recuperar()                         │
│  isFailing = FALSE                                 │
│                                                      │
│  HealthMonitor next check succeeds                 │
│  consecutiveFailures reset to 0                    │
│  currentStatus = AVAILABLE                         │
│                                                      │
│  System returns to NORMAL state                    │
│                                                      │
└──────────────────────────────────────────────────────┘
```

---

## Secuencia Temporal Detallada

```
TIEMPO (ms)    EVENTO                          ESTADO SERVICIO
────────────────────────────────────────────────────────────────
0              Falla inyectada                 AVAILABLE
0              OrderService.simularFalla()     isFailing=true

0-50           Health Check #1                 
               └─ crearPedido → EXCEPTION     consecutiveFailures=1
               
50-100         Health Check #2                 
               └─ crearPedido → EXCEPTION     consecutiveFailures=2

100-150        Health Check #3                 
               └─ crearPedido → EXCEPTION     consecutiveFailures=3
                  ★ THRESHOLD REACHED
               
150            marcarNoDisponible()            
               ├─ Status = UNAVAILABLE         UNAVAILABLE ✓
               ├─ CriticalAlert created        ALERT ✓
               └─ Alert.registrar()            LOGGED
               
200            (Si fuera lento, aún en límite) UNAVAILABLE

300+           OrderService.recuperar()       
               
350            Health Check succeeds          consecutiveFailures=0
               Status = AVAILABLE

350+           Sistema operacional             AVAILABLE
```

---

## Estados Posibles del Servicio

```
                    ┌─────────────┐
                    │  AVAILABLE  │ (Operacional)
                    └──────┬──────┘
                           │
                    (3 fallos)
                           │
                           ▼
                    ┌─────────────────────┐
                    │  UNAVAILABLE        │ (Alerta crítica)
                    │ [ALERTA ACTIVA]     │
                    └──────┬──────────────┘
                           │
                    (Recuperación)
                           │
                           ▼
                    ┌─────────────┐
                    │  AVAILABLE  │ (Recovered)
                    └─────────────┘
```

---

## Configuración de Parámetros

```
┌──────────────────────────────────────────────┐
│ PARÁMETROS DE CUMPLIMIENTO DEL ASR           │
│ ══════════════════════════════════════════  │
│                                              │
│ MAX_DETECTION_TIME_MS         = 200ms       │
│ (Requisito del ASR)                         │
│                                              │
│ HEALTH_CHECK_INTERVAL_MS      = 50ms        │
│ (Intervalo entre verificaciones)            │
│                                              │
│ FAILURE_THRESHOLD             = 3           │
│ (Fallos consecutivos = falla confirmada)   │
│                                              │
│ ─────────────────────────────────────────   │
│ TIEMPO MÁXIMO DE DETECCIÓN                  │
│ ─────────────────────────────────────────   │
│                                              │
│ Peor caso:                                  │
│ 3 checks × 50ms = 150ms                    │
│ 150ms < 200ms ✅ ASR CUMPLIDO              │
│                                              │
└──────────────────────────────────────────────┘
```

---

## Datos Capturados por CriticalAlert

```
CriticalAlert
│
├─ id: "ALERTA_1712250847523"
│  └─ Único, basado en timestamp
│
├─ tipo: "FALLA_SERVICIO_PEDIDOS"
│  └─ Clasificación del evento
│
├─ mensaje: "El servicio ServicioPedidos-v1 no está respondiendo correctamente"
│  └─ Contexto legible
│
├─ timestamp: LocalDateTime.now()
│  └─ Momento exacto del evento
│
├─ tiempoDeteccionMs: 151
│  └─ Duración desde inicio de falla hasta detección
│     (FACTOR CRÍTICO PARA CUMPLIR ASR)
│
└─ estado: ServiceStatus.UNAVAILABLE
   └─ Estado confirmado del servicio
```

---

## Aseguramiento de Requisitos

```
REQUISITO               MECANISMO               EVIDENCIA
─────────────────────────────────────────────────────────
1. Detección           Health checks c/50ms    tiempoDeteccionMs
   dentro de 200ms                             ≤ 200ms ✓

2. Marcar NO           currentStatus           CriticalAlert
   DISPONIBLE          = UNAVAILABLE           .getEstado()
                                               == UNAVAILABLE ✓

3. Alerta              CriticalAlert           healthMonitor
   CRÍTICA             created                 .getAlertas()
                       registrado              .size() > 0 ✓

4. Auditable           Logs, Timestamps,       CriticalAlert
   (Bonus)             ID únicos               completa
```

---

## Patrones de Diseño Utilizados

### 1. **Health Check Pattern**
```
Thread dedicado ejecuta checks periodicamente
→ Detecta problemas sin impactar flujo principal
```

### 2. **Circuit Breaker Patrón (Básico)**
```
Estado: AVAILABLE/UNAVAILABLE
Transición: Automática tras detectar fallos
Recuperación: Manual (llamar a recuperar())
```

### 3. **Event-Driven Architecture**
```
Falla → Detección → Estado Change → Alerta Crítica
Cada paso genera eventos auditables
```

---

## Extensibilidad

```
Sistema Actual (1 servicio)
│
├─ Fácil agregar 2º servicio
├─ Fácil agregar 3º servicio
└─ Monitores totalmente independientes
   (Cada uno con su thread y estado)

Estructura soporta:
├─ Múltiples instancias de OrderService
├─ Múltiples instancias de HealthMonitor
├─ Diferentes configuraciones por monitor
└─ Agregación centralizada de alertas
```

---

## Garantías de Cumplimiento

```
┌─────────────────────────────────────────────────────┐
│ GARANTÍAS DEL SISTEMA                               │
│                                                     │
│ 1. DETECCIÓN EN TIEMPO                              │
│    └─ Máximo 150ms (incluso peor caso)             │
│    └─ Límite ASR: 200ms ✓                          │
│                                                     │
│ 2. CAMBIO DE ESTADO                                 │
│    └─ Atómico y verificable                        │
│    └─ Visible en getEstadoServicio()               │
│                                                     │
│ 3. ALERTA AUDITADA                                  │
│    └─ ID único                                     │
│    └─ Timestamp exacto                             │
│    └─ Contexto completo                            │
│    └─ Accesible en runtime                         │
│                                                     │
│ 4. RECUPERACIÓN                                     │
│    └─ Reset de contadores                         │
│    └─ Cambio de estado a AVAILABLE                │
│                                                     │
└─────────────────────────────────────────────────────┘
```

---

## 🎯 Conclusión Visual

**El sistema es simple pero cumple COMPLETAMENTE con el ASR:**

```
✅ Falla detectada en ≤150ms de los 200ms permitidos
✅ Servicio marcado como NO DISPONIBLE automáticamente
✅ Alerta crítica generada con contexto completo
✅ Todo es auditable y verificable en tiempo real
```

**Sin complejidad innecesaria. Solo lo esencial.**
