package crypto;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

// Parametros necesarios para este metodo:
//
//      String (ruta del servido)
//      String (ID del usuario)
//

// El metodo devolvera la ruta q acaba de crear

// Se usara la libreria de IOException ya q contiene subclases de errores
//      Permisos: AccessDeniedException
//      Ruta no existe: NoSuchFileException
//      Carpeta existente: FileAlreadyExistsException
// Se usaran blouqes try-catch para lograr implementar los errores anteriores

public class FileManager {

    // Nota: la ruta debe ser un string y no un tipo path ya q sino Paths.get no
    // puede unir la ruta base y el id del usuario al no ser ambas tipo String

    public static Path crearCarpetaUsuario(String rutaBaseServidor, String idUsuario) throws IOException {

        Path carpetaUsuarioPath = Paths.get(rutaBaseServidor, idUsuario);

        // El metodo createDirectories no realizara ninguna accion si la carpeta ya
        // existe. Es por eso q no ponemos el if(!File.exist(...))

        Files.createDirectories(carpetaUsuarioPath);

        return carpetaUsuarioPath;

    }

    public static void copiarArchivos(Path archivoOriginalPath, Path archivoCopiaPath) throws IOException {

        // Pongo el try con parentesis para abrir el InputStream y el OutputStream y asi
        // asegurarme de q se cierra siemrep al termianr
        // Podria abrirlo antes del bucle y cerrarlos despues pero esto es mas eficiente

        try (FileInputStream archivoOriginalInputStream = new FileInputStream(archivoOriginalPath.toFile());
                FileOutputStream archivoCopiaOutputStream = new FileOutputStream(archivoCopiaPath.toFile());) {

            byte[] buffer = new byte[8192];
            // El resultado q me de tendra q ser distinto de -1 porq si me sale eso
            // signifcia q el archivo ya no tiene nada mas q leer

            int bytesLeidos;

            while ((bytesLeidos = archivoOriginalInputStream.read(buffer)) != -1) {

                archivoCopiaOutputStream.write(buffer, 0, bytesLeidos);

            }
        }

    }
}
