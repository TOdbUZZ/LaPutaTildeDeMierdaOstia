#!/bin/bash
# Certificado autofirmado con OpenSSL (suficiente para la práctica)
set -e
cd "$(dirname "$0")"
openssl req -x509 -newkey rsa:2048 -nodes -days 365 \
  -keyout clave.pem -out cert.pem \
  -subj "/CN=localhost" \
  -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"

# Java necesita un keystore: empaquetamos clave + certificado en PKCS12
openssl pkcs12 -export -in cert.pem -inkey clave.pem \
  -out servidor.p12 -name servidor -passout pass:changeit

# Truststore para el CLIENTE (para que confíe en este certificado autofirmado)
rm -f cliente-truststore.p12
keytool -importcert -noprompt -alias servidor -file cert.pem \
  -keystore cliente-truststore.p12 -storetype PKCS12 -storepass changeit

echo "Listo: servidor.p12 (servidor) y cliente-truststore.p12 (cliente)"
