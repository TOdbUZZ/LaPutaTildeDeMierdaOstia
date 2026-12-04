package servidor;

import java.io.FileInputStream;
import java.net.InetSocketAddress;
import java.nio.file.Paths;
import java.security.KeyStore;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;

/*
 * Arranque:  java servidor.ServidorHttps [puerto] [keystore.p12] [passKeystore]
 * Por defecto: 8443, certs/servidor.p12, "changeit"  (o variable de entorno KEYSTORE_PASS)
 */
public class ServidorHttps {

    public static void main(String[] args) throws Exception {
        int puerto = args.length > 0 ? Integer.parseInt(args[0]) : 8443;
        String rutaKeystore = args.length > 1 ? args[1] : utils.Rutas.resolver("certs/servidor.p12").toString();
        String pass = args.length > 2 ? args[2]
                : System.getenv().getOrDefault("KEYSTORE_PASS", "changeit");

        // 1) Certificado (PKCS12 generado con OpenSSL, ver certs/generar-certificado.sh)
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(rutaKeystore)) {
            ks.load(fis, pass.toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, pass.toCharArray());
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(kmf.getKeyManagers(), null, null);

        // 2) Servidor HTTPS
        HttpsServer server = HttpsServer.create(new InetSocketAddress(puerto), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(ssl) {
            @Override
            public void configure(HttpsParameters params) {
                SSLParameters p = ssl.getDefaultSSLParameters();
                p.setProtocols(new String[] { "TLSv1.3", "TLSv1.2" }); // nada de SSL/TLS viejo
                params.setSSLParameters(p);
            }
        });

        // 3) Datos y endpoints
        UsuarioRepositorio repo = new UsuarioRepositorio(utils.Rutas.resolver("usuarios.json"), "servidor");
        PasswordHasher hasher = new PasswordHasher();
        JwtUtil jwt = new JwtUtil();
        server.createContext("/registro", new RegistroHandler(repo, hasher));
        server.createContext("/login", new LoginHandler(repo, hasher, jwt));
        server.createContext("/perfil", new PerfilHandler(jwt, repo)); // ejemplo de endpoint protegido con token
        server.createContext("/archivos", new ArchivosHandler(jwt, repo));

        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Servidor HTTPS escuchando en https://localhost:" + puerto);
    }
}
