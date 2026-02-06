package com.stipendi;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class FilterPanel extends JPanel {

    private JTextField enteFilterField;
    private JTextField ente_descrFilterField;
    //private JTextField emailFilterField;
    //private JTextField totaleimportiFilterField;
    private JButton aggiornaButton;
    private FilterListener filterListener;

    // Interfaccia per gestire l'applicazione dei filtri
    public interface FilterListener {
        void applyFilters(String ente, String ente_descr, String email,String totaleimporti);
    }

    // Costruttore che accetta un listener per i filtri
    public FilterPanel(FilterListener listener) {
        this.filterListener = listener;

        // Usa GridBagLayout per maggiore controllo
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();

        // Campi di testo per i filtri
        enteFilterField = new JTextField(10); // Larghezza preferita di 10 colonne
        ente_descrFilterField = new JTextField(20); // Larghezza preferita di 20 colonne

        // Etichetta "Ente"
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(5, 5, 5, 5); // Margini
        gbc.anchor = GridBagConstraints.WEST; // Allinea a sinistra
        add(new JLabel("Ente"), gbc);

        // Campo di testo "Ente"
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(enteFilterField, gbc);

        // Etichetta "Descrizione Ente"
        gbc.gridx = 2;
        gbc.fill = GridBagConstraints.NONE;
        add(new JLabel("Descrizione Ente"), gbc);

        // Campo di testo "Descrizione Ente"
        gbc.gridx = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(ente_descrFilterField, gbc);

        // Pulsante "Aggiorna"
        gbc.gridx = 4;
        gbc.fill = GridBagConstraints.NONE;
        add(aggiornaButton = new JButton("Clicca Aggiorna o premi invio"), gbc);

        // Listener per il pulsante "Aggiorna"
        aggiornaButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyFilters();
            }
        });

        // Listener per il campo enteFilterField
        enteFilterField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyFilters();
            }
        });

        // Listener per il campo ente_descrFilterField
        ente_descrFilterField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyFilters();
            }
        });
    }

    private void applyFilters() {
        // Recupera i filtri inseriti dall'utente
        String ente = enteFilterField.getText().trim();
        String ente_descr = ente_descrFilterField.getText().trim();
        String email=  "";
        String totaleimporti = ""; // Se non usi questo campo, puoi rimuoverlo

        // Invia i filtri al listener per applicarli
        filterListener.applyFilters(ente, ente_descr, email,totaleimporti);
    }
}

