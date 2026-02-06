package com.stipendi;
import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class GestioneEntiForm {

    private Connection connection;
    //private JTable table;

    public GestioneEntiForm(Connection connection) {
        this.connection = connection;
    }

    // Metodo per creare e visualizzare la finestra per la gestione degli enti
    public void showEntiForm() {
        JFrame entiFrame = new JFrame("Gestione Enti");
        entiFrame.setSize(500, 300);
        entiFrame.setLocationRelativeTo(null);
        
        // Crea la tabella che punta alla tabella "enti" del database
        JTable entiTable = loadEntiTable();
        entiFrame.add(new JScrollPane(entiTable), BorderLayout.CENTER);
        
        entiFrame.setVisible(true);
    }

    // Metodo per caricare i dati dalla tabella "enti" e visualizzarli in una JTable
    private JTable loadEntiTable() {
        // Definisci il modello di tabella con i campi corretti
        DefaultTableModel model = new DefaultTableModel(new String[]{ "Ente", "Descrizione", "Abilitato"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Rendi modificabile solo la colonna "Abilitato"
                return column == 2;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                // La colonna "Abilitato" sarà di tipo Boolean per usare una checkbox
                if (columnIndex == 2) {
                    return Boolean.class;
                }
                return super.getColumnClass(columnIndex);
            }
        };

        // Carica i dati dalla tabella "enti" del database
        try (PreparedStatement stmt = connection.prepareStatement("SELECT ente,ente_descr,abilitato FROM enti order by ente_descr");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                //int id = rs.getInt("id");
                String nome = rs.getString("ente");
                String descrizione = rs.getString("ente_descr");
                boolean abilitato = rs.getBoolean("abilitato");
                model.addRow(new Object[]{nome, descrizione, abilitato});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Crea la JTable con il modello caricato
        JTable table = new JTable(model);

        // Aggiungi un listener per aggiornare il database quando l'utente abilita/disabilita un ente
        table.getModel().addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE) {
                int row = e.getFirstRow();
                int column = e.getColumn();
                if (column == 2) { // Se è stata modificata la colonna "Abilitato"
                    String id = (String) table.getValueAt(row, 0);
                    boolean abilitato = (boolean) table.getValueAt(row, 2);
                    updateEnteAbilitato(id, abilitato);
                }
            }
        });

        return table;
    }

    // Metodo per aggiornare la colonna "Abilitato" nel database
    private void updateEnteAbilitato(String ente, boolean abilitato) {
        String updateQuery = "UPDATE enti SET abilitato = ? WHERE ente = ?";
        try (PreparedStatement stmt = connection.prepareStatement(updateQuery)) {
            stmt.setBoolean(1, abilitato);
            stmt.setString(2, ente);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Metodo per verificare se un ente esiste o aggiungerlo se non esiste
    public void insertOrUpdateEnte(String ente, String enteDescr) {
        // Verifica se l'ente è già presente nel database
        String selectQuery = "SELECT COUNT(*) FROM enti WHERE ente = ?";
        String insertQuery = "INSERT INTO enti (ente, ente_descr, abilitato) VALUES (?, ?, ?)";

        try (PreparedStatement selectStmt = connection.prepareStatement(selectQuery)) {
            selectStmt.setString(1, ente);
            ResultSet rs = selectStmt.executeQuery();
            if (rs.next() && rs.getInt(1) == 0) { // Se l'ente non esiste, inserisci
                try (PreparedStatement insertStmt = connection.prepareStatement(insertQuery)) {
                    insertStmt.setString(1, ente);
                    insertStmt.setString(2, enteDescr);
                    insertStmt.setBoolean(3, true); // Imposta "abilitato" a false di default
                    insertStmt.executeUpdate();
                    //System.out.println("Inserito nuovo ente: " + ente);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            System.out.println("Errore durante l'inserimento dell'ente: " + ente);
        }
    }
}
