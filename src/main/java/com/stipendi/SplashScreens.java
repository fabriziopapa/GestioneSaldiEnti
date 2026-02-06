package com.stipendi;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.TimeUnit;

// Classe SplashScreen per visualizzare l'immagine di caricamento iniziale
public class SplashScreens extends JWindow {
    private static final int SPLASH_SCREEN_DURATION = 3000; // Durata in millisecondi (3 secondi)
    private static final int SPLASH_WIDTH = 500;  // Larghezza della finestra della splash screen
    private static final int SPLASH_HEIGHT = 300; // Altezza della finestra della splash screen


    public SplashScreens() {
        // Impostazione del contenuto della splash screen
        JPanel content = (JPanel) getContentPane();
        content.setBackground(Color.WHITE);

        // Aggiungi un'immagine o un testo alla splash screen
        ImageIcon icon = new ImageIcon(SplashScreens.class.getResource("/splash.png")); // Assicurati che il percorso sia corretto
        Image image = icon.getImage().getScaledInstance(SPLASH_WIDTH, SPLASH_HEIGHT - 50, Image.SCALE_SMOOTH); // Ridimensiona l'immagine

        JLabel label = new JLabel(new ImageIcon(image));
        //JLabel label = new JLabel(new ImageIcon("/splash.png")); // Inserisci qui il percorso della tua immagine
        JLabel text = new JLabel("Caricamento dell'applicazione...", JLabel.CENTER);
        text.setFont(new Font("Sans-Serif", Font.BOLD, 14));
        content.add(label, BorderLayout.CENTER);
        content.add(text, BorderLayout.SOUTH);

        // Impostazione dei bordi
        content.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));

        // Impostazione della dimensione della finestra della splash screen
        setSize(SPLASH_WIDTH, SPLASH_HEIGHT);
        setLocationRelativeTo(null); // Centra la finestra sullo schermo
    }

    // Metodo per mostrare la splash screen
    public void showSplash() {
        setVisible(true);
        try {
            // Simula un'attesa per il caricamento dell'applicazione
            TimeUnit.MILLISECONDS.sleep(SPLASH_SCREEN_DURATION);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        setVisible(false);
        dispose();
    }


}