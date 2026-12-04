package utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

/**
 * Hashing del CLIENTE (parte de Hugo).
 *
 * De la contraseña se derivan, con UNA sola ejecucion de Argon2id, 32 bytes:
 *
 *   bytes 0..15  -> CLAVE DE LOGIN (Base64, viaja al servidor por HTTPS).
 *                   El servidor la vuelve a hashear con Argon2id + sal + pimienta.
 *   bytes 16..31 -> CLAVE DE DATOS (AES-128, NUNCA se envia ni se guarda en disco).
 *                   La usa ClavesUsuarioUtil para cifrar la clave privada RSA.
 *
 * Por que el servidor no puede sacar la clave de datos:
 *   las dos mitades son salida de Argon2id (funcion de un solo sentido). Conocer una
 *   mitad no da la otra: habria que adivinar la contraseña y pagar Argon2 por cada intento.
 *   (Distinto a recortar SHA3(contraseña), donde la clave de datos seria parte de lo enviado.)
 *
 * Determinista a proposito: el cliente no guarda nada, asi que recalcula las claves
 * en cada login. La sal sale del usuario: SHA3-256("secretgallery-v1:" + usuario).
 * No se usa pimienta en el cliente: estaria en el codigo fuente y no seria secreta
 * (la pimienta real esta en el servidor, servidor.PasswordHasher).
 */
public class HashUtil {

    private static final String PREFIJO_SAL = "secretgallery-v1:";

    // Argon2id (parametros iguales a los del servidor)
    private static final int MEMORIA_KB = 65536; // 64 MB
    private static final int ITERACIONES = 3;
    private static final int PARALELISMO = 1;

    private static final int BYTES_MITAD = 16;

    // Cache de UNA entrada: registrar/entrar piden claveLogin y claveDatos seguidas con
    // los mismos datos y Argon2 es lento a proposito, asi solo se ejecuta una vez.
    // Solo se guarda un resumen de (usuario, contraseña), nunca la contraseña.
    private static byte[] cacheEntrada;
    private static byte[] cacheDerivado;

    // ---------------------------------------------------------------
    //  API para el resto del proyecto
    // ---------------------------------------------------------------

    /** Clave de LOGIN: 16 bytes en Base64. Es lo que se manda al servidor. */
    public static String claveLogin(String password, String usuario) throws Exception {
        byte[] derivado = derivar(password, usuario);
        return Base64.getEncoder().encodeToString(Arrays.copyOfRange(derivado, 0, BYTES_MITAD));
    }

    /** Clave de DATOS: EXACTAMENTE 16 bytes (AES-128). NUNCA enviar ni guardar en disco. */
    public static byte[] claveDatos(String password, String usuario) throws Exception {
        byte[] derivado = derivar(password, usuario);
        return Arrays.copyOfRange(derivado, BYTES_MITAD, 2 * BYTES_MITAD);
    }

    /** Borra la cache de memoria. Llamar al cerrar sesion. */
    public static synchronized void limpiarCache() {
        if (cacheDerivado != null) Arrays.fill(cacheDerivado, (byte) 0);
        cacheEntrada = null;
        cacheDerivado = null;
    }

    // ---------------------------------------------------------------
    //  Internos
    // ---------------------------------------------------------------

    private static synchronized byte[] derivar(String password, String usuario) throws Exception {
        if (password == null || password.isEmpty() || usuario == null || usuario.isEmpty()) {
            throw new IllegalArgumentException("Usuario y contraseña obligatorios");
        }
        MessageDigest sha3 = MessageDigest.getInstance("SHA3-256");

        // Sal determinista derivada del usuario
        byte[] sal = sha3.digest((PREFIJO_SAL + usuario).getBytes(StandardCharsets.UTF_8));

        // Resumen de la entrada solo para saber si coincide con la de la cache
        sha3.reset();
        sha3.update(sal);
        byte[] entrada = sha3.digest(password.getBytes(StandardCharsets.UTF_8));

        if (cacheEntrada != null && MessageDigest.isEqual(cacheEntrada, entrada)) {
            return cacheDerivado.clone();
        }

        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withMemoryAsKB(MEMORIA_KB)
                .withIterations(ITERACIONES)
                .withParallelism(PARALELISMO)
                .withSalt(sal)
                .build();
        Argon2BytesGenerator gen = new Argon2BytesGenerator();
        gen.init(params);
        byte[] salida = new byte[2 * BYTES_MITAD];
        gen.generateBytes(password.getBytes(StandardCharsets.UTF_8), salida);

        limpiarCache();
        cacheEntrada = entrada;
        cacheDerivado = salida;
        return salida.clone();
    }

    // ---------------------------------------------------------------
    //  Fase I: solo lo usa LoginControllerSinHTTP (version antigua sin servidor)
    // ---------------------------------------------------------------

    /** @deprecated Fase I, sin sal ni coste. Usar {@link #claveLogin} / {@link #claveDatos}. */
    @Deprecated
    public static byte[] crearHash(String password) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA3-256");
        return digest.digest(password.getBytes(StandardCharsets.UTF_8));
    }
}
