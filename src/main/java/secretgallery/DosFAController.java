package secretgallery;

import api.LoginRequest;
import api.RespuestaServidor;
import api.SesionCliente;
import api.conexionCliente;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import utils.ClavesUsuarioUtil;
import utils.HashUtil;
import utils.TotpUtil;

public class DosFAController {

    @FXML private Label tituloLabel;
    @FXML private Label subtituloLabel;
    @FXML private VBox panelQr;
    @FXML private ImageView qrImageView;
    @FXML private Label secretoLabel;
    @FXML private TextField codigoField;
    @FXML private Label mensajeLabel;
    @FXML private Button btnConfirmar;

    private String usuario;
    private String password;
    private String secretoActual;

    public void configurarModoRegistro(String usuario, String password, String uriQr, String secretoBase32) {
        this.usuario = usuario;
        this.password = password;
        this.secretoActual = secretoBase32;

        tituloLabel.setText("Configurar 2FA (Doble Factor)");
        subtituloLabel.setText("1. Escanea el QR con Google Authenticator o Authy.\n2. Introduce el código de 6 dígitos para activar tu cuenta:");
        panelQr.setVisible(true);
        panelQr.setManaged(true);
        secretoLabel.setText("Clave manual: " + secretoBase32);
        btnConfirmar.setText("Activar y Entrar");

        try {
            qrImageView.setImage(TotpUtil.generarImagenQr(uriQr, 180));
        } catch (Exception e) {
            mensajeLabel.setText("Error generando QR: " + e.getMessage());
        }
    }

    public void configurarModoLogin(String usuario, String password) {
        this.usuario = usuario;
        this.password = password;
        this.secretoActual = null;

        tituloLabel.setText("Verificación 2FA");
        subtituloLabel.setText("Introduce el código temporal de 6 dígitos de tu aplicación autenticadora:");
        panelQr.setVisible(false);
        panelQr.setManaged(false);
        btnConfirmar.setText("Verificar y Entrar");
    }

    @FXML
    private void copiarSecreto(ActionEvent event) {
        if (secretoActual == null || secretoActual.isEmpty()) return;
        ClipboardContent contenido = new ClipboardContent();
        contenido.putString(secretoActual);
        Clipboard.getSystemClipboard().setContent(contenido);

        mensajeLabel.setStyle("-fx-text-fill: #4cff4c;");
        mensajeLabel.setText("¡Clave manual copiada al portapapeles!");
    }

    @FXML
    private void mostrarAyuda2FA(ActionEvent event) {
        Alert ayuda = new Alert(Alert.AlertType.INFORMATION);
        ayuda.setTitle("Guía rápida 2FA");
        ayuda.setHeaderText("¿Cómo activar el doble factor de autenticación?");
        ayuda.setContentText(
                "1. Instala una app autenticadora gratuita en tu móvil (Google Authenticator, Microsoft Authenticator o Authy).\n\n"
              + "2. Abre la app, pulsa '+' (Añadir cuenta) y elige 'Escanear un código QR'.\n\n"
              + "3. Si no puedes usar la cámara, elige 'Introducir clave de configuración', pulsa 'Copiar clave' en esta pantalla y pégala en la app.\n\n"
              + "4. Escribe el código de 6 dígitos que aparece en tu móvil (cambia cada 30 segundos) y pulsa 'Activar y Entrar'."
        );

        DialogPane dp = ayuda.getDialogPane();
        dp.setStyle("-fx-background-color: #18171c; -fx-border-color: #b829ff; -fx-border-width: 1.5;");
        dp.lookupAll(".label").forEach(n -> n.setStyle("-fx-text-fill: #e4e4e7;"));
        ayuda.showAndWait();
    }

    @FXML
    private void confirmarCodigo(ActionEvent event) {
        String codigo = codigoField.getText().trim();
        if (!codigo.matches("\\d{6}")) {
            mensajeLabel.setStyle("-fx-text-fill: #ff4c4c;");
            mensajeLabel.setText("El código debe tener exactamente 6 números.");
            return;
        }

        try {
            String claveLogin = HashUtil.claveLogin(password, usuario);
            conexionCliente conexion = new conexionCliente();

            LoginRequest req = new LoginRequest(usuario, claveLogin, codigo);
            RespuestaServidor r = conexion.enviarLoginCompleto(req);

            if (r != null && r.ok && r.token != null) {
                SesionCliente.iniciar(usuario, r.token, r.clavePublica, r.clavePrivada);
                byte[] claveDatos = HashUtil.claveDatos(password, usuario);
                java.security.PrivateKey priv = ClavesUsuarioUtil.descifrarClavePrivada(
                        SesionCliente.getClavePrivadaCifrada(), claveDatos);
                SesionCliente.setClavePrivada(priv);
                this.password = null;

                FXMLLoader loader = new FXMLLoader(getClass().getResource("/secretgallery/galeria.fxml"));
                Parent root = loader.load();
                GaleriaControl controladorGaleria = loader.getController();
                controladorGaleria.setUsuarioActual(usuario);

                Stage stage = (Stage) btnConfirmar.getScene().getWindow();
                stage.setTitle("Galeria Secreta - Usuario: " + usuario);
                stage.setScene(new Scene(root));
                stage.show();
            } else {
                mensajeLabel.setStyle("-fx-text-fill: #ff4c4c;");
                mensajeLabel.setText(conexion.getUltimoMensaje());
            }
        } catch (Exception e) {
            mensajeLabel.setStyle("-fx-text-fill: #ff4c4c;");
            mensajeLabel.setText("Error: " + e.getMessage());
        }
    }

    @FXML
    private void volverAlLogin(ActionEvent event) {
        this.password = null;
        HashUtil.limpiarCache();
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/secretgallery/pantalla.fxml"));
            Stage stage = (Stage) btnConfirmar.getScene().getWindow();
            stage.setTitle("Inicio de Sesión");
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            mensajeLabel.setText("Error al volver: " + e.getMessage());
        }
    }
}
