package servidor;

import com.sun.net.httpserver.HttpExchange;

/* POST /perfil  (protegido con token): devuelve las claves del usuario del token. */
public class PerfilHandler extends AutenticadoHandler {

    private final UsuarioRepositorio repo;

    public PerfilHandler(JwtUtil jwt, UsuarioRepositorio repo) {
        super(jwt);
        this.repo = repo;
    }

    @Override
    protected void procesar(HttpExchange ex, String body, String usuario) throws Exception {
        Usuario u = repo.buscar(usuario);
        if (u == null) {
            responder(ex, 401, false, "El usuario del token ya no existe");
            return;
        }
        responderObjeto(ex, 200, new Respuesta(true, "Token válido. Usuario: " + usuario,
                u.clavePublica, u.clavePrivadaCifrada));
    }
}
