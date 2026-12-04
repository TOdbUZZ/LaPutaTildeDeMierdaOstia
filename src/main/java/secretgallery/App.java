package secretgallery;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    
    @Override
    public void start(Stage ventana) throws Exception {
        Parent raiz = FXMLLoader.load(getClass().getResource("/secretgallery/pantalla.fxml"));
        Scene escena = new Scene(raiz);
        ventana.setTitle("Secret Gallery");
        ventana.setScene(escena);
        ventana.getIcons().add(new javafx.scene.image.Image(getClass().getResourceAsStream("logo.jpeg")));
        ventana.show();
    }

    public static void main(String[] args) {
        Application.launch(args); 
    }
}