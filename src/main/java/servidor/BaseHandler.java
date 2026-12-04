package servidor;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

/** Utilidades comunes: leer el cuerpo con limite de tamaño, responder JSON, exigir POST. */
public abstract class BaseHandler implements HttpHandler {

    protected static final Gson GSON = new Gson();
    private static final int MAX_BODY = 64 * 1024 * 1024;

    @Override
    public final void handle(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equals(ex.getRequestMethod())) {
                responder(ex, 405, false, "Método no permitido");
                return;
            }
            String body = leerCuerpo(ex);
            if (body == null) {
                responder(ex, 413, false, "Cuerpo demasiado grande");
                return;
            }
            procesar(ex, body);
        } catch (com.google.gson.JsonParseException e) {
            responder(ex, 400, false, "JSON inválido");
        } catch (Exception e) {
            e.printStackTrace();
            responder(ex, 500, false, "Error interno");
        } finally {
            ex.close();
        }
    }

    protected abstract void procesar(HttpExchange ex, String body) throws Exception;

    private String leerCuerpo(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] datos = in.readNBytes(MAX_BODY + 1);
            if (datos.length > MAX_BODY) return null;
            return new String(datos, StandardCharsets.UTF_8);
        }
    }

    protected void responder(HttpExchange ex, int codigo, boolean ok, String mensaje) throws IOException {
        responderObjeto(ex, codigo, new Respuesta(ok, mensaje, null, null));
    }

    protected void responderObjeto(HttpExchange ex, int codigo, Object obj) throws IOException {
        byte[] bytes = GSON.toJson(obj).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Respuesta JSON al cliente. En login lleva las claves para que el cliente descifre la privada. */
    public static class Respuesta {
        public boolean ok;
        public String mensaje;
        public String clavePublica;
        public String clavePrivada;
        public String token;            // solo en el login (JWT)
        public Long expiraEnSegundos;   // solo en el login
        public String uriQR;          // solo en el login (2FA)
        public String secreto2FA;      // solo en el login (2FA)
        public boolean requiere2FA;      // solo en el login (2FA)

        public Respuesta(boolean ok, String mensaje, String clavePublica, String clavePrivada) {
            this.ok = ok;
            this.mensaje = mensaje;
            this.clavePublica = clavePublica;
            this.clavePrivada = clavePrivada;
        }
    }
}
