# Arquitectura

## 1. Visión general

El sistema analiza texto y **cambia automáticamente el componente que lo procesa** según las condiciones.
Lo adaptativo está entre el *Monitor* y el *Plugin*: no cambia la aplicación, sustituye una implementación
que cumple el mismo contrato `Strategy<String, TextAnalysis>`.

```mermaid
flowchart LR
  A[1 Entrada<br/>texto + modo] --> B[2 Monitor<br/>latencia · rachas de fallo]
  B --> C{3 Reglas por prioridad}
  C -->|PrecisionMode| P3[precise · Scala]
  C -->|ExperimentalMode| P4[flaky · Java]
  C -->|HighLoad: texto grande o lento| P1[fast · Java]
  C -->|Default| P2[safe · Java]
  P1 & P2 & P3 & P4 --> D[4 Reflection<br/>cargado y validado al inicio]
  D --> E[5 Resultado TextAnalysis]
  E --> F[6 Registro<br/>decisión + motivo]
  F --> G[(7 JDBC H2<br/>+ JSON config)]
  P4 -. falla .-> P2
  G -. historial .-> B
```

## 2. Módulos Maven y dependencias

```mermaid
flowchart BT
  api[plugin-api]
  dom[domain] --> api
  pj[plugins-java] --> api
  ps[plugins-scala] --> api
  core[adaptive-core] --> dom
  core --> api
  per[persistence] --> dom
  launch[launcher] --> core
  launch --> per
  launch -. runtime .-> pj
  launch -. runtime .-> ps
```

| Módulo | Responsabilidad |
|---|---|
| `plugin-api` | Contrato Java: `Strategy`, `Context`, `Result`, `TextAnalysis`, `PluginInfo`, `AbstractTextStrategy` |
| `domain` | Entidades (`ExecutionRecord`, `Decision`, `Thresholds`), reglas de selección y el puerto `ExecutionRepository` |
| `plugins-java` | `FastStrategy`, `SafeStrategy`, `FlakyStrategy` |
| `plugins-scala` | `PreciseStrategy` (Scala 3) |
| `adaptive-core` | `PluginLoader` (Reflection), `MetricsMonitor`, `StrategySelector`, `AdaptiveEngine`, configuración JSON |
| `persistence` | `JdbcExecutionRepository` (CRUD con H2), `DbConfig` |
| `launcher` | `Main`, escenarios de demostración y consola |

**Regla clave:** `adaptive-core` depende solo de `plugin-api` y `domain`. Los plugins llegan únicamente
por nombre de clase (archivo `adaptive.json`) y se cargan con Reflection; en las pruebas entran con `scope=test`.

## 3. Diagrama de clases (UML)

