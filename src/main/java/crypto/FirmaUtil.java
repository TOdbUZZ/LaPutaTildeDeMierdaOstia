package crypto;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;

public class FirmaUtil {

    private static final String ALGORITMO = "SHA256withRSA";

    // Firma los bytes originales del archivo con la clave privada del autor
    public static String firmar(byte[] datos, PrivateKey clavePrivada) throws Exception {
        Signature signature = Signature.getInstance(ALGORITMO);
        signature.initSign(clavePrivada);
        signature.update(datos);
        return Base64.getEncoder().encodeToString(signature.sign());
    }

    // Verifica que los bytes descifrados coinciden con la firma y la clave pública del autor
    public static boolean verificar(byte[] datos, String firmaBase64, PublicKey clavePublica) {
        if (datos == null || firmaBase64 == null || firmaBase64.isBlank() || clavePublica == null) {
            return false;
        }
        try {
            Signature signature = Signature.getInstance(ALGORITMO);
            signature.initVerify(clavePublica);
            signature.update(datos);
            byte[] firmaBytes = Base64.getDecoder().decode(firmaBase64);
            return signature.verify(firmaBytes);
        } catch (Exception e) {
            return false;
        }
    }
}