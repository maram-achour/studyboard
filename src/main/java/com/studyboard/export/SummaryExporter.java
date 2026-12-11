package com.studyboard.export;

import com.studyboard.model.QuizQuestion;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Export du resume (et du QCM) en PDF ou Word (.docx), sans bibliotheque externe :
 * le PDF est ecrit a la main (police Helvetica, encodage cp1252) et le .docx est une archive zip de XML.
 */
public final class SummaryExporter {
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private static final int MAX_CHARS = 88;
    private static final int LINES_PER_PAGE = 46;

    private SummaryExporter() {
    }

    /** Une ligne de document : texte + style (0 = normal, 1 = titre, 2 = sous-titre). */
    private record Line(String text, int style) {
    }

    private static List<Line> buildLines(String title, String subject, String summary, List<QuizQuestion> questions) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(title, 1));
        if (subject != null && !subject.isBlank()) {
            lines.add(new Line("Matiere : " + subject, 0));
        }
        lines.add(new Line("", 0));
        lines.add(new Line("Resume", 2));
        for (String paragraph : summary.split("\\R")) {
            lines.add(new Line(paragraph, 0));
        }
        if (!questions.isEmpty()) {
            lines.add(new Line("", 0));
            lines.add(new Line("QCM", 2));
            int i = 1;
            for (QuizQuestion q : questions) {
                lines.add(new Line(i++ + ". " + q.question(), 0));
                for (int k = 0; k < q.options().size(); k++) {
                    lines.add(new Line("     " + (char) ('A' + k) + ") " + q.options().get(k), 0));
                }
                lines.add(new Line("", 0));
            }
            lines.add(new Line("Corrige", 2));
            i = 1;
            for (QuizQuestion q : questions) {
                lines.add(new Line(i++ + ". " + (char) ('A' + q.answerIndex()) + " - " + q.options().get(q.answerIndex()), 0));
            }
        }
        return lines;
    }

    // ------------------------------------------------------------------ PDF

    public static void exportPdf(Path file, String title, String subject, String summary,
                                 List<QuizQuestion> questions) throws IOException {
        List<Line> wrapped = new ArrayList<>();
        for (Line l : buildLines(title, subject, summary, questions)) {
            int max = l.style() == 1 ? 50 : MAX_CHARS;
            for (String part : wrap(l.text(), max)) {
                wrapped.add(new Line(part, l.style()));
            }
        }

        List<List<Line>> pages = new ArrayList<>();
        for (int i = 0; i < wrapped.size(); i += LINES_PER_PAGE) {
            pages.add(wrapped.subList(i, Math.min(wrapped.size(), i + LINES_PER_PAGE)));
        }
        if (pages.isEmpty()) {
            pages.add(List.of());
        }

        // Objets : 1 catalogue, 2 pages, 3 police normale, 4 police grasse, puis (page, contenu) par page.
        int n = pages.size();
        List<byte[]> objects = new ArrayList<>();
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < n; p++) {
            kids.append(5 + 2 * p).append(" 0 R ");
        }
        objects.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + n + " >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        for (int p = 0; p < n; p++) {
            int contentObj = 6 + 2 * p;
            objects.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentObj + " 0 R >>"));
            byte[] stream = pageStream(pages.get(p));
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            o.writeBytes(ascii("<< /Length " + stream.length + " >>\nstream\n"));
            o.writeBytes(stream);
            o.writeBytes(ascii("\nendstream"));
            objects.add(o.toByteArray());
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(ascii("%PDF-1.4\n"));
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(out.size());
            out.writeBytes(ascii((i + 1) + " 0 obj\n"));
            out.writeBytes(objects.get(i));
            out.writeBytes(ascii("\nendobj\n"));
        }
        int xref = out.size();
        out.writeBytes(ascii("xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n"));
        for (int off : offsets) {
            out.writeBytes(ascii(String.format("%010d 00000 n \n", off)));
        }
        out.writeBytes(ascii("trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n"));
        Files.write(file, out.toByteArray());
    }

    private static byte[] pageStream(List<Line> lines) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        int y = 790;
        for (Line l : lines) {
            if (!l.text().isBlank()) {
                String font = l.style() == 0 ? "/F1 11" : "/F2 " + (l.style() == 1 ? 20 : 14);
                o.writeBytes(ascii("BT " + font + " Tf 50 " + y + " Td ("));
                o.writeBytes(escapePdf(l.text()));
                o.writeBytes(ascii(") Tj ET\n"));
            }
            y -= l.style() == 1 ? 26 : 16;
        }
        return o.toByteArray();
    }

    private static byte[] escapePdf(String text) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte b : text.getBytes(CP1252)) {
            if (b == '(' || b == ')' || b == '\\') {
                o.write('\\');
            }
            o.write(b);
        }
        return o.toByteArray();
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** Coupe une ligne trop longue sur les espaces. */
    private static List<String> wrap(String text, int max) {
        List<String> result = new ArrayList<>();
        String indent = text.substring(0, text.length() - text.stripLeading().length());
        StringBuilder current = new StringBuilder();
        for (String word : text.strip().split(" ")) {
            if (current.length() > 0 && indent.length() + current.length() + word.length() + 1 > max) {
                result.add(indent + current);
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(word);
        }
        result.add(indent + current);
        return result;
    }

    // ----------------------------------------------------------------- DOCX

    public static void exportDocx(Path file, String title, String subject, String summary,
                                  List<QuizQuestion> questions) throws IOException {
        StringBuilder body = new StringBuilder();
        for (Line l : buildLines(title, subject, summary, questions)) {
            String size = switch (l.style()) {
                case 1 -> "<w:b/><w:sz w:val=\"44\"/>";
                case 2 -> "<w:b/><w:color w:val=\"2563EB\"/><w:sz w:val=\"30\"/>";
                default -> "<w:sz w:val=\"22\"/>";
            };
            body.append("<w:p><w:r><w:rPr>").append(size).append("</w:rPr><w:t xml:space=\"preserve\">")
                    .append(xml(l.text())).append("</w:t></w:r></w:p>");
        }
        String document = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>"
                + body + "</w:body></w:document>";
        String contentTypes = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/word/document.xml\" "
                + "ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>";
        String rels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" "
                + "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" "
                + "Target=\"word/document.xml\"/></Relationships>";

        try (OutputStream os = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(os)) {
            put(zip, "[Content_Types].xml", contentTypes);
            put(zip, "_rels/.rels", rels);
            put(zip, "word/document.xml", document);
        }
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String xml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
