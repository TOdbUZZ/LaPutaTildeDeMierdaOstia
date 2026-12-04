package api;

import java.io.FileInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyStore;
import java.time.Duration;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import com.google.gson.Gson;

/*
 * Mensajero HTTPS con el servidor.
 *  - El certificado del servidor es autofirmado: el cliente confia en el que esta en
 *    certs/cliente-truststore.p12 (lo genera certs/generar-certificado.sh).
 *  - Registro y login envian JSON. El login guarda el token JWT en SesionCliente.
 *  - Las peticiones siguientes usan el token: enviarAutenticado(...).
 */
public class conexionCliente {

    private static final String BASE_URL = System.getProperty("servidor.url", "https://localhost:8443");
    private static final String TRUSTSTORE = "certs/cliente-truststore.p12";
    private static final String TRUSTSTORE_PASS = "changeit";

    private static final HttpClient CLIENTE = crearCliente();
    private final Gson gson = new Gson();

    // Mensaje del servidor (o del error de conexion) para enseñarlo en la interfaz
    private String ultimoMensaje = "";

    public String getUltimoMensaje() {
        return ultimoMensaje;
    }

    private static HttpClient crearCliente() {
        HttpClient.Builder b = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5));
        try {
            KeyStore ts = KeyStore.getInstance("PKCS12");
            try (FileInputStream in = new FileInputStream(utils.Rutas.resolver(TRUSTSTORE).toFile())) {
                ts.load(in, TRUSTSTORE_PASS.toCharArray());
            }
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(ts);
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(null, tmf.getTrustManagers(), null);
            b.sslContext(ssl);
        } catch (Exception e) {
            System.out.println("No se pudo cargar " + TRUSTSTORE + " (" + e.getMessage()
                    + "). Ejecuta certs/generar-certificado.sh desde la carpeta del proyecto.");
        }
        return b.build();
    }

    /** POST /registro */
    public RespuestaServidor enviarDatosRegistro(String usuario, String claveLogin, String clavePub, String clavePriv) {
        RegistroRequest datos = new RegistroRequest(usuario, claveLogin, clavePub, clavePriv);
        return enviar("/registro", gson.toJson(datos), null);
    }

    /** POST -> login paso 1 (sin código 2FA aún) */
    public RespuestaServidor enviarPaso1Login(String usuario, String claveLogin) {
        LoginRequest datos = new LoginRequest(usuario, claveLogin);
        return enviar("/login", gson.toJson(datos), null);
    }

    /** POST -> login paso 2 (con código 2FA de 6 dígitos) */
    public RespuestaServidor enviarLoginCompleto(LoginRequest datos) {
        return enviar("/login", gson.toJson(datos), null);
    }

    public RespuestaServidor enviarAutenticado(String ruta, String json) {
        if (!SesionCliente.haySesion()) {
            ultimoMensaje = "No hay sesión iniciada";
            return null;
        }
        return enviar(ruta, json, SesionCliente.getToken());
    }

    private RespuestaServidor enviar(String ruta, String json, String token) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + ruta))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json));
            if (token != null) {
                b.header("Authorization", "Bearer " + token);
            }
            HttpResponse<String> resp = CLIENTE.send(b.build(), HttpResponse.BodyHandlers.ofString());

            RespuestaServidor r;
            try {
                r = gson.fromJson(resp.body(), RespuestaServidor.class);
            } catch (Exception e) {
                r = null;
            }
            if (r == null) {
                r = new RespuestaServidor();
                r.mensaje = "Respuesta inesperada (código " + resp.statusCode() + ")";
            }
            r.ok = r.ok && resp.statusCode() == 200;
            ultimoMensaje = r.mensaje;
            return r;
        } 
        catch (Exception e) {
            ultimoMensaje = "No se pudo conectar con el servidor: " + e.getMessage();
            return null;
        }
    }

    public boolean subirArchivo(String nombre, String contenidoBase64, String claveAesCifrada) {
        return subirArchivo(nombre, contenidoBase64, claveAesCifrada, null);
    }

    public boolean subirArchivo(String nombre, String contenidoBase64, String claveAesCifrada, String firma) {
        RespuestaServidor r = enviarAutenticado("/archivos/subir",
                gson.toJson(new subirArchivoRequest(nombre, contenidoBase64, claveAesCifrada, firma)));
        return r != null && r.ok;
    }

    public java.util.List<informacionArchivo> listarArchivos() {
        RespuestaServidor r = enviarAutenticado("/archivos/listar", "{}");
        return (r != null && r.ok && r.archivos != null) ? r.archivos : new java.util.ArrayList<>();
    }

    public RespuestaServidor descargarArchivo(String nombreArchivo) {
        return enviarAutenticado("/archivos/descargar",
                gson.toJson(new informacionArchivo(nombreArchivo, "")));
    }

    public String obtenerClavePublicaUsuario(String usuarioDestino) {
        RespuestaServidor r = enviarAutenticado("/archivos/clave-publica",
                gson.toJson(new LoginRequest(usuarioDestino, "")));
        return (r != null && r.ok) ? r.clavePublica : null;
    }

    public boolean compartirArchivo(String nombreArchivo, String usuarioDestino, String claveCifradaDestino) {
        RespuestaServidor r = enviarAutenticado("/archivos/compartir",
                gson.toJson(new compartirArchivoRequest(nombreArchivo, usuarioDestino, claveCifradaDestino)));
        return r != null && r.ok;
    }

    public boolean eliminarArchivo(String nombreArchivo) {
        RespuestaServidor r = enviarAutenticado("/archivos/eliminar",
                gson.toJson(new informacionArchivo(nombreArchivo, "")));
        return r != null && r.ok;
    }
}
