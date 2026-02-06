package com.stipendi;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;



import java.util.jar.Attributes;
import java.util.jar.Manifest;
//import java.awt.*;
import java.awt.Desktop;
import java.awt.event.*;
import java.awt.Component;
import java.awt.BorderLayout;  // Aggiungi questa riga
import java.io.*;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.List;
//import java.util.ArrayList;
import javax.mail.*;
import javax.mail.internet.*;
import java.text.DecimalFormat;

public class GestioneSaldiEnti {

    private static final String DB_URL = "jdbc:sqlite:enti_db.sqlite";
    private Connection connection;
    private JTextArea logArea;
    private JTable table;
    private DefaultTableModel model;

    public GestioneSaldiEnti() {
        connectToDatabase();
        createTables();
        createAndShowGUI();
        loadTableData(); // Carica i dati nella tabella all'avvio
    }

    private void connectToDatabase() {
        System.out.println("Percorso del database: " +  DB_URL);
        try {
            connection = DriverManager.getConnection(DB_URL);
            log("Connessione al database stabilita.");
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Errore nella connessione al database.");
        }
    }

    private void createTables() {
        String createEntiSaldiTable = """
                CREATE TABLE IF NOT EXISTS enti_saldi (
                    id INTEGER PRIMARY KEY,
                    ente TEXT,
                    ente_descr TEXT,
                    voce TEXT,
                    matricola TEXT,
                    nome TEXT,
                    cod_fisc TEXT,
                    importo REAL
                );
                """;

        String createEmailEntiTable = """
                CREATE TABLE IF NOT EXISTS email_enti (
                    ente TEXT PRIMARY KEY,
                    email TEXT
                );
                """;

        String createSettingsTable = """
            CREATE TABLE IF NOT EXISTS impostazioni (
                chiave TEXT PRIMARY KEY,
                valore TEXT
            );
            """;
        String createEntiTable = """
                CREATE TABLE IF NOT EXISTS enti (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    ente       TEXT    NOT NULL,
                    ente_descr TEXT    NOT NULL,
                    abilitato  BOOLEAN NOT NULL
                                    DEFAULT 1
                );

                """;

        try (PreparedStatement stmt1 = connection.prepareStatement(createEntiSaldiTable);
             PreparedStatement stmt2 = connection.prepareStatement(createEmailEntiTable);
             PreparedStatement stmt3 = connection.prepareStatement(createSettingsTable);
             PreparedStatement stmt4 = connection.prepareStatement(createEntiTable)) {
            stmt1.execute();
            stmt2.execute();
            stmt3.execute();
            stmt4.execute();
            log("Tabelle verificate/creato con successo.");
        } catch (SQLException e) {
            e.printStackTrace();
            log("Errore nella creazione delle tabelle: " + e.getMessage());
        }
    }

    FilterPanel filterPanel = new FilterPanel(new FilterPanel.FilterListener() {
           @Override
            public void applyFilters(String ente, String ente_descr, String email, String totaleimporti) {
                // Applica i filtri e aggiorna la tabella
                updateTableData(ente, ente_descr,email, totaleimporti);
            }
        });

    private void createAndShowGUI() {
        String appVersion = null;
        String appName = null;
        try {
            InputStream manifestStream = GestioneSaldiEnti.class.getResourceAsStream("/META-INF/MANIFEST.MF");
            if (manifestStream != null) {
                Manifest manifest = new Manifest(manifestStream);
                Attributes attr = manifest.getMainAttributes();
                appVersion = attr.getValue("Implementation-Version");
                appName = attr.getValue("Implementation-Title");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (isBlank(appVersion) || isBlank(appName)) {
            String[] pomInfo = readProjectInfoFromPom();
            if (pomInfo != null) {
                if (isBlank(appName)) {
                    appName = pomInfo[0];
                }
                if (isBlank(appVersion)) {
                    appVersion = pomInfo[1];
                }
            }
        }
        if (isBlank(appName)) {
            appName = "GestioneSaldiEnti";
        }
        if (isBlank(appVersion)) {
            appVersion = "dev";
        }
        JFrame frame = new JFrame(appName + " v" + appVersion);
        frame.setVisible(true);

// Forza il repaint dopo un breve ritardo
        
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(980, 600);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.add(filterPanel, BorderLayout.NORTH); 
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cleanupGeneratedFiles();
            }
        });
        

