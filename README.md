# 🚨 Sistema Detector de Fallos - Validación de ASR

## 📋 Resumen Ejecutivo

Este proyecto implementa un **sistema simple y directo** para validar el siguiente **Atributo de Calidad (ASR)**:

> **"Ante una falla del servicio de creación de pedidos, el sistema debe identificar la falla en un máximo de 200 ms, marcar el servicio como no disponible y generar una alerta crítica."**

El sistema es **intencionalmente simple**, utiliza **Java 21 puro** sin dependencias externas complejas, y permite validar de manera clara cómo el arquitecto/equipo cumple con los requisitos no funcionales.

---

## 🏗️ Arquitectura del Sistema

```
┌─────────────────────────────────────────────────────────┐
│                                                           │
│  CLIENTE / TEST (SistemaDetectorFallos.main())          │
│                                                           │
└────────────────────┬────────────────────────────────────┘
                     │
                     ├─────────► OrderService
                     │           ├─ Simula creación de pedidos
                     │           ├─ Puede fallar bajo demanda
                     │           └─ Estado: disponible/fallando
                     │
                     ├─────────► HealthMonitor (CRÍTICO)
                     │           ├─ Thread dedicado
                     │           ├─ Health checks cada 50ms
                     │           ├─ Detecta fallos en ≤200ms
                     │           ├─ Marca estado como NO DISPONIBLE
                     │           └─ Genera alertas críticas
                     │
                     └─────────► CriticalAlert
                                 ├─ Registra eventos críticos
                                 ├─ Timestamped
                                 └─ Auditable
```

---

## 📦 Estructura del Proyecto

```
Proyecto U/
├── src/
│   ├── main/java/com/vass/pedidos/
│   │   ├── SistemaDetectorFallos.java      ← MAIN - Prueba del ASR
│   │   ├── OrderService.java                ← Servicio de pedidos
│   │   ├── HealthMonitor.java               ← Monitor de salud (CRÍTICO)
│   │   ├── CriticalAlert.java               ← Sistema de alertas
│   │   ├── ServiceStatus.java               ← Estados del servicio
│   │   └── ServiceUnavailableException.java ← Excepción custom
│   └── test/java/
├── logs/                                     ← Directorio para logs
├── pom.xml                                   ← Configuración Maven
└── README.md                                 ← Este archivo
```

---

## 🎯 Componentes Principales

### 1. **OrderService** - Servicio de Creación de Pedidos

**Responsabilidad**: Simula la creación de pedidos y puede fallar bajo comando.

```java
OrderService orderService = new OrderService("ServicioPedidos-v1");

// Crear pedido (funciona si el servicio está disponible)
String resultado = orderService.crearPedido("PED-001");

// Simular falla (para pruebas)
orderService.simularFalla();

// Recuperarse de la falla
orderService.recuperar();
```

**Características**:
- Simula latencia de 50ms en procesamiento normal
- Lanza `ServiceUnavailableException` cuando falla
- Permite activar/desactivar fallos bajo demanda

---

### 2. **HealthMonitor** - Monitor de Salud (COMPONENTE CRÍTICO)

**Responsabilidad**: Detectar fallos del servicio **en máximo 200ms** según el ASR.

```java
HealthMonitor monitor = new HealthMonitor(orderService);
monitor.iniciar();  // Inicia thread de monitoreo

// El monitor ejecuta continuamente:
// 1. Health checks cada 50ms
// 2. Detecta fallos
// 3. Cuenta fallos consecutivos (≥3 fallos = marcar NO DISPONIBLE)
// 4. Genera alertas críticas
// 5. Registra eventos
```

**Parámetros Configurables**:
- `MAX_DETECTION_TIME_MS`: 200ms (del ASR)
- `HEALTH_CHECK_INTERVAL_MS`: 50ms (checks cada 50ms)
- `FAILURE_THRESHOLD`: 3 (fallos consecutivos antes de marcar como NO DISPONIBLE)

**Timeline de Detección**:
```
t=0ms    : Falla comienza
t=0-50ms : Health check 1 detecta falla
t=50-100ms: Health check 2 detecta falla (2 fallos consecutivos)
t=100-150ms: Health check 3 detecta falla (3 fallos = umbral alcanzado)
t=150ms  : ALERTA CRÍTICA GENERADA (dentro de 200ms ✅)
           Estado marcado como NO DISPONIBLE
           Alerta registrada
```

---

### 3. **CriticalAlert** - Sistema de Alertas

**Responsabilidad**: Registrar eventos críticos con información auditada.

```java
CriticalAlert alerta = new CriticalAlert(
    "FALLA_SERVICIO_PEDIDOS",
    "El servicio no responde",
    tiempoDeteccionMs,
    ServiceStatus.UNAVAILABLE
);
alerta.registrar();  // Imprime información formateada
```