```mermaid
classDiagram
direction TB

namespace plugin_api {
  class Strategy~I,O~ {
    <<interface>>
    +id() String
    +supports(Context) boolean
    +execute(I) Result~O~
  }
  class AbstractTextStrategy {
    <<abstract>>
    -String id
    +id() String
    +supports(Context) boolean
    +execute(String) Result~TextAnalysis~
    #analyze(String)* TextAnalysis
    #requireText(String)$ String
  }
  class Result~O~ {
    <<sealed interface>>
    +strategyId() String
    +elapsedMs() double
    +isSuccess() boolean
    +map(Function) Result~R~
  }
  class Context {
    <<record>>
    int textLength
    ProcessingMode mode
    MetricsSnapshot metrics
  }
  class MetricsSnapshot {
    <<record>>
    double avgLatencyMs
    int sampleSize
    Map failureStreaks
  }
  class TextAnalysis {
    <<record>>
    chars, words, lines, sentences
    topWords, readability, notes
  }
  class PluginInfo {
    <<annotation>>
    id, description, version, language
  }
}

namespace plugins {
  class FastStrategy
  class SafeStrategy
  class FlakyStrategy
  class PreciseStrategy {
    <<Scala 3>>
  }
}

namespace domain {
  class SelectionRule {
    <<interface>>
    +name() String
    +priority() int
    +evaluate(Context) Optional~Proposal~
  }
  class AbstractSelectionRule {
    <<abstract>>
    #applies(Context)* boolean
    #explain(Context)* String
  }
  class PrecisionModeRule
  class ExperimentalModeRule
  class HighLoadRule
  class DefaultRule
  class ExecutionRecord {
    <<record>>
  }
  class Decision {
    <<record>>
  }
  class ExecutionRepository {
    <<interface>>
    +save() +findById() +findAll()
    +findRecent() +findByStrategy()
    +update() +delete() +deleteAll()
  }
}

namespace adaptive_core {
  class AdaptiveEngine {
    +process(String, ProcessingMode) Outcome
    +addListener(ExecutionListener)
  }
  class StrategySelector {
    +select(Context, PluginRegistry) Decision
  }
  class MetricsMonitor {
    +record(ExecutionRecord)
    +snapshot() MetricsSnapshot
    +preload(Collection)
  }
  class PluginLoader {
    +load(String, String) LoadedPlugin
  }
  class PluginRegistry
  class ExecutionListener {
    <<functional interface>>
  }
  class AdaptiveConfig {
    <<record, JSON>>
  }
  class Outcome {
    <<record>>
  }
}

namespace persistence {
  class JdbcExecutionRepository
  class DbConfig {
    <<record>>
  }
}

Strategy <|.. AbstractTextStrategy
AbstractTextStrategy <|-- FastStrategy
AbstractTextStrategy <|-- SafeStrategy
AbstractTextStrategy <|-- FlakyStrategy
AbstractTextStrategy <|-- PreciseStrategy
AbstractTextStrategy ..> Result : produce
AbstractTextStrategy ..> TextAnalysis
Context --> MetricsSnapshot
SelectionRule <|.. AbstractSelectionRule
AbstractSelectionRule <|-- PrecisionModeRule
AbstractSelectionRule <|-- ExperimentalModeRule
AbstractSelectionRule <|-- HighLoadRule
AbstractSelectionRule <|-- DefaultRule
AdaptiveEngine *-- StrategySelector
AdaptiveEngine *-- MetricsMonitor
AdaptiveEngine *-- PluginRegistry
AdaptiveEngine o-- ExecutionListener
AdaptiveEngine ..> Outcome
StrategySelector o-- SelectionRule
StrategySelector ..> Decision
PluginRegistry o-- Strategy
PluginLoader ..> PluginInfo : lee por Reflection
PluginLoader ..> Strategy : instancia
PluginRegistry ..> PluginLoader
AdaptiveEngine ..> AdaptiveConfig : create()
MetricsMonitor ..> ExecutionRecord
ExecutionRepository <|.. JdbcExecutionRepository
JdbcExecutionRepository --> DbConfig
JdbcExecutionRepository ..> ExecutionRecord
```

## 4. Secuencia: petición con fallo y respaldo

```mermaid
sequenceDiagram
autonumber
actor U as Usuario
participant L as Main (launcher)
participant E as AdaptiveEngine
participant M as MetricsMonitor
participant S as StrategySelector
participant P as Strategy (Java o Scala)
participant R as ExecutionRepository (JDBC)

U->>L: analyze --text "..." --mode experimental
L->>E: process(text, mode)
E->>M: snapshot()
M-->>E: MetricsSnapshot (latencia, rachas)
E->>S: select(Context, registry)
S-->>E: Decision(flaky, regla ExperimentalMode)
E->>P: execute(text)  [flaky]
P-->>E: Failure("módulo experimental no disponible")
E->>M: record(fallo)
E->>R: save(fallo)  (vía ExecutionListener)
E->>P: execute(text)  [safe = respaldo]
P-->>E: Success(TextAnalysis)
E->>M: record(éxito)
E->>R: save(éxito)
E-->>L: Outcome(decision, result, attempts, fallbackUsed=true)
L-->>U: resultado + motivo + intentos
```

## 5. Decisiones de diseño

