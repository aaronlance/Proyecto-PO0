# Procesador de texto adaptable

Aplicación **Java 21** que analiza texto y **cambia automáticamente de componente** (Java ↔ Scala 3) según
el tamaño de la entrada, la latencia reciente y los fallos previos. Los componentes se descubren, validan y
crean con **Java Reflection**, y cada decisión se guarda por **JDBC** con su motivo.

```
Entrada → Monitor → Reglas → Plugin (Java A | Java B | Scala C) → Resultado → Registro → JDBC + JSON
```

| Componente | Lenguaje | Para qué |
|---|---|---|
| `fast` | Java | Textos grandes o sistema lento: una sola pasada |
| `safe` | Java | Uso normal y **respaldo**: sanea y limita la entrada |
| `precise` | **Scala 3** | Modo precisión: top de palabras, legibilidad Fernández-Huerta, riqueza léxica |
| `flaky` | Java | Experimental que siempre falla (demuestra respaldo y cuarentena) |

## Requisitos

* **JDK 21** (`java -version` debe indicar 21; el build lo exige con maven-enforcer)
* Nada más: Maven 3.9 y Scala 3.3.4 se descargan solos con `./mvnw`

## Compilar, probar y ejecutar

```bash
./mvnw clean verify            # compila Java+Scala, 400+ pruebas JUnit 5 y cobertura JaCoCo
./run.sh demo                  # instala e inicia los 4 escenarios   (Windows: run.cmd demo)
```

Comandos del launcher (`./run.sh <comando>`):

| Comando | Qué hace |
|---|---|
| `demo` | Ejecuta los escenarios con una base en memoria |
| `analyze --text "..." [--mode normal\|precision\|experimental]` | Analiza un texto (también `--file ruta.txt`) y guarda la ejecución |
| `plugins` | Lista los plugins descubiertos por Reflection |
| `history [--limit N]` / `stats` / `clear` | Consulta o limpia el historial (CRUD JDBC) |

Opciones comunes: `--config otro.json`, `--env otro.env`.
También: `./mvnw -q -pl launcher exec:java -Dexec.args="demo"` (tras `./mvnw install -DskipTests`).

## Configuración y credenciales

* `config/adaptive.json`: plugins, enrutamiento de reglas y umbrales (sin recompilar).
* Base de datos: copie `.env.example` a `.env` (ignorado por git). Sin `.env` se usa H2 local en `./data/`.
  **Nunca** suba contraseñas a GitHub.

## Documentación

* `docs/architecture.md`: arquitectura, UML (Mermaid), secuencia, reglas y escenarios.
* `docs/diagrams/`: fuentes `.mmd` de cada diagrama.
* `doxygen Doxyfile` → `docs/doxygen/html/index.html` (requiere Doxygen + Graphviz).
* `db/schema.sql`: esquema de la base.
* Pruebas: `*/target/surefire-reports/`; cobertura: `*/target/site/jacoco/index.html`.

## Estructura

```
procesador-texto/
├── plugin-api/      contrato Java (Strategy, Context, Result, AbstractTextStrategy)
├── domain/          entidades, reglas de adaptación y puerto del repositorio
├── adaptive-core/   monitor, selector, motor y PluginLoader (Reflection)
├── plugins-java/    FastStrategy, SafeStrategy, FlakyStrategy
├── plugins-scala/   PreciseStrategy.scala
├── persistence/     JDBC + H2 (CRUD)
├── launcher/        Main y escenarios
├── config/ db/ docs/ .github/
└── pom.xml · mvnw · mvnw.cmd · Doxyfile · .env.example
```

## Flujo de trabajo del equipo (GitHub)

* Un **issue** por tarea (plantilla en `.github/ISSUE_TEMPLATE`), rama `feat/…`, **pull request** pequeño con la
  plantilla y **una revisión de otro integrante** antes de fusionar. CI (`.github/workflows/ci.yml`) corre `./mvnw clean verify`.
* Commits convencionales: `feat:`, `fix:`, `test:`, `docs:`, `refactor:`.
* Mínimos por integrante: 2 PR sustanciales, 2 revisiones útiles, issues propios con pruebas.

### Reparto sugerido

| Rol | Módulos / entregables |
|---|---|
| 1 | `plugin-api`, `domain` (reglas), UML y `docs/` |
| 2 | `plugins-java` y sus pruebas |
| 3 | `PluginLoader`, `plugins-scala`, configuración JSON |
| 4 | `MetricsMonitor`, `StrategySelector`, `persistence`, escenarios |

## Ideas siguientes

Más plugins (limpiador, detección de idioma por stopwords), reglas configurables desde JSON, exportar métricas a CSV.
