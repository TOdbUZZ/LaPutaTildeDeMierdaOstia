package utils;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

/**
 * Utilidades RSA.
 *
 * Se usa para:
 *   1) Generar el par de claves RSA (pública / privada).
 *   2) Cifrar las claves AES de los archivos con la clave pública, de modo que
 *      no queden expuestas en el archivo/BD de claves.
 *   3) Descifrarlas con la clave privada cuando haga falta abrir un archivo.
 *   4) Convertir claves a bytes y viceversa, para guardarlas/leerlas de disco.
 *
 * Recordatorio de la práctica: la clave PRIVADA no se guarda en claro; se
 * cifra con AES128 (clave derivada de la contraseña) usando AESUtil.
 */
public class RSAUtil {

    // RSA con relleno OAEP (SHA-256). Más seguro que el PKCS1 por defecto.
    // "ECB" es solo el nombre que Java usa por convención; RSA no tiene
    // modos de operación.
    private static final String TRANSFORMACION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";

    // Se indican los parámetros OAEP de forma explícita. Si no, el proveedor de Java
    // usa SHA-1 en la función MGF1 y podría no coincidir con otras implementaciones.
    private static final OAEPParameterSpec OAEP_PARAMS = new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);

    /**
     * Genera un par de claves RSA de 2048 bits.
     * Con 2048 bits y OAEP-SHA256 se pueden cifrar hasta 190 bytes,
     * de sobra para una clave AES de 16 bytes.
     */
    public static KeyPair generarParClaves() throws Exception {
        KeyPairGenerator kGen = KeyPairGenerator.getInstance("RSA");
        kGen.initialize(2048);
        return kGen.generateKeyPair();
    }

    /**
     * Cifra una clave AES (sus bytes, p. ej. clave.getEncoded()) con la clave
     * pública RSA.  E^RSA_Ku(k_f)
     */
    public static byte[] cifrarClaveAes(byte[] claveAes, PublicKey clavePublica) throws Exception {
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        cifrador.init(Cipher.ENCRYPT_MODE, clavePublica, OAEP_PARAMS);
        return cifrador.doFinal(claveAes);
    }

    /**
     * Descifra una clave AES cifrada con RSA, usando la clave privada.
     * Devuelve los bytes de la clave AES (16 bytes); conviértelos con
     * bytesAClaveAES() o AESUtil.bytesAClave().
     */
    public static byte[] descifrarClaveAes(byte[] claveAesCifrada, PrivateKey clavePrivada) throws Exception {
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        cifrador.init(Cipher.DECRYPT_MODE, clavePrivada, OAEP_PARAMS);
        return cifrador.doFinal(claveAesCifrada);
    }

    // ---------------------------------------------------------------
    // Conversiones bytes <-> claves (para guardar y leer de archivo/BD)
    // ---------------------------------------------------------------

    /**
     * Reconstruye una clave AES a partir de sus bytes.
     * (El import de javax.crypto.SecretKey es lo que faltaba antes.)
     */
    public static SecretKey bytesAClaveAES(byte[] bytesClave) {
        return new SecretKeySpec(bytesClave, "AES");
    }

    /**
     * Reconstruye la clave pública a partir de sus bytes.
     * Formato: X.509, el que devuelve clavePublica.getEncoded().
     */
    public static PublicKey bytesAClavePublica(byte[] bytesClave) throws Exception {
        X509EncodedKeySpec spec = new X509EncodedKeySpec(bytesClave);
        return KeyFactory.getInstance("RSA").generatePublic(spec);
    }

    /**
     * Reconstruye la clave privada a partir de sus bytes.
     * Formato: PKCS#8, el que devuelve clavePrivada.getEncoded().
     */
    public static PrivateKey bytesAClavePrivada(byte[] bytesClave) throws Exception {
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(bytesClave);
        return KeyFactory.getInstance("RSA").generatePrivate(spec);
    }
}