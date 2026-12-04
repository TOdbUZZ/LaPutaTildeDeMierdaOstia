@echo off
REM Alternativa para Windows (solo necesita Java: usa keytool, no OpenSSL).
REM Ejecutar desde la carpeta del proyecto:  certs\generar-certificado.bat
cd /d "%~dp0"
del servidor.p12 cert.pem cliente-truststore.p12 2>nul
keytool -genkeypair -alias servidor -keyalg RSA -keysize 2048 -validity 365 -dname "CN=localhost" -ext "san=dns:localhost,ip:127.0.0.1" -keystore servidor.p12 -storetype PKCS12 -storepass changeit -keypass changeit
keytool -exportcert -alias servidor -keystore servidor.p12 -storepass changeit -rfc -file cert.pem
keytool -importcert -noprompt -alias servidor -file cert.pem -keystore cliente-truststore.p12 -storetype PKCS12 -storepass changeit
echo Listo: servidor.p12 (servidor) y cliente-truststore.p12 (cliente)
