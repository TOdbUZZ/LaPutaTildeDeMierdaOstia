package servidor;

/** Lo que el servidor guarda de cada usuario (se serializa a usuarios.json). */
public class Usuario {
    public String usuario;
    public String claveLoginHash;        // Argon2id con sal (NUNCA la clave de login en claro)
    public String clavePublica;          // RSA publica, Base64
    public String clavePrivadaCifrada;   // RSA privada cifrada con AES (clave de datos), Base64
    public String secreto2FA;

    public Usuario(String usuario, String claveLoginHash, String clavePublica, String clavePrivadaCifrada, String secreto2FA) {
        this.usuario = usuario;
        this.claveLoginHash = claveLoginHash;
        this.clavePublica = clavePublica;
        this.clavePrivadaCifrada = clavePrivadaCifrada;
        this.secreto2FA = secreto2FA;
    }
}
