package com.stipendi;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ElencoMailForm extends JFrame {

    private JTable mailTable;
    private DefaultTableModel mailModel;
    private Connection connection;

    // Costruttore che accetta la connessione al database
    public ElencoMailForm(Connection connection) {
        this.connection = connection;  // Salva la connessione
        setTitle("Elenco Mail");
        setSize(500, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);  // Chiude solo questa finestra

        // Crea il modello della tabella
        mailModel = new DefaultTableModel(new String[]{"Ente", "Descrizione Ente","Email"}, 0);
        mailTable = new JTable(mailModel);

        // Carica i dati dalla tabella 'email_enti'
        loadMailData();

        // Crea il pulsante per salvare le modifiche
        JButton saveButton = new JButton("Salva Modifiche");
        saveButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                saveEmailChanges();
            }
        });

        // Layout della finestra
        setLayout(new BorderLayout());
        add(new JScrollPane(mailTable), BorderLayout.CENTER);
        add(saveButton, BorderLayout.SOUTH);

        setVisible(true);
    }

    // Carica i dati dalla tabella 'email_enti' nel database
    private void loadMailData() {
        String query = """
                        SELECT e.ente, e.ente_descr,em.email
                        FROM email_enti em
                        inner JOIN enti e ON e.ente = em.ente
                        where e.abilitato = TRUE
                        GROUP BY e.ente
                        order by ente_descr 
                        """;
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String ente = rs.getString("ente");
                String ente_descr = rs.getString("ente_descr");
                String email = rs.getString("email");
                mailModel.addRow(new Object[]{ente,ente_descr, email});
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Errore durante il caricamento dei dati", "Errore", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Salva le modifiche fatte alle email nella tabella 'email_enti'
    private void saveEmailChanges() {
        String updateQuery = "UPDATE email_enti SET email = ? WHERE ente = ?";
        try (PreparedStatement stmt = connection.prepareStatement(updateQuery)) {
            for (int i = 0; i < mailModel.getRowCount(); i++) {
                String ente = (String) mailModel.getValueAt(i, 0);
                String email = (String) mailModel.getValueAt(i, 2);

                stmt.setString(1, email);
                stmt.setString(2, ente);
                stmt.addBatch();  // Aggiunge ogni aggiornamento al batch
            }
            stmt.executeBatch();  // Esegue il batch
            JOptionPane.showMessageDialog(this, "Modifiche salvate con successo!");
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Errore durante il salvataggio dei dati", "Errore", JOptionPane.ERROR_MESSAGE);
        }
    }
}