        // Creazione della barra dei menu
        JMenuBar menuBar = new JMenuBar();
        // creazione menu Impostazioni
        JMenu settingsMenu = new JMenu("Impostazioni");
        JMenuItem setSenderEmailItem = new JMenuItem("Imposta Email Mittente");
        JMenuItem entiMenuItem = new JMenuItem("Elenco Enti");
        entiMenuItem.addActionListener(e -> openEntiForm());

        JMenuItem entiMailItem = new JMenuItem("Elenco Mail");
        entiMailItem.addActionListener(e -> openMailEntiForm());
        setSenderEmailItem.addActionListener(e -> setSenderEmail());

        settingsMenu.add(setSenderEmailItem);
        settingsMenu.add(entiMenuItem);
        settingsMenu.add(entiMailItem);

        // Menu "File"
        JMenu menuFile = new JMenu("File");
        JMenuItem miCaricaCSV = new JMenuItem("Cancella dati e Carica nuovo CSV");
        JMenuItem miEsci = new JMenuItem("Esci");

        miCaricaCSV.addActionListener(e -> loadCSV());
        miEsci.addActionListener(e -> System.exit(0));

        menuFile.add(miCaricaCSV);
        menuFile.addSeparator();
        menuFile.add(miEsci);

        // Menu "Operazioni"
        JMenu menuOperazioni = new JMenu("Operazioni");
        JMenuItem miInviaComunicazioni = new JMenuItem("Invia Comunicazioni");
        menuOperazioni.add(miInviaComunicazioni);
        miInviaComunicazioni.addActionListener(e -> sendEmails());

        // Menu "Guida"
        JMenu menuGuida = new JMenu("Guida");
        JMenuItem miGuida = new JMenuItem("Guida");
        miGuida.addActionListener(e -> showGuida());
        menuGuida.add(miGuida);

        // Aggiunta dei menu alla barra dei menu
        menuBar.add(menuFile);
        menuBar.add(menuOperazioni);
        menuBar.add(settingsMenu);
        menuBar.add(menuGuida);

        frame.setJMenuBar(menuBar);

        // Area di testo per i log
        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scrollPaneLog = new JScrollPane(logArea);

        // Creazione della JTable con il modello
        model = new DefaultTableModel(new Object[]{"Ente", "Descrizione Ente", "Totale Importi", "Email", "Crea eml"}, 0){
            @Override
            public boolean isCellEditable(int row, int column) {
                // Rendi la tabella completamente non editabile
                return column == 4;
            }
        };
        // Crea il filtro e lo aggiunge
         //FilterPanel filterPanel = new FilterPanel(new FilterPanel.FilterListener() {
         //      @Override
         //   public void applyFilters(String ente, String dipendente, String importo,) {
         //       // Applica i filtri e aggiorna la tabella
         //       updateTableData(ente, dipendente, importo);
        //    }
        //});

