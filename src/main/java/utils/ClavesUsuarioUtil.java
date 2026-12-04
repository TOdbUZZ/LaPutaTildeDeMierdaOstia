package utils;

import crypto.Base64Manager;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import javax.crypto.SecretKey;

/**
 * Criptografía del CLIENTE para el registro y el login (parte de Ortega).
 *
 * Registro:
 *   1) Se genera el par RSA aquí, en el cliente (nunca en el servidor).
 *   2) La clave privada se cifra con AES-128 usando la CLAVE DE DATOS
 *      (la que deriva HashUtil a partir de la contraseña; NUNCA sale del cliente).
 *   3) Se devuelven la clave pública y la privada cifrada en Base64,
 *      listas para meterlas en el JSON de /registro.
 *
 * Login:
 *   El servidor devuelve la privada cifrada; con la clave de datos se
 *   recupera aquí el objeto PrivateKey original.
 *
 * Esta clase NO deriva la clave de datos: la recibe ya calculada (16 bytes).
 */
public class ClavesUsuarioUtil {

    /** Tamaño de la clave de datos: AES-128 = 16 bytes. */
    public static final int TAM_CLAVE_DATOS = 16;

    /** Resultado del registro: las dos claves ya codificadas en Base64. */
    public static class ClavesRegistro {
        private final String clavePublica;          // X.509, Base64
        private final String clavePrivadaCifrada;   // AES(PKCS#8), Base64

        public ClavesRegistro(String clavePublica, String clavePrivadaCifrada) {
            this.clavePublica = clavePublica;
            this.clavePrivadaCifrada = clavePrivadaCifrada;
        }

        public String getClavePublica() {
            return clavePublica;
        }

        public String getClavePrivadaCifrada() {
            return clavePrivadaCifrada;
        }
    }

    /**
     * Genera el par RSA y protege la clave privada con la clave de datos.
     *
     * @param claveDatos 16 bytes (clave de datos que entrega HashUtil)
     */
    public static ClavesRegistro generarClavesRegistro(byte[] claveDatos) throws Exception {
        SecretKey claveAes = claveDatosAAes(claveDatos);

        KeyPair par = RSAUtil.generarParClaves();
        byte[] publicaBytes = par.getPublic().getEncoded();                 // X.509
        byte[] privadaBytes = par.getPrivate().getEncoded();                // PKCS#8
        byte[] privadaCifrada = AESUtil.cifrar(privadaBytes, claveAes);     // [IV | cifrado]

        return new ClavesRegistro(
                Base64Manager.codificaToString(publicaBytes),
                Base64Manager.codificaToString(privadaCifrada));
    }

    /**
     * Recupera la clave privada RSA a partir de la que guarda el servidor.
     * Si la clave de datos es incorrecta (contraseña mal escrita) lanza excepción,
     * porque CTR no detecta el error y los bytes resultantes no forman una clave válida.
     *
     * @param clavePrivadaCifradaBase64 Base64 de [IV | AES(PKCS#8)]
     * @param claveDatos                16 bytes
     */
    public static PrivateKey descifrarClavePrivada(String clavePrivadaCifradaBase64, byte[] claveDatos)
            throws Exception {
        SecretKey claveAes = claveDatosAAes(claveDatos);
        byte[] cifrada = Base64Manager.descodificaToBytes(clavePrivadaCifradaBase64);
        byte[] privadaBytes = AESUtil.descifrar(cifrada, claveAes);
        try {
            return RSAUtil.bytesAClavePrivada(privadaBytes);
        } catch (Exception e) {
            throw new Exception("No se pudo descifrar la clave privada: clave de datos incorrecta", e);
        }
    }

    /** Reconstruye la clave pública a partir del Base64 que guarda el servidor. */
    public static PublicKey leerClavePublica(String clavePublicaBase64) throws Exception {
        return RSAUtil.bytesAClavePublica(Base64Manager.descodificaToBytes(clavePublicaBase64));
    }

    // ---------------------------------------------------------------

    private static SecretKey claveDatosAAes(byte[] claveDatos) {
        if (claveDatos == null || claveDatos.length != TAM_CLAVE_DATOS) {
            throw new IllegalArgumentException(
                    "La clave de datos debe tener " + TAM_CLAVE_DATOS + " bytes (AES-128)");
        }
        return AESUtil.bytesAClave(claveDatos);
    }
}