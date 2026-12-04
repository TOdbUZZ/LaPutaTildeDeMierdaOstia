package secretgallery;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.SecretKey;

import crypto.Base64Manager;
import crypto.FileManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import utils.AESUtil;

//para audio
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

//para ver pdfs
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import javafx.scene.layout.HBox;

public class GaleriaControl {
    @FXML private ListView<String> listaArchivosOriginales;
    @FXML private ListView<String> listaArchivos;
    @FXML private ImageView visualizarImagen;
    @FXML private Button btnCargar;
    @FXML private Button btnCifrar;
    @FXML private Button btnDescifrar;
    @FXML private Button btnCompartir;
    @FXML private Text textoPrevisualizacion;
    @FXML private Label textoError;

    // temporizador JWT
    @FXML private Label labelTemporizador;
    private Timeline temporizadorSesion;
    private int segundosRestantes = 15 * 60;

    // reproductor de audio
    @FXML private VBox panelAudio;
    @FXML private Label nombreAudioLabel;
    @FXML private Button btnPlayAudio;
    private MediaPlayer mediaPlayer;

    // circulo de carga
    @FXML private ProgressIndicator spinnerCarga;

    //controles de pdfs
    @FXML private HBox panelPdf;
    @FXML private Label labelPaginaPdf;
    private PDDocument documentoPdf;
    private PDFRenderer renderizadorPdf;
    private int paginaPdfActual = 0;


    private File archivoSeleccionado;
    private String usuarioActual;
    private final Map<String, File> memoriaArchivos = new HashMap<>();

