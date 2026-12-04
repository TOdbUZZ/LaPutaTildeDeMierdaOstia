package servidor;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import crypto.FileManager;

/*
 * Persistencia en un JSON (usuarios.json). Son pocos datos, no hace falta BD.
 * Se carga al arrancar y se reescribe en cada alta. Todo synchronized porque
 * el HttpServer atiende peticiones en varios hilos.
 */
public class UsuarioRepositorio {

    private static final Type TIPO = new TypeToken<Map<String, Usuario>>() {}.getType();

    private final Path ficheroJson;
    private final String rutaBaseServidor;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();

    public UsuarioRepositorio(Path ficheroJson, String rutaBaseServidor) throws IOException {
        this.ficheroJson = ficheroJson;
        this.rutaBaseServidor = rutaBaseServidor;
        cargar();
    }

    private void cargar() throws IOException {
        if (Files.exists(ficheroJson)) {
            String json = Files.readString(ficheroJson, StandardCharsets.UTF_8);
            Map<String, Usuario> leidos = gson.fromJson(json, TIPO);
            if (leidos != null) usuarios.putAll(leidos);
        }
        System.out.println("Usuarios cargados: " + usuarios.size());
    }

    public synchronized Usuario buscar(String nombre) {
        return usuarios.get(nombre);
    }

    /** @return false si el usuario ya existe. */
    public synchronized boolean crear(Usuario u) throws IOException {
        if (usuarios.containsKey(u.usuario)) return false;
        usuarios.put(u.usuario, u);
        guardar();
        // Tu FileManager: carpeta del usuario en el servidor para sus archivos cifrados
        FileManager.crearCarpetaUsuario(rutaBaseServidor, u.usuario);
        return true;
    }

    // Escribe a un temporal y lo mueve: si el servidor se cae a medias no se corrompe el JSON
    private void guardar() throws IOException {
        Path tmp = ficheroJson.resolveSibling(ficheroJson.getFileName() + ".tmp");
        Files.writeString(tmp, gson.toJson(usuarios, TIPO), StandardCharsets.UTF_8);
        Files.move(tmp, ficheroJson, StandardCopyOption.REPLACE_EXISTING);
    }
}
