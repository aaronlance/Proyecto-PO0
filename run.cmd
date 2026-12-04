@echo off
cd /d "%~dp0"
call mvnw.cmd -q -DskipTests install || exit /b 1
call mvnw.cmd -q -pl launcher exec:java -Dexec.args="%*"
