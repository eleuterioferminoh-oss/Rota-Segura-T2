#!/bin/bash
set -e
cd "$(dirname "$0")"
echo ">>> Compilando projeto..."
mkdir -p out
javac -encoding UTF-8 -d out -sourcepath src/main/java $(find src/main/java -name "*.java")
echo ">>> Compilacao concluida."
echo ">>> Iniciando interface Swing..."
CLASSPATH="out"
if [ -n "${MYSQL_CONNECTOR_JAR:-}" ]; then
    if [ ! -f "$MYSQL_CONNECTOR_JAR" ]; then
        echo "ERRO: MYSQL_CONNECTOR_JAR aponta para um arquivo inexistente: $MYSQL_CONNECTOR_JAR" >&2
        exit 1
    fi
    CLASSPATH="$CLASSPATH:$MYSQL_CONNECTOR_JAR"
fi
java -cp "$CLASSPATH" com.rotasegura.main.MainGUI
