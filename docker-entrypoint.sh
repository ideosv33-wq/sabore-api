#!/bin/sh
set -eu
# El administrador inicial (admin@sabore.com) se crea al arrancar la app si la BD está vacía
# (AdministradorInitializer); no se inserta desde este script.
# Writable uploads dir (matches APP_STORAGE_IMAGES_DIRECTORY / app.storage.images-directory).
# Runs as root once at container start so named volumes mounted root-owned become usable by spring.
UPLOAD_DIR="${APP_STORAGE_IMAGES_DIRECTORY:-/data/uploads/images}"
mkdir -p "$UPLOAD_DIR"
chown -R spring:spring "$UPLOAD_DIR"
# Heap relativo a la RAM del contenedor (mem_limit en docker-compose.yml) para evitar
# que la JVM sobreestime la memoria disponible y sea OOM-killed. Overridable con JAVA_MEM_OPTS.
JAVA_MEM_OPTS="${JAVA_MEM_OPTS:--XX:MaxRAMPercentage=75.0}"
# shellcheck disable=SC2086  # word-splitting intencional: JAVA_MEM_OPTS puede traer varios flags.
exec su-exec spring java $JAVA_MEM_OPTS -jar /app/app.jar "$@"
