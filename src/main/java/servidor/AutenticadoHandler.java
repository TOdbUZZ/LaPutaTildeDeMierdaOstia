package servidor;

import com.sun.net.httpserver.HttpExchange;

/*
 * Base para endpoints PROTEGIDOS. El cliente manda la cabecera:
 *      Authorization: Bearer <token JWT>
 * Aqui se valida (firma + caducidad) y, si es correcto, se llama a procesar(..., usuario)
 * con el usuario sacado del token. Sin usuario/contraseña en cada peticion.
 *
 * Para la parte de subir / compartir archivos: extender esta clase en vez de BaseHandler.
 */
public abstract class AutenticadoHandler extends BaseHandler {

    private final JwtUtil jwt;

    protected AutenticadoHandler(JwtUtil jwt) {
        this.jwt = jwt;
    }

    @Override
    protected final void procesar(HttpExchange ex, String body) throws Exception {
        String cabecera = ex.getRequestHeaders().getFirst("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            responder(ex, 401, false, "Falta el token");
            return;
        }
        JwtUtil.Claims claims = jwt.validar(cabecera.substring(7).trim());
        if (claims == null) {
            responder(ex, 401, false, "Token inválido o caducado");
            return;
        }
        procesar(ex, body, claims.sub);
    }

    protected abstract void procesar(HttpExchange ex, String body, String usuario) throws Exception;
}