**Información Registrada**:
- ID único de alerta
- Timestamp preciso
- Tiempo de detección
- Estado del servicio
- Mensaje descripitivo

---

### 4. **ServiceStatus** - Estados de Disponibilidad

```java
enum ServiceStatus {
    AVAILABLE,      // ✓ Funcionando
    UNAVAILABLE,    // ✗ Falla detectada
    DEGRADED        // ⚠️ Funcionamiento reducido (futuro)
}
```

---

## ✅ Validación del ASR

El ASR especifica **3 requisitos** que deben cumplirse:

### ✅ 1. **Identificar la falla en máximo 200ms**
```
- HealthMonitor inicia health checks cada 50ms
- Después de 3 verificaciones fallidas (≤150ms), genera alerta
- Tiempo de detección: ≤200ms ✓
```

### ✅ 2. **Marcar el servicio como NO DISPONIBLE**
```
- HealthMonitor.marcarNoDisponible() actualiza estado
- ServiceStatus pasa a UNAVAILABLE
- Visible en healthMonitor.getEstadoServicio()
```

### ✅ 3. **Generar una alerta crítica**
```
- CriticalAlert es creada automáticamente
- Se registra timestamp, duración, contexto
- Se imprime en System.err (canal de alertas)
- Se almacena en lista de alertas para auditoría
```

---

## 🚀 Cómo Usar

### **Opción 1: Desde Maven (Recomendado)**

```bash
# Compilar
mvn clean compile

# Ejecutar
mvn exec:java -Dexec.mainClass="com.vass.pedidos.SistemaDetectorFallos"
```

### **Opción 2: Compilar y Ejecutar Manual**

```bash
# Compilar
javac -d target/classes src/main/java/com/vass/pedidos/*.java

# Ejecutar
java -cp target/classes com.vass.pedidos.SistemaDetectorFallos
```

### **Opción 3: Como JAR**

```bash
# Construir JAR
mvn clean package

# Ejecutar
java -jar target/detector-fallos.jar
```

---

## 📊 Ejemplo de Salida

```
================================================================================
PRUEBA DEL ASR: DETECCIÓN DE FALLOS EN SERVICIO DE PEDIDOS
================================================================================

✓ Monitor de Salud iniciado para: ServicioPedidos-v1
  • Intervalo de chequeo: 50ms
  • Tiempo máximo de detección: 200ms
  • Umbral de fallos: 3

--- FASE 1: ESTADO NORMAL ---
Servicio funcionando correctamente...
✓ Pedido PED-1 creado exitosamente por ServicioPedidos-v1
✓ Pedido PED-2 creado exitosamente por ServicioPedidos-v1
✓ Pedido PED-3 creado exitosamente por ServicioPedidos-v1

--- FASE 2: SIMULACIÓN DE FALLA ---
⏱️  Iniciando falla del servicio...
⚠️  FALLA SIMULADA: El servicio ServicioPedidos-v1 comenzó a fallar
⏳ Esperando detección de falla (máximo 200ms según ASR)...
⚠️  Health Check FALLIDO (intento 1)
   Tiempo de detección: 2ms (límite: 200ms)
⚠️  Health Check FALLIDO (intento 2)
   Tiempo de detección: 1ms (límite: 200ms)
⚠️  Health Check FALLIDO (intento 3)
   Tiempo de detección: 1ms (límite: 200ms)

================================================================================
🚨 ALERTA CRÍTICA GENERADA
================================================================================
[ALERTA CRÍTICA] ID: ALERTA_1712250847523 | Tipo: FALLA_SERVICIO_PEDIDOS | 
Timestamp: 2026-04-04 14:47:27.523 | Tiempo Detección: 151 ms | 
Estado: NO DISPONIBLE | Mensaje: El servicio ServicioPedidos-v1 no está 
respondiendo correctamente

✅ ASR CUMPLIDO: Falla detectada en 151ms (máximo permitido: 200ms)
✅ Servicio marcado como: NO DISPONIBLE
✅ Alerta Crítica generada: ALERTA_1712250847523
================================================================================

--- FASE 3: ANÁLISIS DE RESULTADOS ---
Estado del servicio: NO DISPONIBLE
✅ Servicio marcado correctamente como NO DISPONIBLE
Alertas críticas generadas: 1
✅ Se generaron alertas críticas correctamente
   - ALERTA_1712250847523 (151ms)

RESULTADO FINAL DEL ASR:
✅ ASR CUMPLIDO: Sistema completamente funcional

--- FASE 4: RECUPERACIÓN DEL SERVICIO ---
Recuperando servicio...
✓ RECUPERACIÓN: El servicio ServicioPedidos-v1 se ha recuperado después de 520ms

Estado después de recuperación: DISPONIBLE

--- REPORTE FINAL ---
Tiempo máximo de detección permitido: 200ms
Intervalo de salud check: 50ms
Total de alertas críticas: 1
Tiempo mínimo de detección: 151ms
Tiempo máximo de detección: 151ms

✅ TODAS LAS DETECCIONES CUMPLEN EL ASR (≤200ms): true

================================================================================
PRUEBA COMPLETADA
================================================================================
```

