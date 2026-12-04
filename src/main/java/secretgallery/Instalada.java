package secretgallery;

import java.io.PrintStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Punto de entrada de la version instalada (.exe / .dmg).
 * Arranca el servidor HTTPS dentro del mismo proceso y despues abre la aplicacion,
 * de modo que el usuario solo tiene que hacer doble clic.
 * Los datos se guardan en  ~/GaleriaSecreta  (la carpeta de instalacion puede ser de solo lectura).
 */
public class Instalada {

    private static final int PUERTO = 8443;

    public static void main(String[] args) throws Exception {
        Path datos = Paths.get(System.getProperty("user.home"), "GaleriaSecreta");
        Files.createDirectories(datos.resolve("certs"));
        System.setProperty("galeria.datos", datos.toString());

        // Sin consola en la version instalada: guardamos la salida en un log
        try {
            PrintStream log = new PrintStream(
                    new java.io.FileOutputStream(datos.resolve("galeria.log").toFile(), true), true, "UTF-8");
            System.setOut(log);
            System.setErr(log);
        } catch (Exception ignorada) {
        }

        extraer("certs/servidor.p12", datos);
        extraer("certs/cliente-truststore.p12", datos);

        Thread hiloServidor = new Thread(() -> {
            try {
                servidor.ServidorHttps.main(new String[] { String.valueOf(PUERTO),
                        datos.resolve("certs/servidor.p12").toString() });
            } catch (java.net.BindException e) {
                System.out.println("Puerto " + PUERTO + " ocupado: se usa el servidor que ya esta en marcha.");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "servidor-https");
        hiloServidor.setDaemon(true); // se cierra al cerrar la ventana
        hiloServidor.start();

        esperarPuerto(PUERTO, 10_000);
        App.main(args);
        System.exit(0);
    }

    private static void extraer(String recurso, Path datos) throws Exception {
        Path destino = datos.resolve(recurso);
        if (Files.exists(destino)) return;
        try (InputStream in = Instalada.class.getResourceAsStream("/" + recurso)) {
            if (in == null) throw new IllegalStateException("Falta el recurso " + recurso);
            Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void esperarPuerto(int puerto, long maxMs) throws InterruptedException {
        long fin = System.currentTimeMillis() + maxMs;
        while (System.currentTimeMillis() < fin) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("127.0.0.1", puerto), 300);
                return;
            } catch (Exception e) {
                Thread.sleep(200);
            }
        }
    }
}
