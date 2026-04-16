#!/bin/sh
set -eu
# Writable uploads dir (matches APP_STORAGE_IMAGES_DIRECTORY / app.storage.images-directory).
# Runs as root once at container start so named volumes mounted root-owned become usable by spring.
UPLOAD_DIR="${APP_STORAGE_IMAGES_DIRECTORY:-/data/uploads/images}"
mkdir -p "$UPLOAD_DIR"
chown -R spring:spring "$UPLOAD_DIR"
exec runuser -u spring -- java -jar /app/app.jar "$@"
