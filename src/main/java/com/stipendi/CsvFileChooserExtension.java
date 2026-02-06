package com.stipendi;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;

public class CsvFileChooserExtension extends JFileChooser {

    // Costruttore che configura il filtro per file CSV
    public CsvFileChooserExtension() {
        super(); // Chiama il costruttore della classe padre

        // Imposta il filtro per i file CSV
        FileNameExtensionFilter filter = new FileNameExtensionFilter("CSV Files", "csv");
        this.setFileFilter(filter);

        // Imposta il titolo della finestra di dialogo
        this.setDialogTitle("Seleziona un file CSV");

        // Puoi impostare una directory predefinita se lo desideri
        this.setCurrentDirectory(new File(System.getProperty("user.dir")));
    }

    // Metodo per aprire il file chooser e selezionare un file CSV
    public File chooseCsvFile() {
        int result = this.showOpenDialog(null);

        // Se l'utente ha selezionato un file
        if (result == JFileChooser.APPROVE_OPTION) {
            return this.getSelectedFile();
        }

        // Se l'utente ha chiuso la finestra senza selezionare un file
        return null;
    }
}
