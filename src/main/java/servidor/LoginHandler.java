package servidor;

import com.sun.net.httpserver.HttpExchange;

import utils.TotpUtil;

/* POST /login */
public class LoginHandler extends BaseHandler {

    private final UsuarioRepositorio repo;
    private final PasswordHasher hasher;
    private final JwtUtil jwt;
    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS = 30_000;
    private static final java.util.Map<String, long[]> INTENTOS = new java.util.concurrent.ConcurrentHashMap<>();

    public LoginHandler(UsuarioRepositorio repo, PasswordHasher hasher, JwtUtil jwt) {
        this.repo = repo;
        this.hasher = hasher;
        this.jwt = jwt;
    }

    private static void auditar(String detalle) {
        String hora = java.time.LocalTime.now().withNano(0).toString();
        System.out.println("[AUDIT " + hora + "] " + detalle);
    }

    private void registrarFallo(String claveUsuario) {
        INTENTOS.compute(claveUsuario, (k, v) -> {
            long[] estado = (v == null) ? new long[]{0, 0} : v;
            estado[0]++;
            if (estado[0] >= MAX_INTENTOS) {
                estado[1] = System.currentTimeMillis() + BLOQUEO_MS;
                estado[0] = 0;
            }
            return estado;
        });
    }

    @Override
    protected void procesar(HttpExchange ex, String body) throws Exception {
        Peticiones.Login l = GSON.fromJson(body, Peticiones.Login.class);

        if (l == null || l.usuario == null || l.claveLogin == null) {
            responder(ex, 400, false, "Faltan campos");
            return;
        }

        // Comprobamos si el usuario está bloqueado temporalmente por fuerza bruta
        String claveUsuario = l.usuario.trim().toLowerCase();
        long ahora = System.currentTimeMillis();
        long[] estado = INTENTOS.get(claveUsuario);
        if (estado != null && estado[1] > ahora) {
            long segs = (estado[1] - ahora + 999) / 1000;
            auditar("Login bloqueado por fuerza bruta -> usuario: " + l.usuario);
            responder(ex, 429, false, "Demasiados intentos. Espera " + segs + " s");
            return;
        }

        Usuario u = repo.buscar(l.usuario);
        boolean correcto;
        if (u == null) {
            hasher.hashFalso(l.claveLogin); // mismo tiempo de respuesta exista o no el usuario
            correcto = false;
        } else {
            correcto = hasher.verificar(l.claveLogin, u.claveLoginHash);
        }

        if (!correcto) {
            // Mismo mensaje en ambos casos: no revelamos si el usuario existe
            registrarFallo(claveUsuario);
            auditar("Fallo de contraseña -> usuario: " + l.usuario);
            responder(ex, 401, false, "Usuario o contraseña incorrectos");
            return;
        }

        // pedimos el codifo de 2fa y verificamos
        if (l.codigo2FA == null || l.codigo2FA.isBlank()) {
            Respuesta r2fa = new Respuesta(true, "Introduce el código 2FA", null, null);
            r2fa.requiere2FA = true;
            responderObjeto(ex, 200, r2fa);
            return;
        }

        if (!TotpUtil.verificarCodigo(u.secreto2FA, l.codigo2FA.trim())) {
            registrarFallo(claveUsuario);
            auditar("Fallo de código 2FA -> usuario: " + l.usuario);
            responder(ex, 401, false, "Código 2FA incorrecto o caducado");
            return;
        }

        //si es correcto el login, limpiamos los intentos 
        INTENTOS.remove(claveUsuario);
        auditar("Login + 2FA OK -> usuario: " + u.usuario);

        Respuesta r = new Respuesta(true, "Login correcto", u.clavePublica, u.clavePrivadaCifrada);
        r.token = jwt.generar(u.usuario);
        r.expiraEnSegundos = JwtUtil.VALIDEZ_SEGUNDOS;
        responderObjeto(ex, 200, r);
    }
}