---

## 🔧 Extensiones Posibles

El sistema es simple pero extensible. Aquí están algunas mejoras que se pueden agregar:

### 1. **Multiple Servicios**
```java
HealthMonitor monitor1 = new HealthMonitor(service1);
HealthMonitor monitor2 = new HealthMonitor(service2);
// Monitorear múltiples servicios simultáneamente
```

### 2. **Persistencia de Alertas**
```java
// Guardar alertas en archivo
for (CriticalAlert alerta : monitor.getAlertas()) {
    guardarEnArchivo(alerta);
}
```

### 3. **Métricas Avanzadas**
- Tiempo promedio de recuperación
- Tasa de falsos positivos
- Correlación entre fallos
- Dashboard de salud

### 4. **Recuperación Automática**
- Auto-restart del servicio
- Circuit breaker pattern
- Fallback a servicio secundario

### 5. **Logging Estructurado**
- Integrar con SLF4J/Logback
- JSON logs para análisis

---

## 📐 Decisiones de Diseño

### ¿Por qué 200ms?
- Requisito del ASR
- Suficiente para latencia de red + procesamiento
- Health checks cada 50ms aseguran cumplimiento

### ¿Por qué threshold de 3 fallos?
- Evita falsos positivos por latencia temporal
- 3 × 50ms = 150ms, dentro del límite de 200ms
- Configurable según necesidades

### ¿Por qué thread separado?
- No bloquea el flujo principal
- Monitoreo continuo e independiente
- Simula sistemas reales (que tienen componentes async)

### ¿Por qué Java puro?
- Fácil de entender y modificar
- No hay "magia" de frameworks
- Enfoque en lo esencial
- Compatible con Java 21+

---

## 🧪 Escenarios de Prueba

### Escenario 1: Detección Rápida (ACTUAL)
- Servicio falla
- Monitor detecta en ~150ms
- ASR cumplido ✅

### Escenario 2: Falla Intermitente
```java
// Agregar en SistemaDetectorFallos
for (int i = 0; i < 5; i++) {
    orderService.simularFalla();
    Thread.sleep(300);
    orderService.recuperar();
    Thread.sleep(500);
}
```

### Escenario 3: Carga Alta
```java
// Agregar en SistemaDetectorFallos (múltiples threads creando pedidos)
ExecutorService executor = Executors.newFixedThreadPool(10);
for (int i = 0; i < 100; i++) {
    executor.submit(() -> {
        try {
            orderService.crearPedido("PED-" + UUID.randomUUID());
        } catch (ServiceUnavailableException e) {
            // Manejar
        }
    });
}
```

---

## 📝 Requisitos

- **Java**: 21 o superior
- **Maven**: 3.8+ (opcional, si se usa Maven)
- **Sistema Operativo**: Windows, Linux, macOS

---

## 📋 Requisitos No Funcionales (ASR) Cumplidos

| Requisito | Estado | Evidencia |
|-----------|--------|-----------|
| Detección en ≤200ms | ✅ | Health checks cada 50ms, alerta en ~150ms |
| Marcar como NO DISPONIBLE | ✅ | `ServiceStatus.UNAVAILABLE` asignado |
| Generar alerta crítica | ✅ | `CriticalAlert` creada y registrada |
| Auditable | ✅ | ID único, timestamp, contexto completo |
| Escalable | ✅ | Múltiples monitores independientes |

---

## 🐛 Troubleshooting

### **Problema: "No se compila"**
```bash
# Verificar versión de Java
java -version

# Debe ser Java 21+
# Si no, instalar Java 21
```

### **Problema: "El monitor no detecta la falla"**
- Aumentar duración de espera en main: `Thread.sleep(1000)`
- Verificar que `healthMonitor.iniciar()` se ejecutó

### **Problema: "Falla no se marca como NO DISPONIBLE"**
- Aumentar `FAILURE_THRESHOLD` en HealthMonitor
- O disminuir `HEALTH_CHECK_INTERVAL_MS`

---

## 📞 Contacto / Soporte

Este es un proyecto de validación de ASR simple. Para modificaciones contactar al equipo de arquitectura.

---

## 📄 Licencia

Proyecto educativo - Libre para uso y modificación.

---

## 🎓 Conclusión

Este sistema demuestra de forma **clara, simple y auditada** cómo validar un ASR crítico:

✅ **Detección rápida** de fallos (≤200ms)  
✅ **Cambio de estado** del servicio  
✅ **Generación de alertas** críticas  
✅ **Auditable y escalable**  

El código es fácil de entender, modificar y usar como base para sistemas más complejos.
