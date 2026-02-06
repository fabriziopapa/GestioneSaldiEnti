package com.stipendi;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DettagliEnteForm {

    private Connection connection;
    private JTable table;
    private DefaultTableModel model;
    private JFrame frame;

    public DettagliEnteForm(Connection connection, String ente) {
        this.connection = connection;
        createAndShowGUI(ente);
    }

    private void createAndShowGUI(String ente) {
        frame = new JFrame("Dettagli per Ente: " + ente);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(800, 300);

        // Crea il modello della tabella
        model = new DefaultTableModel(new String[]{"Nominativo","Descrizione Ente", "voce","Importo"}, 0);
        table = new JTable(model);

        // Layout
        frame.setLayout(new BorderLayout());
        frame.add(new JScrollPane(table), BorderLayout.CENTER);  // Aggiunge la tabella al centro
        frame.setVisible(true);

        // Carica i dati dei nominativi e importi relativi all'ente
        loadDetailsForEnte(ente);
    }

    // Metodo per caricare i dettagli per l'ente selezionato
    private void loadDetailsForEnte(String ente) {
        String query = "SELECT nome, ente_descr,voce,importo FROM enti_saldi WHERE ente = ? ORDER BY nome";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, ente);
            ResultSet rs = stmt.executeQuery();
            boolean titleSet = false;
            while (rs.next()) {
                String nominativo = rs.getString("nome");
                String voce = rs.getString("voce");
                String ente_descr = rs.getString("ente_descr");
                double importo = rs.getDouble("importo");
                model.addRow(new Object[]{nominativo,ente_descr,voce, importo});
                if (!titleSet && ente_descr != null && !ente_descr.isBlank()) {
                    frame.setTitle("Dettagli per Ente: " + ente + " - " + ente_descr);
                    titleSet = true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
