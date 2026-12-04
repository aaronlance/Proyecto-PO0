#!/bin/sh
# Uso: ./run.sh [demo|analyze|plugins|history|stats|clear|help] [opciones]
# Instala los módulos (sin pruebas) y ejecuta el launcher.
set -e
cd "$(dirname "$0")"
./mvnw -q -DskipTests install
./mvnw -q -pl launcher exec:java -Dexec.args="$*"
