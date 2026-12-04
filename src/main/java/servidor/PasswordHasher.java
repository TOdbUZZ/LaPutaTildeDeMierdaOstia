package servidor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

/*
 * Hash de la clave de login en el SERVIDOR (Argon2id + sal + pimienta).
 *
 *  - SAL: 16 bytes aleatorios DISTINTOS para cada usuario. Se guarda junto al hash.
 *  - PIMIENTA: secreto del servidor, igual para todos los usuarios. NO se guarda en
 *    el JSON, se lee de la variable de entorno PIMIENTA_SERVIDOR.
 *  - Parametros de coste (memoria, iteraciones, paralelismo) tambien se guardan en
 *    el string resultante para poder subirlos en el futuro sin romper usuarios viejos.
 *
 * Formato guardado:  argon2id$m=65536,t=3,p=1$<salBase64>$<hashBase64>
 *
 * (Hugo: si quieres cambiar parametros o algoritmo, solo tocas esta clase.
 *  El resto del servidor solo usa hashear() y verificar().)
 */
public class PasswordHasher {

    private static final int MEMORIA_KB = 65536; // 64 MB
    private static final int ITERACIONES = 3;
    private static final int PARALELISMO = 1;
    private static final int LONGITUD_SAL = 16;
    private static final int LONGITUD_HASH = 32;

    private static final SecureRandom RANDOM = new SecureRandom();
    private final byte[] pimienta;

    public PasswordHasher() {
        String p = System.getenv("PIMIENTA_SERVIDOR");
        if (p == null || p.isBlank()) {
            System.out.println("[AVISO] PIMIENTA_SERVIDOR no definida: usando una de desarrollo. "
                    + "Defínela como variable de entorno en la demo.");
            p = "pimienta-de-desarrollo-cambiame";
        }
        this.pimienta = p.getBytes(StandardCharsets.UTF_8);
    }

    /** Devuelve el string a almacenar (con sal nueva cada vez). */
    public String hashear(String claveLogin) {
        byte[] sal = new byte[LONGITUD_SAL];
        RANDOM.nextBytes(sal);
        byte[] hash = calcular(claveLogin, sal, MEMORIA_KB, ITERACIONES, PARALELISMO);
        return "argon2id$m=" + MEMORIA_KB + ",t=" + ITERACIONES + ",p=" + PARALELISMO + "$"
                + Base64.getEncoder().withoutPadding().encodeToString(sal) + "$"
                + Base64.getEncoder().withoutPadding().encodeToString(hash);
    }

    /** Aplica el MISMO hash (misma sal y parametros) y compara en tiempo constante. */
    public boolean verificar(String claveLogin, String almacenado) {
        try {
            String[] partes = almacenado.split("\\$");
            String[] params = partes[1].split(",");
            int m = Integer.parseInt(params[0].substring(2));
            int t = Integer.parseInt(params[1].substring(2));
            int p = Integer.parseInt(params[2].substring(2));
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] calculado = calcular(claveLogin, sal, m, t, p);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (Exception e) {
            return false;
        }
    }

    /** Hash falso para gastar el mismo tiempo cuando el usuario no existe. */
    public void hashFalso(String claveLogin) {
        hashear(claveLogin);
    }

    private byte[] calcular(String claveLogin, byte[] sal, int m, int t, int p) {
        byte[] entrada = aplicarPimienta(claveLogin);
        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withMemoryAsKB(m)
                .withIterations(t)
                .withParallelism(p)
                .withSalt(sal)
                .build();
        Argon2BytesGenerator gen = new Argon2BytesGenerator();
        gen.init(params);
        byte[] salida = new byte[LONGITUD_HASH];
        gen.generateBytes(entrada, salida);
        return salida;
    }

    // Pimienta: HMAC-SHA256(pimienta, claveLogin) y eso es lo que entra a Argon2
    private byte[] aplicarPimienta(String claveLogin) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pimienta, "HmacSHA256"));
            return mac.doFinal(claveLogin.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