| Concepto exigido | Dónde está |
|---|---|
| Encapsulamiento | Campos `private final`, records inmutables, `Map.copyOf` / `List.copyOf` |
| Composición | `AdaptiveEngine` = `PluginRegistry` + `StrategySelector` + `MetricsMonitor` + `ExecutionListener`s |
| Herencia útil | `AbstractTextStrategy` (Template Method) y `AbstractSelectionRule` (Template Method) |
| Clase abstracta | `AbstractTextStrategy.analyze()` y `AbstractSelectionRule.applies()/explain()` |
| Interfaces | `Strategy`, `SelectionRule`, `ExecutionRepository`, `ExecutionListener` |
| Polimorfismo | El núcleo ejecuta `Strategy.execute()` sin saber si es Java o Scala |
| Genéricos | `Strategy<I,O>`, `Result<O>` sellado con `map`, `Optional<Strategy<String,TextAnalysis>>` |
| Colecciones | `LinkedHashMap`, `ArrayDeque` (ventana), `HashMap` (rachas), `CopyOnWriteArrayList` |
| Streams y lambdas | `MetricsMonitor.snapshot()`, `StrategySelector` (orden), `ExecutionRepository::save` como listener |
| Java moderno | `record`, `sealed interface`, `switch` con patrones, text blocks |
| Reflection | `PluginLoader`: `Class.forName`, modificadores, genéricos (`ParameterizedType`), `@PluginInfo`, constructor |
| Java ↔ Scala | `PreciseStrategy.scala` extiende la clase abstracta Java; Java lo invoca por el mismo contrato |
| Inversión de dependencias | `ExecutionRepository` en `domain`; la implementación JDBC vive en `persistence` |
| Observer | `AdaptiveEngine.addListener(...)` para consola/BD sin acoplar el núcleo |

## 6. Métricas, reglas y escenarios

**Métricas:** (1) tamaño del texto, (2) latencia media reciente, (3) racha de fallos por componente.

| Prioridad | Regla | Condición | Componente |
|---|---|---|---|
| 10 | `PrecisionMode` | modo precisión y texto ≤ `maxPreciseChars` | `precise` (Scala) |
| 20 | `ExperimentalMode` | modo experimental | `flaky` |
| 30 | `HighLoad` | texto > `largeTextChars` **o** latencia > `highLatencyMs` | `fast` |
| 100 | `Default` | siempre | `safe` |

Además, antes de aceptar cualquier propuesta el selector descarta el componente si está **en cuarentena**
(≥ `maxFailureStreak` fallos seguidos), si no está registrado o si `supports(ctx)` es falso.
Si el componente elegido falla, el motor ejecuta el de respaldo (`fallbackStrategy`) en la misma petición.

| Escenario | Entrada | Resultado esperado |
|---|---|---|
| 1 | Texto corto, modo normal | `safe` (regla Default) |
| 2 | Texto de 250 000 caracteres | `fast` (regla HighLoad) |
| 3 | Modo precisión | `precise` en Scala (regla PrecisionMode) |
| 4 | Modo experimental ×3 | `flaky` falla → respaldo `safe`; tras 2 fallos queda en cuarentena y se elige `safe` directamente |

## 7. Persistencia y configuración

* Tabla `executions` (`db/schema.sql`): componente, modo, tamaño, ms, éxito, motivo, error, fecha.
* Al arrancar `analyze`, el monitor se **reconstruye desde el historial** (`preload`): el sistema recuerda qué plugins fallaron.
* Credenciales por `DB_URL`, `DB_USER`, `DB_PASSWORD` (variables de entorno o `.env` local ignorado por git; ver `.env.example`).
* `config/adaptive.json`: plugins, enrutamiento de reglas y umbrales; se cambia sin recompilar (`--config`).

## 8. Cómo agregar un plugin

1. Crear una clase pública con constructor sin argumentos que extienda `AbstractTextStrategy` (o implemente `Strategy<String, TextAnalysis>`).
2. Anotarla con `@PluginInfo(id = "...")` (el id debe coincidir con `id()`).
3. Declararla en `adaptive.json` → `plugins`. No se toca el núcleo.
