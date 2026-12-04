package servidor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.google.gson.Gson;

/*
 * JWT sin estado (HS256) hecho a mano, tal como se explico en clase:
 *
 *      base64url(cabecera) . base64url(payload) . base64url(firma)
 *
 *  - Cabecera: {"alg":"HS256","typ":"JWT"}
 *  - Payload:  sub (usuario), iat (emision), exp (caducidad), rol.  Es PUBLICO (solo base64),
 *              por eso nunca se mete nada secreto.
 *  - Firma:    HMAC-SHA256(secreto del servidor, cabecera.payload).
 *
 * El servidor NO guarda sesiones: al llegar un token comprueba la firma; si alguien cambia
 * el payload (p. ej. "sub":"admin") la firma deja de coincidir y se rechaza.
 *
 * El secreto se lee de la variable de entorno JWT_SECRET. Si no existe se genera uno aleatorio
 * al arrancar (valido, pero los tokens dejan de valer al reiniciar el servidor).
 */
public class JwtUtil {

    public static final long VALIDEZ_SEGUNDOS = 15 * 60; // 15 minutos

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String CABECERA_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Gson GSON = new Gson();

    private final byte[] secreto;

    /** Datos que viajan en el payload. */
    public static class Claims {
        public String sub;   // nombre de usuario
        public String rol;   // "usuario" (por si luego hay administradores)
        public long iat;     // segundos desde epoch
        public long exp;     // segundos desde epoch
    }

    public JwtUtil() {
        String s = System.getenv("JWT_SECRET");
        if (s == null || s.length() < 32) {
            System.out.println("[AVISO] JWT_SECRET no definida (o menor de 32 caracteres): "
                    + "uso un secreto aleatorio; los tokens caducan al reiniciar el servidor.");
            byte[] aleatorio = new byte[32];
            new SecureRandom().nextBytes(aleatorio);
            this.secreto = aleatorio;
        } else {
            this.secreto = s.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String generar(String usuario) {
        long ahora = System.currentTimeMillis() / 1000;
        Claims c = new Claims();
        c.sub = usuario;
        c.rol = "usuario";
        c.iat = ahora;
        c.exp = ahora + VALIDEZ_SEGUNDOS;

        String h = B64.encodeToString(CABECERA_JSON.getBytes(StandardCharsets.UTF_8));
        String p = B64.encodeToString(GSON.toJson(c).getBytes(StandardCharsets.UTF_8));
        String firma = B64.encodeToString(firmar(h + "." + p));
        return h + "." + p + "." + firma;
    }

    /**
     * Valida el token. Devuelve los claims, o null si es invalido, manipulado o ha caducado.
     * Orden importante: PRIMERO firma, DESPUES se lee el payload.
     */
    public Claims validar(String token) {
        try {
            if (token == null) return null;
            String[] partes = token.split("\\.", -1);
            if (partes.length != 3) return null;

            // 1) La cabecera debe ser exactamente la nuestra (evita el ataque "alg":"none")
            String cabecera = new String(B64D.decode(partes[0]), StandardCharsets.UTF_8);
            if (!CABECERA_JSON.equals(cabecera)) return null;

            // 2) Firma (comparacion en tiempo constante)
            byte[] firmaRecibida = B64D.decode(partes[2]);
            byte[] firmaEsperada = firmar(partes[0] + "." + partes[1]);
            if (!MessageDigest.isEqual(firmaRecibida, firmaEsperada)) return null;

            // 3) Ahora ya podemos fiarnos del payload
            Claims c = GSON.fromJson(new String(B64D.decode(partes[1]), StandardCharsets.UTF_8), Claims.class);
            if (c == null || c.sub == null) return null;

            // 4) Caducidad
            if (c.exp <= System.currentTimeMillis() / 1000) return null;
            return c;
        } catch (Exception e) {
            return null; // base64 roto, JSON roto, etc. -> token no valido
        }
    }

    private byte[] firmar(String datos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return mac.doFinal(datos.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
