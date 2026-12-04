package secretgallery;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import utils.HashUtil;
import utils.ClavesUsuarioUtil;
import api.RespuestaServidor;
import api.conexionCliente;

public class LoginController {

    @FXML private TextField usuario;
    @FXML private PasswordField password;
    @FXML private Button accederButton;
    @FXML private Button registrarButton;
    @FXML private Label textoError;

    private String calcularClaveLogin(String contra, String nombre) throws Exception {
        return HashUtil.claveLogin(contra, nombre);
    }

    private byte[] obtenerClaveDatos(String contra, String nombre) throws Exception {
        return HashUtil.claveDatos(contra, nombre);
    }

    @FXML
    private void registrarUsuario(ActionEvent event) {
        String nombre = usuario.getText().trim();
        String contra = password.getText().trim();

        if (nombre.isEmpty() || contra.isEmpty()) {
            mostrarError("Error: Rellena todos los campos.");
            return;
        }

        try {
            String claveLogin = calcularClaveLogin(contra, nombre);
            byte[] claveDatos = obtenerClaveDatos(contra, nombre);
            ClavesUsuarioUtil.ClavesRegistro claves = ClavesUsuarioUtil.generarClavesRegistro(claveDatos);

            conexionCliente conexion = new conexionCliente();
            RespuestaServidor resp = conexion.enviarDatosRegistro(
                    nombre, claveLogin, claves.getClavePublica(), claves.getClavePrivadaCifrada());

            if (resp != null && resp.ok) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/secretgallery/2fa.fxml"));
                Parent root = loader.load();

                DosFAController ctrl = loader.getController();
                ctrl.configurarModoRegistro(nombre, contra, resp.uriQR, resp.secreto2FA);

                Stage stage = (Stage) registrarButton.getScene().getWindow();
                stage.setTitle("Configuración 2FA - " + nombre);
                stage.setScene(new Scene(root));
            } else {
                mostrarError("Error: " + conexion.getUltimoMensaje());
            }
        } catch (Exception e) {
            mostrarError("Error al registrar: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void iniciarSesion(ActionEvent event) {
        String nombre = usuario.getText().trim();
        String contra = password.getText().trim();

        if (nombre.isEmpty() || contra.isEmpty()) {
            mostrarError("Error: Rellena todos los campos para entrar.");
            return;
        }

        try {
            conexionCliente conexion = new conexionCliente();
            RespuestaServidor resp = conexion.enviarPaso1Login(nombre, calcularClaveLogin(contra, nombre));

            if (resp != null && resp.ok && resp.requiere2FA) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/secretgallery/2fa.fxml"));
                Parent root = loader.load();

                DosFAController ctrl = loader.getController();
                ctrl.configurarModoLogin(nombre, contra);

                Stage stage = (Stage) accederButton.getScene().getWindow();
                stage.setTitle("Verificación 2FA - " + nombre);
                stage.setScene(new Scene(root));
            } else {
                mostrarError("Error: " + conexion.getUltimoMensaje());
            }
        } catch (Exception e) {
            mostrarError("Error grave de conexión: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void mostrarError(String mensaje) {
        textoError.setStyle("-fx-text-fill: #ff4c4c;");
        textoError.setText(mensaje);
    }
}