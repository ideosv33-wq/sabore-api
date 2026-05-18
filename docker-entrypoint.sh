#!/bin/sh
set -eu
# El administrador inicial (admin@sabore.com) se crea al arrancar la app si la BD está vacía
# (AdministradorInitializer); no se inserta desde este script.
# Writable uploads dir (matches APP_STORAGE_IMAGES_DIRECTORY / app.storage.images-directory).
# Runs as root once at container start so named volumes mounted root-owned become usable by spring.
UPLOAD_DIR="${APP_STORAGE_IMAGES_DIRECTORY:-/data/uploads/images}"
mkdir -p "$UPLOAD_DIR"
chown -R spring:spring "$UPLOAD_DIR"
exec su-exec spring java -jar /app/app.jar "$@"