    @FXML
    public void initialize() {
        listaArchivosOriginales.getSelectionModel().selectedItemProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo != null) {
                listaArchivos.getSelectionModel().clearSelection();
            }
        });

        listaArchivos.getSelectionModel().selectedItemProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo != null) {
                listaArchivosOriginales.getSelectionModel().clearSelection();
                detenerYLiberarAudio();
                cerrarPdf();
                if (panelAudio != null) panelAudio.setVisible(false);
            }
        });

        iniciarTemporizadorSesion();
    }

    private void iniciarTemporizadorSesion() {
        segundosRestantes = 15 * 60;
        actualizarEtiquetaTemporizador();
        temporizadorSesion = new Timeline(new KeyFrame(Duration.seconds(1), ev -> {
            segundosRestantes--;
            actualizarEtiquetaTemporizador();
            if (segundosRestantes <= 0) {
                temporizadorSesion.stop();
                ejecutarCierreSesion(true);
            }
        }));
        temporizadorSesion.setCycleCount(Timeline.INDEFINITE);
        temporizadorSesion.play();
    }

    private void actualizarEtiquetaTemporizador() {
        if (labelTemporizador == null) return;
        int mins = Math.max(0, segundosRestantes) / 60;
        int segs = Math.max(0, segundosRestantes) % 60;
        labelTemporizador.setText(String.format("⏱ Sesión: %02d:%02d", mins, segs));
        if (segundosRestantes <= 60) {
            labelTemporizador.setStyle("-fx-text-fill: #ff4c4c;");
        } else if (segundosRestantes <= 180) {
            labelTemporizador.setStyle("-fx-text-fill: #ff9a4c;");
        } else {
            labelTemporizador.setStyle("-fx-text-fill: #b829ff;");
        }
    }

    private void setCargando(boolean cargando) {
        if (spinnerCarga != null) spinnerCarga.setVisible(cargando);
        if (btnCargar != null) btnCargar.setDisable(cargando);
        if (btnCifrar != null) btnCifrar.setDisable(cargando);
        if (btnDescifrar != null) btnDescifrar.setDisable(cargando);
        if (btnCompartir != null) btnCompartir.setDisable(cargando);
    }

    private void mostrarPrevisualizacion(File archivo) {
        detenerYLiberarAudio();
        cerrarPdf();
        if (panelAudio != null) panelAudio.setVisible(false);
        visualizarImagen.setFitHeight(316);

        if (archivo == null) {
            visualizarImagen.setImage(null);
            if (textoPrevisualizacion != null) textoPrevisualizacion.setVisible(true);
            return;
        }

        if (textoPrevisualizacion != null) {
            textoPrevisualizacion.setVisible(false);
        }

        String nombreArchivo = archivo.getName().toLowerCase();
        String extension = "";
        int posicionPunto = nombreArchivo.lastIndexOf('.');
        if (posicionPunto > 0) {
            extension = nombreArchivo.substring(posicionPunto + 1);
        }

        try {
            switch (extension) {
                case "jpg":
                case "jpeg":
                case "png":
                    visualizarImagen.setImage(new Image(archivo.toURI().toString()));
                    break;
                case "mp4":
                case "avi":
                case "mkv":
                    visualizarImagen.setImage(new Image(getClass().getResourceAsStream("mp4.png")));
                    break;
                case "mp3":
                case "wav":
                    visualizarImagen.setFitHeight(205);
                    visualizarImagen.setImage(new Image(getClass().getResourceAsStream("mp3.png")));
                    if (panelAudio != null && nombreAudioLabel != null) {
                        nombreAudioLabel.setText("🎵 " + archivo.getName());
                        panelAudio.setVisible(true);
                    }
                    break;
                case "pdf":
                    cargarPdf(archivo);
                    break;
                default:
                    visualizarImagen.setImage(null);
                    break;
            }
        } catch (Exception ex) {
            textoError.setStyle("-fx-text-fill: #ff9a4c;");
            textoError.setText("Aviso: No se ha encontrado el icono en resources.");
            visualizarImagen.setImage(null);
        }
    }

    @FXML
    private void toggleAudio(ActionEvent e) {
        if (archivoSeleccionado == null || !archivoSeleccionado.exists()) return;
        try {
            if (mediaPlayer != null) {
                if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
                    mediaPlayer.pause();
                    btnPlayAudio.setText("▶ Reproducir");
                } else {
                    mediaPlayer.play();
                    btnPlayAudio.setText("⏸ Pausar");
                }
                return;
            }

            Media media = new Media(archivoSeleccionado.toURI().toString());
            mediaPlayer = new MediaPlayer(media);
            mediaPlayer.setOnEndOfMedia(() -> {
                mediaPlayer.stop();
                btnPlayAudio.setText("▶ Reproducir");
            });
            mediaPlayer.play();
            btnPlayAudio.setText("⏸ Pausar");
        } catch (Exception ex) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("No se pudo reproducir el audio: " + ex.getMessage());
        }
    }

    @FXML
    private void stopAudio(ActionEvent e) {
        detenerYLiberarAudio();
    }

    private void detenerYLiberarAudio() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.dispose();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
        if (btnPlayAudio != null) {
            btnPlayAudio.setText("▶ Reproducir");
        }
    }

    @FXML
    private void seleccionarArchivo(ActionEvent e) {
        FileChooser buscar = new FileChooser();
        buscar.setTitle("Selecciona el archivo multimedia que quieras guardar en la galería");
        buscar.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Archivos Multimedia", "*.png", "*.jpg", "*.jpeg", "*.mp4", "*.avi", "*.mkv", "*.mp3", "*.wav", "*.pdf"),
            new FileChooser.ExtensionFilter("Todos los archivos", "*.*")
        );
        Stage ventanaActual = (Stage) btnCargar.getScene().getWindow();
        archivoSeleccionado = buscar.showOpenDialog(ventanaActual);

        if (archivoSeleccionado != null) {
            if (!listaArchivosOriginales.getItems().contains(archivoSeleccionado.getName())) {
                listaArchivosOriginales.getItems().add(archivoSeleccionado.getName());
            }
            memoriaArchivos.put(archivoSeleccionado.getName(), archivoSeleccionado);
            mostrarPrevisualizacion(archivoSeleccionado);
        } else {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("No se seleccionó ninguna imagen");
        }
    }

    @FXML
    private void cifrarArchivo(ActionEvent e) {
        if (archivoSeleccionado == null) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Se debe seleccionar un archivo antes");
            return;
        }

        final File archivoObjetivo = archivoSeleccionado;
        final String nombreOriginal = archivoObjetivo.getName();
        final String nombreServidor = nombreOriginal + ".aes";

        detenerYLiberarAudio();
        if (panelAudio != null) panelAudio.setVisible(false);
        setCargando(true);
        textoError.setStyle("-fx-text-fill: #b829ff;");
        textoError.setText("Cifrando, firmando y subiendo...");

        Task<String> tareaSubida = new Task<>() {
            @Override
            protected String call() throws Exception {
                SecretKey llave = AESUtil.generarClave();
                byte[] datosOriginales = Files.readAllBytes(archivoObjetivo.toPath());
                byte[] datosCifrados = AESUtil.cifrar(datosOriginales, llave);
                String archivoCifradoBase64 = Base64Manager.codificaToString(datosCifrados);

                String firmaBase64 = crypto.FirmaUtil.firmar(datosOriginales, api.SesionCliente.getClavePrivada());

                java.security.PublicKey miPublica = utils.ClavesUsuarioUtil.leerClavePublica(api.SesionCliente.getClavePublica());
                byte[] claveRaw = llave.getEncoded();
                byte[] claveAesProtegida = utils.RSAUtil.cifrarClaveAes(claveRaw, miPublica);
                Arrays.fill(claveRaw, (byte) 0);
                String claveAesBase64 = Base64Manager.codificaToString(claveAesProtegida);

                api.conexionCliente conexion = new api.conexionCliente();
                if (!conexion.subirArchivo(nombreServidor, archivoCifradoBase64, claveAesBase64, firmaBase64)) {
                    throw new Exception(conexion.getUltimoMensaje());
                }
                return nombreServidor;
            }
        };

        tareaSubida.setOnSucceeded(ev -> {
            setCargando(false);
            if (archivoObjetivo.getAbsolutePath().contains("Descifrados")) {
                archivoObjetivo.delete();
            }
            listaArchivosOriginales.getItems().remove(nombreOriginal);
            memoriaArchivos.remove(nombreOriginal);
            if (!listaArchivos.getItems().contains("🔒 " + nombreServidor)) {
                listaArchivos.getItems().add("🔒 " + nombreServidor);
            }

            mostrarPrevisualizacion(null);
            archivoSeleccionado = null;

            textoError.setStyle("-fx-text-fill: #4cff4c;");
            textoError.setText("¡Cifrado, firmado y subido al servidor!");
        });

        tareaSubida.setOnFailed(ev -> {
            setCargando(false);
            Throwable err = tareaSubida.getException();
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Error al subir: " + (err != null ? err.getMessage() : "Error desconocido"));
        });

        Thread hilo = new Thread(tareaSubida);
        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    private void descifrarArchivo(ActionEvent e) {
        String itemSeleccionado = listaArchivos.getSelectionModel().getSelectedItem();
        if (itemSeleccionado == null) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Se debe seleccionar un archivo antes");
            return;
        }

        final String nombreCifrado = itemSeleccionado.replaceFirst("^(🔒|🤝) ", "").split(" \\(de ")[0].trim();
        final String usuario = usuarioActual;

        setCargando(true);
        textoError.setStyle("-fx-text-fill: #b829ff;");
        textoError.setText("Descargando, descifrando y verificando firma...");

        Task<ResultadoDescifrado> tareaDescarga = new Task<>() {
            @Override
            protected ResultadoDescifrado call() throws Exception {
                api.conexionCliente conexion = new api.conexionCliente();
                api.RespuestaServidor resp = conexion.descargarArchivo(nombreCifrado);
                if (resp == null || !resp.ok) {
                    throw new Exception(conexion.getUltimoMensaje());
                }

                byte[] claveAesBytes = utils.RSAUtil.descifrarClaveAes(
                        Base64Manager.descodificaToBytes(resp.claveAesCifrada),
                        api.SesionCliente.getClavePrivada());
                SecretKey llave = AESUtil.bytesAClave(claveAesBytes);
                Arrays.fill(claveAesBytes, (byte) 0);

                byte[] datosCifrados = Base64Manager.descodificaToBytes(resp.contenidoBase64);
                byte[] datosDescifrados = AESUtil.descifrar(datosCifrados, llave);

                boolean firmaValida = false;
                if (resp.firma != null && !resp.firma.isBlank()) {
                    String firmante = (resp.usuarioQueFirma != null && !resp.usuarioQueFirma.isBlank())
                            ? resp.usuarioQueFirma : usuario;
                    String pubAutorBase64 = firmante.equals(usuario)
                            ? api.SesionCliente.getClavePublica()
                            : conexion.obtenerClavePublicaUsuario(firmante);
                    if (pubAutorBase64 != null) {
                        java.security.PublicKey pubAutor = utils.ClavesUsuarioUtil.leerClavePublica(pubAutorBase64);
                        firmaValida = crypto.FirmaUtil.verificar(datosDescifrados, resp.firma, pubAutor);
                    }
                }

                Path carpetaDescifrados = FileManager.crearCarpetaUsuario(utils.Rutas.resolver("Descifrados").toString(), usuario);
                String nombreOriginal = nombreCifrado.replace(".aes", "");
                File archivoDescifrado = carpetaDescifrados.resolve(nombreOriginal).toFile();
                Files.write(archivoDescifrado.toPath(), datosDescifrados);

                return new ResultadoDescifrado(archivoDescifrado, firmaValida);
            }
        };

        tareaDescarga.setOnSucceeded(ev -> {
            setCargando(false);
            ResultadoDescifrado res = tareaDescarga.getValue();
            File archivoDescifrado = res.archivo;

            if (!listaArchivosOriginales.getItems().contains(archivoDescifrado.getName())) {
                listaArchivosOriginales.getItems().add(archivoDescifrado.getName());
            }
            memoriaArchivos.put(archivoDescifrado.getName(), archivoDescifrado);
            listaArchivos.getSelectionModel().clearSelection();
            listaArchivosOriginales.getSelectionModel().select(archivoDescifrado.getName());
            clickIzq(null);

            if (res.firmaValida) {
                textoError.setStyle("-fx-text-fill: #4cff4c;");
                textoError.setText("¡Éxito! Archivo recuperado y firma digital verificada");
            } else {
                textoError.setStyle("-fx-text-fill: #ff9a4c;");
                textoError.setText("Aviso: Archivo recuperado, pero sin firma digital válida");
            }
        });

        tareaDescarga.setOnFailed(ev -> {
            setCargando(false);
            Throwable err = tareaDescarga.getException();
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Error al descifrar: " + (err != null ? err.getMessage() : "Error desconocido"));
        });

        Thread hilo = new Thread(tareaDescarga);
        hilo.setDaemon(true);
        hilo.start();
    }

    private static class ResultadoDescifrado {
        final File archivo;
        final boolean firmaValida;

        ResultadoDescifrado(File archivo, boolean firmaValida) {
            this.archivo = archivo;
            this.firmaValida = firmaValida;
        }
    }

    @FXML
    private void cargarArchivosDelUsuario() {
        listaArchivos.getItems().clear();
        api.conexionCliente conexion = new api.conexionCliente();

        for (api.informacionArchivo info : conexion.listarArchivos()) {
            boolean esCompartido = info.getUsuarioPropietario() != null
                    && !info.getUsuarioPropietario().equals(usuarioActual);
            String etiqueta = esCompartido
                    ? "🤝 " + info.getNombreArchivo() + " (de " + info.getUsuarioPropietario() + ")"
                    : "🔒 " + info.getNombreArchivo();
            listaArchivos.getItems().add(etiqueta);
        }

        listaArchivosOriginales.getItems().clear();
        File carpetaDescifrados = utils.Rutas.resolver("Descifrados/" + usuarioActual).toFile();
        if (carpetaDescifrados.exists() && carpetaDescifrados.isDirectory()) {
            File[] descifrados = carpetaDescifrados.listFiles();
            if (descifrados != null) {
                for (File archivo : descifrados) {
                    if (archivo.isFile() && !listaArchivosOriginales.getItems().contains(archivo.getName())) {
                        listaArchivosOriginales.getItems().add(archivo.getName());
                        memoriaArchivos.put(archivo.getName(), archivo);
                    }
                }
            }
        }
    }

    @FXML
    public void setUsuarioActual(String nombre) {
        this.usuarioActual = nombre;
        cargarArchivosDelUsuario();
    }

    @FXML
    private void clickIzq(MouseEvent event) {
        String nombreSeleccionado = listaArchivosOriginales.getSelectionModel().getSelectedItem();
        if (nombreSeleccionado != null && memoriaArchivos.containsKey(nombreSeleccionado)) {
            archivoSeleccionado = memoriaArchivos.get(nombreSeleccionado);
            textoError.setStyle("-fx-text-fill: #e0e0e0;");
            textoError.setText("Seleccionado: " + nombreSeleccionado);
            mostrarPrevisualizacion(archivoSeleccionado);
        }
    }

    @FXML
    private void cerrarSesion(ActionEvent e) {
        if (!listaArchivosOriginales.getItems().isEmpty()) {
            javafx.scene.control.Alert alerta = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.CONFIRMATION);
            alerta.setTitle("Cerrar sesión segura");
            alerta.setHeaderText("Limpieza de archivos locales");
            alerta.setContentText("Al cerrar sesión se eliminarán las copias descifradas de este equipo "
                    + "y se vaciará la lista de pendientes.\n"
                    + "(Tus archivos cifrados en el servidor y tus originales del PC siguen intactos).\n\n"
                    + "¿Quieres cerrar sesión?");
            estilizarDialogo(alerta);
            java.util.Optional<javafx.scene.control.ButtonType> resultado = alerta.showAndWait();
            if (resultado.isEmpty() || resultado.get() != javafx.scene.control.ButtonType.OK) {
                return;
            }
        }
        ejecutarCierreSesion(false);
    }

    private void ejecutarCierreSesion(boolean porCaducidad) {
        if (temporizadorSesion != null) {
            temporizadorSesion.stop();
        }
        detenerYLiberarAudio();
        cerrarPdf();
        File carpetaDescifrados = utils.Rutas.resolver("Descifrados/" + usuarioActual).toFile();
        if (carpetaDescifrados.exists() && carpetaDescifrados.isDirectory()) {
            File[] copias = carpetaDescifrados.listFiles();
            if (copias != null) {
                for (File f : copias) {
                    f.delete();
                }
            }
            carpetaDescifrados.delete();
        }

        memoriaArchivos.clear();
        listaArchivosOriginales.getItems().clear();
        listaArchivos.getItems().clear();

        api.SesionCliente.cerrar();
        utils.HashUtil.limpiarCache();
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("pantalla.fxml"));
            javafx.scene.Parent root = loader.load();

            Stage ventana = (Stage) btnCargar.getScene().getWindow();
            ventana.setScene(new javafx.scene.Scene(root));
            ventana.setTitle("Inicio de Sesión");
            ventana.show();

            if (porCaducidad) {
                javafx.scene.control.Alert aviso = new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.INFORMATION);
                aviso.setTitle("Sesión caducada");
                aviso.setHeaderText("Tiempo de sesión JWT agotado");
                aviso.setContentText("Tu sesión ha expirado por seguridad y se han borrado las copias locales.");
                aviso.show();
            }
        } catch (Exception ex) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Error al volver al inicio: " + ex.getMessage());
        }
    }

    @FXML
    private void arrastrarSobre(DragEvent event) {
        if (event.getDragboard().hasFiles()) {
            event.acceptTransferModes(javafx.scene.input.TransferMode.COPY_OR_MOVE);
        }
        event.consume();
    }

    @FXML
    private void soltarArchivo(DragEvent event) {
        javafx.scene.input.Dragboard dragboard = event.getDragboard();
        boolean tieneArchivo = false;
        if (dragboard.hasFiles()) {
            tieneArchivo = true;
            for (File archivoArrastrado : dragboard.getFiles()) {
                String nombreArchivo = archivoArrastrado.getName();
                if (!listaArchivosOriginales.getItems().contains(nombreArchivo)) {
                    listaArchivosOriginales.getItems().add(nombreArchivo);
                    memoriaArchivos.put(nombreArchivo, archivoArrastrado);
                }
            }
            textoError.setStyle("-fx-text-fill: #4cff4c;");
            textoError.setText("¡Archivo soltado con éxito!");
        }
        event.setDropCompleted(tieneArchivo);
        event.consume();
    }

    @FXML
    private void papelera(ActionEvent e) {
        String izqSeleccionado = listaArchivosOriginales.getSelectionModel().getSelectedItem();
        String derSeleccionado = listaArchivos.getSelectionModel().getSelectedItem();
        api.conexionCliente conexion = new api.conexionCliente();

        try {
            if (izqSeleccionado != null) {
                detenerYLiberarAudio();
                cerrarPdf();
                File archivoFisico = memoriaArchivos.get(izqSeleccionado);
                if (archivoFisico != null && archivoFisico.exists() && archivoFisico.getAbsolutePath().contains("Descifrados")) {
                    archivoFisico.delete();
                }

                listaArchivosOriginales.getItems().remove(izqSeleccionado);
                memoriaArchivos.remove(izqSeleccionado);
                listaArchivosOriginales.getSelectionModel().clearSelection();

                mostrarPrevisualizacion(null);
                archivoSeleccionado = null;

                textoError.setStyle("-fx-text-fill: #4cff4c;");
                textoError.setText("¡Copia local eliminada!");
            } else if (derSeleccionado != null) {
                String nombreLimpio = derSeleccionado.replaceFirst("^(🔒|🤝) ", "").split(" \\(de ")[0].trim();
                if (conexion.eliminarArchivo(nombreLimpio)) {
                    listaArchivos.getItems().remove(derSeleccionado);
                    listaArchivos.getSelectionModel().clearSelection();
                    textoError.setStyle("-fx-text-fill: #4cff4c;");
                    textoError.setText("¡Archivo eliminado del servidor!");
                } else {
                    textoError.setStyle("-fx-text-fill: #ff4c4c;");
                    textoError.setText("Error al eliminar: " + conexion.getUltimoMensaje());
                }
            } else {
                textoError.setStyle("-fx-text-fill: #ff4c4c;");
                textoError.setText("Selecciona un archivo para borrarlo.");
            }
        } catch (Exception ex) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Error al intentar borrar el archivo.");
        }
    }

    @FXML
    private void compartirArchivo(ActionEvent e) {
        String item = listaArchivos.getSelectionModel().getSelectedItem();
        if (item == null) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("Selecciona un archivo cifrado (🔒) para compartir");
            return;
        }
        String nombreCifrado = item.replaceFirst("^(🔒|🤝) ", "").split(" \\(de ")[0].trim();

        javafx.scene.control.TextInputDialog dialogo = new javafx.scene.control.TextInputDialog();
        dialogo.setTitle("Compartir archivo");
        dialogo.setHeaderText("Compartir: " + nombreCifrado);
        dialogo.setContentText("Usuario destino:");

        estilizarDialogo(dialogo);
        dialogo.showAndWait().ifPresent(destino -> {
            String usuarioDestino = destino.trim();
            if (usuarioDestino.isEmpty()) return;

            try {
                api.conexionCliente conexion = new api.conexionCliente();
                String pubBase64 = conexion.obtenerClavePublicaUsuario(usuarioDestino);
                if (pubBase64 == null) {
                    textoError.setStyle("-fx-text-fill: #ff4c4c;");
                    textoError.setText("No existe el usuario: " + usuarioDestino);
                    return;
                }

                api.RespuestaServidor resp = conexion.descargarArchivo(nombreCifrado);
                byte[] claveAesBytes = utils.RSAUtil.descifrarClaveAes(
                        Base64Manager.descodificaToBytes(resp.claveAesCifrada),
                        api.SesionCliente.getClavePrivada());

                java.security.PublicKey pubDestino = utils.ClavesUsuarioUtil.leerClavePublica(pubBase64);
                String claveParaDestino = Base64Manager.codificaToString(
                        utils.RSAUtil.cifrarClaveAes(claveAesBytes, pubDestino));
                Arrays.fill(claveAesBytes, (byte) 0);

                if (conexion.compartirArchivo(nombreCifrado, usuarioDestino, claveParaDestino)) {
                    textoError.setStyle("-fx-text-fill: #4cff4c;");
                    textoError.setText("¡Archivo compartido con " + usuarioDestino + "!");
                } else {
                    textoError.setStyle("-fx-text-fill: #ff4c4c;");
                    textoError.setText("Error: " + conexion.getUltimoMensaje());
                }
            } catch (Exception ex) {
                textoError.setStyle("-fx-text-fill: #ff4c4c;");
                textoError.setText("Error al compartir: " + ex.getMessage());
            }
        });
    }

    private void cargarPdf(File archivo) {
        try {
            documentoPdf = PDDocument.load(archivo);
            renderizadorPdf = new PDFRenderer(documentoPdf);
            paginaPdfActual = 0;
            if (panelPdf != null) panelPdf.setVisible(true);
            visualizarImagen.setFitHeight(270);
            mostrarPaginaPdf(0);
        } catch (Exception ex) {
            textoError.setStyle("-fx-text-fill: #ff4c4c;");
            textoError.setText("No se pudo abrir el PDF: " + ex.getMessage());
        }
    }

    private void mostrarPaginaPdf(int indice) throws Exception {
        if (documentoPdf == null || renderizadorPdf == null) return;
        int total = documentoPdf.getNumberOfPages();
        if (indice < 0 || indice >= total) return;

        paginaPdfActual = indice;
        BufferedImage imgAwt = renderizadorPdf.renderImageWithDPI(indice, 130);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(imgAwt, "png", baos);
        visualizarImagen.setImage(new Image(new ByteArrayInputStream(baos.toByteArray())));

        if (labelPaginaPdf != null) {
            labelPaginaPdf.setText((paginaPdfActual + 1) + " / " + total);
        }
    }

    @FXML
    private void pdfAnterior(ActionEvent e) {
        try {
            mostrarPaginaPdf(paginaPdfActual - 1);
        } catch (Exception ignored) {
        }
    }

    @FXML
    private void pdfSiguiente(ActionEvent e) {
        try {
            mostrarPaginaPdf(paginaPdfActual + 1);
        } catch (Exception ignored) {
        }
    }

    private void cerrarPdf() {
        if (panelPdf != null) panelPdf.setVisible(false);
        if (documentoPdf != null) {
            try {
                documentoPdf.close();
            } 
            
            catch (Exception ignored) {
            }
            documentoPdf = null;
            renderizadorPdf = null;
        }
    }

    private void estilizarDialogo(javafx.scene.control.Dialog<?> dialogo) {
        javafx.scene.control.DialogPane dp = dialogo.getDialogPane();
        dp.getStylesheets().addAll(listaArchivos.getScene().getRoot().getStylesheets());
        dp.setStyle("-fx-background-color: #18171c; -fx-border-color: #b829ff; -fx-border-width: 1.5px;");

        javafx.stage.Stage ventanaDialogo = (javafx.stage.Stage) dp.getScene().getWindow();
        javafx.stage.Stage ventanaPrincipal = (javafx.stage.Stage) listaArchivos.getScene().getWindow();
        ventanaDialogo.getIcons().addAll(ventanaPrincipal.getIcons());
    }
}