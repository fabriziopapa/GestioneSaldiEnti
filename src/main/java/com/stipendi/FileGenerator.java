package com.stipendi;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
//import com.itextpdf.layout.element.Cell;

public class FileGenerator {
    
    private Connection connection;

    public FileGenerator(Connection connection) {
        this.connection = connection;
    }

    // Metodo principale per generare un file in base al tipo richiesto (PDF o CSV)
    public  File generateFile(String ente, String fileType) throws IOException {
        
        if (fileType.equalsIgnoreCase("csv")) {
            return generateCsvFile(ente);
        } else if (fileType.equalsIgnoreCase("pdf")) {
            return generatePdfFile(ente);
        } else {
            throw new IllegalArgumentException("Tipo di file non supportato: " + fileType);
        }
    }

    // Metodo per generare un file CSV
    private  File generateCsvFile(String ente) throws IOException {
    String filePath = "ente_" + ente + ".csv";
    File csvFile = new File(filePath);
    String query = "SELECT nome, voce, importo FROM enti_saldi WHERE ente = ?";
    
    try (PreparedStatement stmt = connection.prepareStatement(query)) {
        stmt.setString(1, ente);
        ResultSet rs = stmt.executeQuery();
        
        // Usa FileWriter e BufferedWriter fuori dal ciclo while per scrivere una sola volta il file
        try (FileWriter writer = new FileWriter(csvFile);
             BufferedWriter bufferedWriter = new BufferedWriter(writer)) {
            
            // Scrivi l'intestazione del file CSV
            bufferedWriter.write("nome;voce;importo");
            bufferedWriter.newLine();
            
            // Itera sul result set e scrivi ogni riga
            while (rs.next()) {
                String nominativo = rs.getString("nome");
                String voce = rs.getString("voce");
                double importo = rs.getDouble("importo");
                
                // Scrivi i dati nel CSV separati da ;
                bufferedWriter.write(nominativo + ";" + voce + ";" + importo);
                bufferedWriter.newLine();
                
                // Aggiungi la riga al modello (se usi un modello di tabella o simile)
                
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
    
    return csvFile;
    }


    // Metodo per generare un file PDF
    private File generatePdfFile(String ente) throws IOException {
        String filePath = "ente_" + ente + ".pdf";
        File pdfFile = new File(filePath);
        String query = "SELECT nome, voce, importo FROM enti_saldi WHERE ente = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, ente);
            ResultSet rs = stmt.executeQuery();
            try (PdfWriter writer = new PdfWriter(pdfFile)) {
                PdfDocument pdfDocument = new PdfDocument(writer);
                Document document = new Document(pdfDocument);

                // Aggiungi contenuto al PDF
                document.add(new Paragraph("Dettagli per l'ente: " + ente).setBold());
                document.add(new Paragraph("\n")); // Aggiungi uno spazio
                // Crea una tabella per visualizzare i dati
                float[] columnWidths = {200F, 200F, 100F};  // Larghezza delle colonne: Nome, Voce, Importo
                Table table = new Table(columnWidths);
                table.addHeaderCell("Nome");
                table.addHeaderCell("Voce");
                table.addHeaderCell("Importo");
                while (rs.next()) {
                     String nominativo = rs.getString("nome");
                    String voce = rs.getString("voce");
                    double importo = rs.getDouble("importo");
    
                    // Aggiungi i dati alla tabella
                    table.addCell(nominativo);
                    table.addCell(voce);
                    table.addCell(String.valueOf(importo));
    
                }

                document.add(table);
                document.close();
            }catch (IOException e) {
                e.printStackTrace();
            }
        }catch (SQLException e) {
            e.printStackTrace();          
        }
        return pdfFile;
    }
}

