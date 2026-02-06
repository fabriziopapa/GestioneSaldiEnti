package com.stipendi;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Base64;
import java.time.YearMonth;
import java.util.Locale;

public class OutlookDeeplinkComposer {

    private static final String BASE_URL = "https://outlook.office.com/mail/deeplink/compose";
    private static final int URL_WARNING_LENGTH = 3500;

    public static String encodeFileToBase64(File file) throws IOException {
        byte[] bytes = Files.readAllBytes(file.toPath());
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static String buildPlainTextBody(String introText, Map<String, File> attachments) throws IOException {
        StringBuilder sb = new StringBuilder();
        if (introText != null && !introText.isBlank()) {
            sb.append(introText).append("\n\n");
        }
        if (attachments != null && !attachments.isEmpty()) {
            for (Map.Entry<String, File> entry : attachments.entrySet()) {
                String label = entry.getKey();
                File file = entry.getValue();
                String base64 = encodeFileToBase64(file);
                sb.append("=== FILE: ").append(label).append(" (BASE64) ===\n");
                sb.append(base64).append("\n");
                sb.append("=== FINE FILE: ").append(label).append(" ===\n\n");
            }
        }
        return sb.toString().trim();
    }

    public static String buildHtmlBody(String introHtml, Map<String, File> attachments) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html lang=\"it\">\n");
        sb.append("<head>\n");
        sb.append("  <meta charset=\"UTF-8\" />\n");
        sb.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\" />\n");
        sb.append("  <title>Comunicazione Stipendi</title>\n");
        sb.append("  <style>\n");
        sb.append("    body { font-family: Arial, sans-serif; font-size: 14px; color: #1f2937; }\n");
        sb.append("    h1 { font-size: 18px; margin: 0 0 12px 0; }\n");
        sb.append("    .box { border: 1px solid #e5e7eb; padding: 12px; margin: 12px 0; }\n");
        sb.append("    pre { white-space: pre-wrap; word-break: break-all; font-family: Consolas, monospace; font-size: 12px; }\n");
        sb.append("  </style>\n");
        sb.append("</head>\n");
        sb.append("<body>\n");
        if (introHtml != null && !introHtml.isBlank()) {
            sb.append("  <p>").append(introHtml).append("</p>\n");
        }
        if (attachments != null && !attachments.isEmpty()) {
            for (Map.Entry<String, File> entry : attachments.entrySet()) {
                String label = entry.getKey();
                File file = entry.getValue();
                String base64 = encodeFileToBase64(file);
                sb.append("  <div class=\"box\">\n");
                sb.append("    <strong>FILE: ").append(escapeHtml(label)).append(" (BASE64)</strong>\n");
                sb.append("    <pre>").append(base64).append("</pre>\n");
                sb.append("  </div>\n");
            }
        }
        sb.append("</body>\n");
        sb.append("</html>\n");
        return sb.toString();
    }

    public static String buildCombinedBody(String plainTextBody, String htmlBody) {
        StringBuilder sb = new StringBuilder();
        if (plainTextBody != null && !plainTextBody.isBlank()) {
            sb.append(plainTextBody.trim()).append("\n\n");
        }
        if (htmlBody != null && !htmlBody.isBlank()) {
            sb.append("----- HTML VERSION -----\n");
            sb.append(htmlBody.trim());
        }
        return sb.toString();
    }

    public static String buildComposeUrl(String to, String subject, String body) {
        StringBuilder url = new StringBuilder(BASE_URL);
        url.append("?to=").append(encodeParam(to));
        url.append("&subject=").append(encodeParam(subject));
        url.append("&body=").append(encodeParam(body));
        warnIfUrlTooLong(url.length());
        return url.toString();
    }

    private static String encodeParam(String value) {
        if (value == null) {
            return "";
        }
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void warnIfUrlTooLong(int length) {
        if (length > URL_WARNING_LENGTH) {
            System.err.println("ATTENZIONE: URL compose molto lungo (" + length + " caratteri).");
            System.err.println("Potrebbe non aprirsi correttamente in Outlook Web.");
        }
    }

    private static String escapeHtml(String value) {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    public static String buildIntroText(String enteDescr, String meseRif) {
        return "Spett.le " + enteDescr + ",\n" +
            "in allegato i tabulati di dettaglio del versamento delle trattenute effettuate dalle retribuzioni dei nostri dipendenti a cura dello scrivente ufficio nel mese di " + meseRif + ".\n" +
            "Cordiali saluti.";
    }

    public static String buildIntroHtml(String enteDescr, String meseRif) {
        return "Spett.le " + escapeHtml(enteDescr) + ",<br/>" +
            "in allegato i tabulati di dettaglio del versamento delle trattenute effettuate dalle retribuzioni dei nostri dipendenti a cura dello scrivente ufficio nel mese di <strong>" + escapeHtml(meseRif) + "</strong>.<br/>" +
            "Cordiali saluti.";
    }

    public static String formatItalianMonthYear(YearMonth yearMonth) {
        String[] mesi = {
            "Gennaio","Febbraio","Marzo","Aprile","Maggio","Giugno",
            "Luglio","Agosto","Settembre","Ottobre","Novembre","Dicembre"
        };
        String month = mesi[yearMonth.getMonthValue() - 1];
        return month + " " + yearMonth.getYear();
    }

    /*
    Uso della classe nel progetto "stipendi" (esempio):

    1) Prepara i file da includere nel body (CSV + PDF):
       Map<String, File> attachments = new LinkedHashMap<>();
       attachments.put("ente_S14029.csv", new File("ente_S14029.csv"));
       attachments.put("ente_S14029.pdf", new File("ente_S14029.pdf"));

    2) Imposta i parametri dell'ente e del periodo:
       String enteDescr = "FGU Dipartimento Universita";
       int mese = 12;
       int anno = 2025;
       YearMonth ym = YearMonth.of(anno, mese);
       String meseRif = OutlookDeeplinkComposer.formatItalianMonthYear(ym);

    3) Genera i testi (plain + HTML) e unisci:
       String introText = OutlookDeeplinkComposer.buildIntroText(enteDescr, meseRif);
       String introHtml = OutlookDeeplinkComposer.buildIntroHtml(enteDescr, meseRif);
       String plainTextBody = OutlookDeeplinkComposer.buildPlainTextBody(introText, attachments);
       String htmlBody = OutlookDeeplinkComposer.buildHtmlBody(introHtml, attachments);
       String combinedBody = OutlookDeeplinkComposer.buildCombinedBody(plainTextBody, htmlBody);

    4) Costruisci l'URL di Outlook Web:
       String url = OutlookDeeplinkComposer.buildComposeUrl(
           "destinatario@esempio.it",
           "Dettagli versamento trattenute mensili",
           combinedBody
       );

    5) Apri l'URL con Desktop (esempio):
       Desktop.getDesktop().browse(URI.create(url));
    */
}
