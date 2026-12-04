package utils;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Utilidades de cifrado simétrico AES-128 en modo CTR.
 *
 * Se usa para:
 *   1) Cifrar cada archivo multimedia con su propia clave AES (fase I).
 *   2) Cifrar la clave privada RSA con una clave derivada de la contraseña
 *      (ver HashUtil.claveDesdePassword).
 *
 * Formato de salida de cifrar():  [ IV (16 bytes) | datos cifrados ]
 * El IV no es secreto, por eso se guarda pegado delante del cifrado.
 */
public class AESUtil {

    // AES en modo CTR, sin padding (CTR funciona como cifrado de flujo,
    // por lo que el cifrado ocupa lo mismo que el original).
    // OJO: Cipher.getInstance("AES") a secas equivale a AES/ECB/PKCS5Padding,
    // que es inseguro porque bloques iguales dan cifrados iguales.
    private static final String TRANSFORMACION = "AES/CTR/NoPadding";

    // Tamaño del IV: un bloque de AES = 16 bytes (128 bits)
    private static final int TAM_IV = 16;

    /**
     * Genera una clave AES de 128 bits aleatoria.
     * Se llama una vez por cada archivo a cifrar.
     */
    public static SecretKey generarClave() throws Exception {
        KeyGenerator kGen = KeyGenerator.getInstance("AES");
        kGen.init(128); // tamaño exacto pedido en la práctica: AES128
        return kGen.generateKey();
    }

    /**
     * Reconstruye una SecretKey AES a partir de sus bytes (16 bytes).
     * Útil al leer una clave guardada en archivo/BD (tras descifrarla con RSA)
     * o al obtener el resultado de HashUtil.
     */
    public static SecretKey bytesAClave(byte[] bytesClave) {
        return new SecretKeySpec(bytesClave, "AES");
    }

    /**
     * Cifra datos con AES-128-CTR.
     *
     * @param datosOriginales contenido en claro (archivo, clave privada RSA...)
     * @param clave           clave AES de 128 bits
     * @return [ IV (16 bytes) | datos cifrados ]
     */
    public static byte[] cifrar(byte[] datosOriginales, SecretKey clave) throws Exception {
        // 1. Generar un IV aleatorio nuevo para cada cifrado
        byte[] iv = new byte[TAM_IV];
        new SecureRandom().nextBytes(iv);

        // 2. Inicializar el Cipher en modo cifrado, indicando clave e IV
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        cifrador.init(Cipher.ENCRYPT_MODE, clave, new IvParameterSpec(iv));

        // 3. Cifrar
        byte[] datosCifrados = cifrador.doFinal(datosOriginales);

        // 4. Devolver IV + cifrado juntos, para poder descifrar después
        byte[] resultado = new byte[TAM_IV + datosCifrados.length];
        System.arraycopy(iv, 0, resultado, 0, TAM_IV);
        System.arraycopy(datosCifrados, 0, resultado, TAM_IV, datosCifrados.length);
        return resultado;
    }

    /**
     * Descifra datos generados por cifrar().
     *
     * @param datosCifrados [ IV (16 bytes) | datos cifrados ]
     * @param clave         la misma clave AES usada para cifrar
     * @return los datos originales
     */
    public static byte[] descifrar(byte[] datosCifrados, SecretKey clave) throws Exception {
        if (datosCifrados == null || datosCifrados.length < TAM_IV) {
            throw new IllegalArgumentException("Datos cifrados demasiado cortos: falta el IV");
        }

        // 1. Separar el IV (primeros 16 bytes) del resto
        byte[] iv = Arrays.copyOfRange(datosCifrados, 0, TAM_IV);
        byte[] cifrado = Arrays.copyOfRange(datosCifrados, TAM_IV, datosCifrados.length);

        // 2. Inicializar el Cipher en modo descifrado con la clave y ESE IV
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        cifrador.init(Cipher.DECRYPT_MODE, clave, new IvParameterSpec(iv));

        // 3. Descifrar y devolver el original
        return cifrador.doFinal(cifrado);
    }
}