        table = new JTable(model);
        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) { // Rileva doppio clic
                    int row = table.getSelectedRow();
                    if (row != -1) {
                        String ente = (String) model.getValueAt(row, 0); // Ottieni il nome dell'ente
                        // Apri il form con i dettagli dell'ente
                        new DettagliEnteForm(connection, ente);
                    }
                }
            }});
        table.getColumnModel().getColumn(2).setCellRenderer(new DecimalFormatRenderer());

        TableColumn enteColumn = table.getColumnModel().getColumn(0); // Colonna "Ente"
        enteColumn.setPreferredWidth(50);  // Larghezza preferita
        enteColumn.setMinWidth(50);        // Larghezza minima
        enteColumn.setMaxWidth(50);        // Larghezza massima

        TableColumn dipendenteColumn = table.getColumnModel().getColumn(1); // Colonna "descrizio"
        dipendenteColumn.setPreferredWidth(200);  // Larghezza preferita
        dipendenteColumn.setMinWidth(200);        // Larghezza minima

        TableColumn importoColumn = table.getColumnModel().getColumn(2); // Colonna "Importo"
        importoColumn.setPreferredWidth(10);   // Larghezza preferita
        importoColumn.setMinWidth(80);
        importoColumn.setMaxWidth(200); 

        TableColumn emailColumn = table.getColumnModel().getColumn(3); // Colonna "email"
        emailColumn.setPreferredWidth(200);   // Larghezza preferita
        emailColumn.setMinWidth(200);
        emailColumn.setMaxWidth(300); 

        TableColumn geneColumn = table.getColumnModel().getColumn(4); // Colonna "genera"
        geneColumn.setPreferredWidth(100);   // Larghezza preferita
        geneColumn.setMinWidth(100);
        geneColumn.setMaxWidth(100); 

        JScrollPane scrollPaneTable = new JScrollPane(table);

        // Aggiunta della ButtonColumn alla colonna "Azione"
        ButtonColumn buttonColumn = new ButtonColumn(table, 4);
        buttonColumn.setActionListener(this::createEmlFileForRow);

        // Layout principale
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollPaneTable, scrollPaneLog);
        splitPane.setDividerLocation(300);
        frame.add(splitPane);

        frame.setVisible(true);
    }

    private void showGuida() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        java.net.URL imageUrl = GestioneSaldiEnti.class.getResource("/guida_estrapolazione_sign.png");
        ImageIcon icon = imageUrl != null ? new ImageIcon(imageUrl) : null;
        JLabel imageLabel = new JLabel();
        if (icon != null && icon.getIconWidth() > 0) {
            imageLabel.setIcon(icon);
        } else {
            imageLabel.setText("Immagine guida_estrapolazione_sign.png non trovata in resources.");
        }

        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setText(
            "Guida rapida:\n" +
            "Qui in alto trovi la guida per estrapolare il csv da CSA\n" +
            "\n" +
            "1) Carica il CSV dal menu File.\n" +
            "2) Verifica gli enti e le email.\n" +
            "3) Invia le comunicazioni dal menu Operazioni o cliccando il tasto genera\n"
        );

        panel.add(new JScrollPane(imageLabel), BorderLayout.CENTER);
        panel.add(new JScrollPane(textArea), BorderLayout.SOUTH);

        JDialog dialog = new JDialog((JFrame) null, "Guida", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.getContentPane().add(panel);
        dialog.setSize(800, 600);
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
    }

    // Metodo per aggiornare i dati della tabella in base ai filtri
    private void updateTableData(String ente, String ente_descr, String email,String totaleimporti) {
        model.setRowCount(0);  // Cancella i dati esistenti

        String query = """
        
        SELECT e.ente, e.ente_descr, SUM(e.importo) AS totale_importi, em.email
            FROM enti_saldi e
            right JOIN email_enti em ON e.ente = em.ente
            LEFT JOIN enti et ON em.ente = et.ente
            where et.abilitato = TRUE
        """;
        
        if (!ente.isEmpty()) {
            query += " AND e.ente LIKE ?";
        }
        if (!ente_descr.isEmpty()) {
            query += " AND e.ente_descr LIKE ?";
        }
        //if (!totaleimporti.isEmpty()) {
        //    query += " AND e.importo LIKE ?";
        //}

        query += """
                GROUP BY e.ente
                HAVING SUM(e.importo) > 0
                order by e.ente_descr;
                """;

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            int paramIndex = 1;

            if (!ente.isEmpty()) {
                stmt.setString(paramIndex++, "%" + ente + "%");
            }
            if (!ente_descr.isEmpty()) {
                stmt.setString(paramIndex++, "%" + ente_descr + "%");
            }
            //if (!totaleimporti.isEmpty()) {
            //    stmt.setDouble(paramIndex++, Double.parseDouble(totaleimporti));
            //}

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String enteValue = rs.getString("ente");
                String ente_descrValue = rs.getString("ente_descr");
                double totaleimportiValue = rs.getDouble("totale_importi");
                String emailValue = rs.getString("email");

                model.addRow(new Object[]{enteValue, ente_descrValue, totaleimportiValue,emailValue,"Genera"});
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Errore durante il caricamento dei dati.", "Errore", JOptionPane.ERROR_MESSAGE);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null, "Inserisci un importo valido.", "Errore", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openMailEntiForm() {
        // Crea e mostra la finestra per la gestione degli enti
        new ElencoMailForm(connection);
    }

    private void openEntiForm() {
        // Crea e mostra la finestra per la gestione degli enti
        GestioneEntiForm enti = new GestioneEntiForm(connection);
        enti.showEntiForm();
    }

    private void setSenderEmail() {
        log("Area Impostazioni e Modifice mittente e-mail");
        String currentEmail = getSenderEmail();
        String newEmail = JOptionPane.showInputDialog(null, "Inserisci l'indirizzo email del mittente:", currentEmail);
        if (newEmail != null && !newEmail.isEmpty()) {
            saveSenderEmail(newEmail);
        }
    }

    // Metodo per ottenere l'email del mittente dal database
    private String getSenderEmail() {
        String email = "nome.cognome@uniparthenope.it"; // Default value
        String query = "SELECT valore FROM impostazioni WHERE chiave = 'mittente_email'";
        try (PreparedStatement stmt = connection.prepareStatement(query);
            ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                email = rs.getString("valore");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return email;
    }

    // Metodo per salvare l'email del mittente nel database
    private void saveSenderEmail(String email) {
        String query = "INSERT OR REPLACE INTO impostazioni (chiave, valore) VALUES ('mittente_email', ?)";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, email);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }



    private void log(String message) {
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }

     private void loadCSV() {
        CsvFileChooserExtension fileChooser = new CsvFileChooserExtension();
        int result = fileChooser.showOpenDialog(null);
        clearPreviousData();
        if (result == CsvFileChooserExtension.APPROVE_OPTION) {
            String filePath = fileChooser.getSelectedFile().getAbsolutePath();
            log("Caricamento del file CSV: " + filePath);
            importCSVData(filePath);
            checkMissingEmails();
            // Creazione dell'istanza di GestioneEntiForm e utilizzo del metodo insertOrUpdateEnte
            loadTableData(); // Ricarica i dati dopo aver importato il CSV
        }
    } 

    /* private void loadCSV() {
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(null);
        clearPreviousData();
        if (result == JFileChooser.APPROVE_OPTION) {
            String filePath = fileChooser.getSelectedFile().getAbsolutePath();
            log("Caricamento del file CSV: " + filePath);
            importCSVData(filePath);
            checkMissingEmails();
            // Creazione dell'istanza di GestioneEntiForm e utilizzo del metodo insertOrUpdateEnte
            loadTableData(); // Ricarica i dati dopo aver importato il CSV
        }
    } */
    private void clearPreviousData() {
        String deleteFromEntiSaldi = "DELETE FROM enti_saldi";
        
        try (PreparedStatement stmt1 = connection.prepareStatement(deleteFromEntiSaldi)){
            stmt1.executeUpdate();
            
            log("Dati precedenti cancellati con successo.");
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Errore durante la cancellazione dei dati precedenti.");
        }
    }
    private void importCSVData(String filePath) {
        //String insertQuery = "INSERT INTO enti_saldi (ente, dipendente, importo) VALUES (?, ?, ?)";
        String insertQuery = "INSERT INTO enti_saldi (ente, ente_descr, voce, matricola, nome, cod_fisc, importo) VALUES (?, ?, ?, ?, ?, ?, ?)";
    
        try (BufferedReader br = new BufferedReader(new FileReader(filePath));
             PreparedStatement pstmt = connection.prepareStatement(insertQuery)) {
            String line;
            line = br.readLine(); // Supponiamo che ci sia un'intestazione
            String[] headers = line.split(";");
            Map<String, Integer> fieldPositions = getFieldPositions(headers);

            // Verifica che tutti i campi richiesti siano presenti
            List<String> requiredFields = List.of("ENTE", "ENTE_DESCR", "VOCE", "MATRICOLA", "NOME", "COD_FISC", "IMP_TOT");
            if (!fieldPositions.keySet().containsAll(requiredFields)) {
                log("Errore: uno o più campi richiesti non sono presenti nell'intestazione del CSV.");
                log("Campi trovati: " + fieldPositions.keySet());
                log("Campi richiesti: " + requiredFields);
                return;
            }
            
            while ((line = br.readLine()) != null) {
                String[] values = line.split(";");
                //if (values.length < 3) {
                //    values = line.split(",");
                //}
                // Controlla che l'indice sia valido prima di accedere al valore
            String ente = getValueByPosition(values, fieldPositions.get("ENTE"));
            String enteDescr = getValueByPosition(values, fieldPositions.get("ENTE_DESCR"));
            String voce = getValueByPosition(values, fieldPositions.get("VOCE"));
            String matricola = getValueByPosition(values, fieldPositions.get("MATRICOLA"));
            String nome = getValueByPosition(values, fieldPositions.get("NOME"));
            String codFisc = getValueByPosition(values, fieldPositions.get("COD_FISC"));
            String importoString = getValueByPosition(values, fieldPositions.get("IMP_TOT")).replace(",", ".");
            if (ente == null || enteDescr == null || voce == null || matricola == null || nome == null || codFisc == null || importoString == null) {
                log("Errore: riga con dati mancanti, salto la riga: " + line);
                continue;
            }    
            if (values.length >= 3) {
                    //String ente = values[0].trim();
                    //String dipendente = values[1].trim();
                    //String importoString = values[2].trim().replace(",", ".");
                    try {
                        double importo = Double.parseDouble(importoString);
                        pstmt.setString(1, ente);
                        pstmt.setString(2, enteDescr);
                        pstmt.setString(3, voce);
                        pstmt.setString(4, matricola);
                        pstmt.setString(5, nome);
                        pstmt.setString(6, codFisc);
                        pstmt.setDouble(7, importo);
                        pstmt.addBatch();
                        // Creazione dell'istanza di GestioneEntiForm e utilizzo del metodo insertOrUpdateEnte
                        GestioneEntiForm gestioneEntiForm = new GestioneEntiForm(connection);
                        gestioneEntiForm.insertOrUpdateEnte(ente, enteDescr);
                    } catch (NumberFormatException e) {
                        log("Errore nel parsing del numero: " + importoString);
                    }
                }
            }
            pstmt.executeBatch();
            log("Importazione completata con successo.");
        } catch (IOException | SQLException e) {
            e.printStackTrace();
            log("Errore durante l'importazione dei dati: " + e.getMessage());
        }
    }
    private Map<String, Integer> getFieldPositions(String[] headers) {
        Map<String, Integer> positions = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            String header = headers[i].trim().toUpperCase(); // Converte l'intestazione a maiuscolo per evitare problemi di maiuscole/minuscole
            positions.put(header, i);
        }
        return positions;
    }
    
    // Metodo per ottenere il valore dalla posizione se esiste
    private String getValueByPosition(String[] values, Integer position) {
        if (position != null && position >= 0 && position < values.length) {
            return values[position].trim();
        }
        return null; // Restituisce null se la posizione non è valida
    }
    
    
    private void checkMissingEmails() {
        String query = """
                SELECT DISTINCT ente ,ente_descr FROM enti_saldi
                WHERE ente NOT IN (SELECT ente FROM email_enti)
                group by ente
                order by ente_descr
                """;
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String ente = rs.getString("ente");
                String enteDescr = rs.getString("ente_descr");
                String email = JOptionPane.showInputDialog(null,
                        "Inserisci l'email per l'ente: " + enteDescr,
                        "Email Mancante",
                        JOptionPane.PLAIN_MESSAGE);
                if (email != null && !email.isEmpty()) {
                    insertEnte(ente, email);
                    log("Email per l'ente " + ente + " aggiunta.");
                } else {
                    insertEnte(ente, null);
                    log("Email per l'ente " + ente + " non inserita.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            log("Errore durante la verifica delle email mancanti: " + e.getMessage());
        }
    }

    private void sendEmails() {
        Map<String, String> entiEmails = getEntiEmails();
        log("Inizio invio delle email...");
        for (Map.Entry<String, String> entry : entiEmails.entrySet()) {
            String ente = entry.getKey();
            String email = entry.getValue();
            sendEmail(ente, email);
        }
        log("Invio delle email completato.");
    }

    private void cleanupGeneratedFiles() {
        File dir = new File(".");
        File[] files = dir.listFiles((d, name) ->
            (name.startsWith("email_") && name.endsWith(".eml")) ||
            (name.startsWith("ente_") && (name.endsWith(".csv") || name.endsWith(".pdf")))
        );
        if (files == null || files.length == 0) {
            log("Nessun file generato da cancellare.");
            return;
        }

        for (File f : files) {
            if (!f.delete()) {
                log("Impossibile cancellare: " + f.getName());
            }
        }
    }

    private void sendEmail(String ente, String email) {
        String query = "SELECT nome, importo FROM enti_saldi WHERE ente = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, ente);
            try (ResultSet rs = stmt.executeQuery()) {
                StringBuilder bodyBuilder = new StringBuilder();
                bodyBuilder.append("Spett.le ").append(ente).append(",\n\n");
                bodyBuilder.append("in allegato i tabulati di dettaglio del versamento delle trattenute effettuate dalle retribuzioni dei nostri dipendenti a cura dello scrivente ufficio del mese scorso\n");
                //while (rs.next()) {
                //    String nome = rs.getString("nome");
                //    double importo = rs.getDouble("importo");
                //    bodyBuilder.append("Dipendente: ").append(nome)
                //            .append(" - Importo: ").append(importo).append("\n");
                //}
                bodyBuilder.append("Università degli Studi di Napoli \"Parthenope\"\\nUfficio Stipendi ed Emolumenti al Personale Esterno\\nVia Amm. F. Acton, 38 - 80133 Napoli\\n+39 081 547 5808 -5881 -5649 -4428 -5816\r\n");

                String subject = "Dettagli versamento trattenute mensili -  " + ente;
                String bodyText = bodyBuilder.toString();
                String htmlText = """
                <html>
                    <head>
                        <title></title>
                    </head>
                    <body>
                        <meta http-equiv=3D"Content-Type" content=3D"text/html; charset=3Diso-8859-=
                        1">
                        <style type=3D"text/css" style=3D"display:none;"> P {margin-top:0;margin-bo=
                        ttom:0;} </style>
                    </body>
                </html>
                """;

                String emlFileName = "email_" + ente + ".eml";

                createEmlFile(email, subject, bodyText,htmlText, emlFileName,ente);
                log("Email per l'ente " + ente + " generata.");

                Desktop.getDesktop().open(new File(emlFileName));

            }
        } catch (SQLException | IOException e) {
            e.printStackTrace();
            log("Errore durante l'invio dell'email all'ente " + ente + ": " + e.getMessage());
        }
    }
    
    private Map<String, String> getEntiEmails() {
        Map<String, String> entiEmails = new HashMap<>();
        String query = "SELECT ente, email FROM email_enti";
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                entiEmails.put(rs.getString("ente"), rs.getString("email"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            log("Errore nel recupero delle email degli enti: " + e.getMessage());
        }
        return entiEmails;
    }

   public void insertEnte(String ente, String email) throws SQLException {
    String sql;
    PreparedStatement preparedStatement;

    if (email != null && !email.trim().isEmpty()) {
        sql = "INSERT INTO email_enti (ente, email) VALUES (?, ?)";
        preparedStatement = connection.prepareStatement(sql);
        preparedStatement.setString(1, ente);
        preparedStatement.setString(2, email);
    } else {
        sql = "INSERT INTO email_enti (ente) VALUES (?)";
        preparedStatement = connection.prepareStatement(sql);
        preparedStatement.setString(1, ente);
    }

    preparedStatement.executeUpdate();
    preparedStatement.close();
}

    private void loadTableData() {
        model.setRowCount(0); // Pulisce il modello prima di caricare i dati
        String query = """
            SELECT e.ente, e.ente_descr, SUM(e.importo) AS totale_importi, em.email
            FROM enti_saldi e
            LEFT JOIN email_enti em ON e.ente = em.ente
            LEFT JOIN enti et ON em.ente = et.ente
            where et.abilitato = TRUE
            GROUP BY e.ente
            HAVING SUM(e.importo) > 0
            order by e.ente_descr
                """;
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String ente = rs.getString("ente");
                String enteDescr = rs.getString("ente_descr");
                double totaleImporti = rs.getDouble("totale_importi");
                String email = rs.getString("email");
                model.addRow(new Object[]{ente, enteDescr,totaleImporti, email, "Genera"});
            }
            log("Dati caricati nella tabella.");
        } catch (SQLException e) {
            e.printStackTrace();
            log("Errore nel caricamento dei dati: " + e.getMessage());
        }
    }

    private void createEmlFileForRow(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row == -1) {
            log("Nessuna riga selezionata.");
            return;
        }

        String ente = (String) table.getValueAt(row, 0);
        String enteDescr = (String) table.getValueAt(row, 1);
        double totaleImporti  = (double) table.getValueAt(row, 2);
        String email = (String) table.getValueAt(row, 3);

        String subject = "Dettagli versamento trattenute mensili -  " + enteDescr ;
        String bodyText = "Spett.le " + enteDescr + ",\n\n" +
                "in allegato i tabulati di dettaglio del versamento delle trattenute effettuate dalle retribuzioni dei nostri dipendenti nel mese scorso a cura dello scrivente ufficio." + "\n" +
                ""+ "\n\n" +
                "Cordiali saluti,\n\n\n\n\nUniversità degli Studi di Napoli Parthenope \n Ufficio Stipendi ed Emolumenti al Personale Esterno \n Via Amm. F. Acton, 38 - 80133 Napoli \n +39 081 547 5808 -5881 -5649 -4428 -5816";
        String htmlText = """
            <html>
                <head>
                <meta http-equiv=3D"Content-Type" content=3D"text/html; charset=3Diso-8859-=
                1">
                <style type=3D"text/css" style=3D"display:none;"> P {margin-top:0;margin-bo=
                ttom:0;} </style>
                </head>
                </body>
                </html>
            """;

        String emlFileName = "email_" + ente + ".eml";

        createEmlFile(email, subject, bodyText,htmlText, emlFileName,ente);
        log("Email per l'ente " + enteDescr + " generata.");
        // Apri il file .eml generato automaticamente
        /* try {
            Desktop.getDesktop().open(new File(emlFileName));
        } catch (IOException er) {
            er.printStackTrace();
            log("Errore durante l'apertura del file .eml: " + er.getMessage());
        } */
         try {
            File emlFile = new File(emlFileName);
            
            // Verifica se il file esiste
            if (emlFile.exists() && !emlFile.isDirectory()) {
                // Se il file esiste, aprilo con il desktop
                Desktop.getDesktop().open(emlFile);
            } else {
                // Se il file non esiste, mostra un messaggio all'utente
                JOptionPane.showMessageDialog(null, "Il file " + emlFileName + " non esiste.", "Errore", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException f) {
            f.printStackTrace();
            JOptionPane.showMessageDialog(null, "Si è verificato un errore durante l'apertura del file: " + f.getMessage(), "Errore", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createEmlFile(String to, String subject, String bodyText, String htmlText,String emlFileName,String ente) {
        if (to == null || to.isEmpty()) {
            JOptionPane.showMessageDialog(null, "L'indirizzo email non è valorizzato. Per favore, inserisci un'email valida.", "Errore", JOptionPane.WARNING_MESSAGE);
            return; // Esci dal metodo senza generare il file .eml
        }
        
        
        Properties props = new Properties();
        Session session = Session.getInstance(props, null);
        String senderEmail = getSenderEmail();

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(senderEmail));
            // Supporta più indirizzi separati da virgola o punto e virgola
            String normalized = to.replace(";", ",");
            InternetAddress[] recipients = InternetAddress.parse(normalized, true);
            if (recipients.length == 0) {
                JOptionPane.showMessageDialog(null, "Nessun destinatario valido trovato.", "Errore", JOptionPane.WARNING_MESSAGE);
                return;
            }
            message.addRecipients(Message.RecipientType.TO, recipients);
            message.setSubject(subject);

            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setText(bodyText, "iso-8859-1", "plain"); 
            textPart.setHeader("Content-Transfer-Encoding", "quoted-printable");
            textPart.setText(bodyText);

            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(htmlText, "text/html; charset=UTF-8");
            htmlPart.setHeader("Content-Transfer-Encoding", "quoted-printable");
            // Usa FileGenerator per creare file CSV e PDF
            FileGenerator FG = new FileGenerator(connection);
            File csvFile =  FG.generateFile(ente, "csv");
            File pdfFile =  FG.generateFile(ente, "pdf");
              // Crea la parte per l'allegato CSV
            MimeBodyPart csvPart = new MimeBodyPart();
            csvPart.attachFile(csvFile);  // Allegato CSV

            // Crea la parte per l'allegato PDF
            MimeBodyPart pdfPart = new MimeBodyPart();
            pdfPart.attachFile(pdfFile);  // Allegato PDF
            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(textPart);
            multipart.addBodyPart(htmlPart);
            multipart.addBodyPart(csvPart);
            multipart.addBodyPart(pdfPart);
            message.setContent(multipart);

            message.setHeader("X-Unsent", "1");

            try (FileOutputStream fos = new FileOutputStream(emlFileName)) {
                message.writeTo(fos);
            }

        } catch (MessagingException | IOException e) {
            e.printStackTrace();
            log("Errore durante la creazione del file .eml: " + e.getMessage());
        }
    }

    static class DecimalFormatRenderer extends DefaultTableCellRenderer {
        private static final DecimalFormat formatter = new DecimalFormat("#,##0.00");

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            // Se il valore è un numero, applica la formattazione
            if (value instanceof Number) {
                value = formatter.format(((Number) value).doubleValue());
            }
            return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }
        
        public DecimalFormatRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT); // Allinea il testo a sinistra
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String[] readProjectInfoFromPom() {
        File pomFile = new File("pom.xml");
        if (!pomFile.exists()) {
            return null;
        }
        try {
            javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            javax.xml.parsers.DocumentBuilder builder = factory.newDocumentBuilder();
            org.w3c.dom.Document doc = builder.parse(pomFile);
            org.w3c.dom.Element project = doc.getDocumentElement();

            String artifactId = getTagText(project, "artifactId");
            String version = getTagText(project, "version");
            if (isBlank(artifactId) && isBlank(version)) {
                return null;
            }
            return new String[]{artifactId, version};
        } catch (Exception e) {
            return null;
        }
    }

    private static String getTagText(org.w3c.dom.Element parent, String tagName) {
        org.w3c.dom.NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes == null || nodes.getLength() == 0) {
            return null;
        }
        org.w3c.dom.Node node = nodes.item(0);
        if (node == null) {
            return null;
        }
        String text = node.getTextContent();
        return text != null ? text.trim() : null;
    }
    public static void main(String[] args) {
        SplashScreens splash = new SplashScreens();
        splash.showSplash();

        // Avvia l'applicazione principale
    
        SwingUtilities.invokeLater(GestioneSaldiEnti::new);
    }
}


