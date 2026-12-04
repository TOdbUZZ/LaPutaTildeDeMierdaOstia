# Instaladores de Galería Secreta

La versión instalada arranca el servidor HTTPS dentro de la propia app: **doble clic y listo**.
Los datos (usuarios, archivos cifrados, descifrados, log `galeria.log`) van a `~/GaleriaSecreta`.

## Cómo generarlos
- **Automático (recomendado):** sube el proyecto a GitHub → pestaña *Actions* → *Instaladores* → *Run workflow*.
  Descarga el `.exe` (Windows) y los `.dmg` (Apple Silicon e Intel) desde *Artifacts*.
- **A mano:** en Windows `packaging\build-windows.bat` (JDK 21 + WiX 3); en Mac `packaging/build-mac.sh` (JDK 21).

## Avisos
- Instaladores sin firmar: Windows SmartScreen → "Más información → Ejecutar de todas formas";
  Mac → clic derecho sobre la app → *Abrir*.
- El certificado autofirmado incluido caduca el 30/11/2027 (regenerar con `certs/generar-certificado.sh`
  y copiar los .p12 a `src/main/resources/certs`).
