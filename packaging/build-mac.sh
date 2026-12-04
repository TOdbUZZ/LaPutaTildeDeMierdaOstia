#!/bin/bash
# Genera GaleriaSecreta-1.0.dmg (requiere JDK 21). Hay que ejecutarlo en un Mac.
set -e
cd "$(dirname "$0")/.."
mvn -q -DskipTests clean package
rm -rf dist
jpackage --type dmg --name GaleriaSecreta --app-version 1.0 \
  --input target --main-jar GaleriaSecreta.jar --main-class secretgallery.Instalada \
  --icon packaging/icono.icns --dest dist \
  --java-options "-Dfile.encoding=UTF-8"
echo "Listo: dist/GaleriaSecreta-1.0.dmg"
