package crypto;
import java.util.Base64;

/*

    Explicacion del archivo:

    El base64Manager recibe un array de bytes.
    Estos bytes son la clave generada para poder
    descifrar los datos del archivo multimedia.
    Pero como un array de bytes no podemos
    almacenarlo tal cual, ya q el servidor lo lee
    como String. Aqui entra en juego mi archivo el cual
    recibe esa cadena de bytes, la mete en Base64,
    este devuelve un String y lo almacena en el servido
    usnado el FileManager.
    
    Luego si quiero descodificar el archivo.
    Lo cojo de donde lo haya guardado FileManager,
    decodifico el String con el Base64 y lo convierto
    de nuevo en un array de bytes para q asi el pc
    pueda leerlo y lograr usar la clave enbytes
    para descodificar el archivo multimedia 

*/
public class Base64Manager {

    public static String codificaToString(byte[] claveBytes) {

        /*
         * El metodo recibe un arrya de bytes el cual es la clave generada para
         * descifrar los archivos. Este array se pasa a String con
         * .encodeToString(claveBytes) y se almacena en base64String
         */

        String base64String = Base64.getEncoder().encodeToString(claveBytes);

        /*
         * 
         * Encoder java.util.Base64.getEncoder()
         * Returns a Encoder that encodes using the Basic type base64 encoding scheme.
         * 
         * Returns:
         * A Base64 encoder.
         * 
         */

        /*
         * String java.util.Base64.Encoder.encodeToString(byte[] src)
         * Encodes the specified byte array into a String using the Base64 encoding
         * scheme.
         * 
         * This method first encodes all input bytes into a base64 encoded byte array
         * and then constructs a new String by using the encoded byte array and the
         * ISO-8859-1 charset.
         * 
         * In other words, an invocation of this method has exactly the same effect as
         * invoking new String(encode(src), StandardCharsets.ISO_8859_1).
         * 
         * Parameters:
         * src the byte array to encode
         * Returns:
         * A String containing the resulting Base64 encoded characters
         */

        return base64String;

    }

    public static byte[] descodificaToBytes(String base64String) {

        /*
         * El metodo recibe un String el cual es la clave generada pero pasada a String
         * (el metodo anterior) y lo devuelve a so formato original para q el pc puedo
         * cogerlo y asi descrifrar el archivo para verlo.
         * 
         * Se almacena en base64Bytes
         */

        byte[] base64Bytes = Base64.getDecoder().decode(base64String);

        return base64Bytes;

    }

}
