package servidor;

import java.util.regex.Pattern;

import com.sun.net.httpserver.HttpExchange;

import crypto.Base64Manager;
import utils.TotpUtil;

/* POST /registro  -> endpoint abierto (no pide autenticacion). */
public class RegistroHandler extends BaseHandler {

    // Solo letras, numeros y _ : el nombre se usa como carpeta, asi evitamos "../"
    private static final Pattern USUARIO_VALIDO = Pattern.compile("^[A-Za-z0-9_]{3,32}$");

    private final UsuarioRepositorio repo;
    private final PasswordHasher hasher;

    public RegistroHandler(UsuarioRepositorio repo, PasswordHasher hasher) {
        this.repo = repo;
        this.hasher = hasher;
    }

    @Override
    protected void procesar(HttpExchange ex, String body) throws Exception {
        Peticiones.Registro r = GSON.fromJson(body, Peticiones.Registro.class);

        if (r == null || r.usuario == null || r.claveLogin == null
                || r.clavePublica == null || r.clavePrivada == null) {
            responder(ex, 400, false, "Faltan campos");
            return;
        }
        if (!USUARIO_VALIDO.matcher(r.usuario).matches()) {
            responder(ex, 400, false, "Usuario inválido (3-32 caracteres: letras, números o _)");
            return;
        }
        if (r.claveLogin.length() < 8) {
            responder(ex, 400, false, "Clave de login demasiado corta");
            return;
        }
        // Comprobamos que las claves son Base64 válido (usa tu Base64Manager)
        try {
            Base64Manager.descodificaToBytes(r.clavePublica);
            Base64Manager.descodificaToBytes(r.clavePrivada);
        } catch (IllegalArgumentException e) {
            responder(ex, 400, false, "Claves en Base64 inválido");
            return;
        }

        // Segundo hash en el servidor: Argon2id + sal nueva + pimienta
        String hash = hasher.hashear(r.claveLogin);
        String secreto2FA = TotpUtil.generarSecretoBase32();
        Usuario u = new Usuario(r.usuario, hash, r.clavePublica, r.clavePrivada, secreto2FA);

        if (!repo.crear(u)) {
            responder(ex, 409, false, "El usuario ya existe");
            return;
        }
        Respuesta resp = new Respuesta(true, "Usuario registrado", null, null);
        resp.secreto2FA = secreto2FA;
        resp.uriQR = TotpUtil.construirUriQr(r.usuario, secreto2FA);
        responderObjeto(ex, 200, resp);
    }
}
