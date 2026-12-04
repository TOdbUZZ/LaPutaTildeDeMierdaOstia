package utils;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Carpeta base de los datos (usuarios.json, servidor_datos, Descifrados, certs).
 * En desarrollo es la carpeta actual; la version instalada la fija con -Dgaleria.datos.
 */
public final class Rutas {
    private Rutas() {}

    public static Path base() {
        return Paths.get(System.getProperty("galeria.datos", "."));
    }

    public static Path resolver(String relativa) {
        return base().resolve(relativa);
    }
}
