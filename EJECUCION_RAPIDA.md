# 🚀 GUÍA RÁPIDA DE EJECUCIÓN

## ⚡ Ejecución en 3 Pasos

### Paso 1: Verificar Java 21
```bash
java -version
```
Debe mostrar: `java version "21.x.x"` o superior

### Paso 2: Compilar (Opción A: Maven)
```bash
# Desde la carpeta del proyecto
mvn clean compile
```

### Paso 2 Alternativa (Opción B: Compilación Manual)
```bash
# Desde la carpeta del proyecto
javac -d target/classes -encoding UTF-8 src/main/java/com/vass/pedidos/*.java
```

### Paso 3: Ejecutar
```bash
# Opción A: Con Maven
mvn exec:java -Dexec.mainClass="com.vass.pedidos.SistemaDetectorFallos"

# Opción B: Comando directo
java -cp target/classes com.vass.pedidos.SistemaDetectorFallos

# Opción C: Usando JAR
mvn package
java -jar target/detector-fallos.jar
```

---

## 📊 Qué Pasará

Se ejecutará una prueba automática que:

1. **Estado Normal** (5 segundos)
   - Servicio crea 3 pedidos exitosamente
   - Monitor en funcionamiento

2. **Simulación de Falla** (1 segundo)
   - Se inyecta una falla en el servicio
   - Monitor detecta la falla en ~150ms
   - Se genera alerta crítica

3. **Validación de ASR**
   - Verifica: ¿Se detectó en ≤200ms? ✅
   - Verifica: ¿Se marcó como NO DISPONIBLE? ✅
   - Verifica: ¿Se generó alerta crítica? ✅

4. **Recuperación** (1 segundo)
   - Servicio se recupera
   - Monitor confirma disponibilidad

---

## ✅ Resultado Esperado

Verá en consola:

```
✅ ASR CUMPLIDO: Falla detectada en 151ms (máximo permitido: 200ms)
✅ Servicio marcado como: NO DISPONIBLE
✅ Alerta Crítica generada: ALERTA_1712250847523
✅ ASR CUMPLIDO: Sistema completamente funcional
✅ TODAS LAS DETECCIONES CUMPLEN EL ASR (≤200ms): true
```

---

## 🔍 Ficheros Principales

| Archivo | Descripción |
|---------|-------------|
| `SistemaDetectorFallos.java` | Punto de entrada - Ejecuta la prueba |
| `HealthMonitor.java` | 🎯 CRÍTICO - Detecta fallos en ≤200ms |
| `OrderService.java` | Servicio de pedidos que puede fallar |
| `CriticalAlert.java` | Genera y registra alertas |
| `ServiceStatus.java` | Estados del servicio |
| `README.md` | Documentación completa |

---

## 🛠️ Si Necesita Modificar Algo

### Cambiar tiempo máximo de detección (200ms)
Archivo: `HealthMonitor.java`
```java
private static final long MAX_DETECTION_TIME_MS = 200;  // ← Aquí
```

### Cambiar intervalo de health check (50ms)
```java
private static final long HEALTH_CHECK_INTERVAL_MS = 50;  // ← Aquí
```

### Cambiar umbral de fallos consecutivos (3)
```java
private static final int FAILURE_THRESHOLD = 3;  // ← Aquí
```

---

## 🐛 Problemas Comunes y Soluciones

### ❌ "command not found: mvn"
**Solución**: Instalar Maven o usar compilación manual (Paso 2B)

### ❌ "error: class, interface, or enum expected"
**Solución**: Usar compilador de Java 21: `java -version`

### ❌ "No se ve la alerta crítica"
**Solución**: Aumentar tiempo de espera en main de 500ms a 1000ms

### ❌ "Servicio no se marca como NO DISPONIBLE"
**Solución**: Disminuir `FAILURE_THRESHOLD` de 3 a 1 en HealthMonitor.java

---

## 📈 Evolución Futura

Después de validar el ASR básico, puede:

1. **Agregar más servicios**
2. **Implementar recuperación automática**
3. **Persistir alertas en base de datos**
4. **Crear dashboard de métricas**
5. **Integrar con sistemas de monitoreo reales (Prometheus, ELK)**

---

## ✨ Conclusión

Este sistema simple pero efectivo demuestra cómo validar un ASR crítico de forma clara y auditada.

¡Listo para ejecutar! 🚀
