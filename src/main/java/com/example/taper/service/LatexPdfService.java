package com.example.taper.service;

import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;

@Service
public class LatexPdfService {
    public byte[] render(String latex) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();
            String readable = latex.replaceAll("(?s)\\\\begin\\{document}", "")
                    .replaceAll("(?s)\\\\end\\{document}", "").replaceAll("\\\\[a-zA-Z]+(?:\\[[^]]*])?\\{([^}]*)}", "$1")
                    .replace("\\\\", "\n").replaceAll("[{}]", "");
            for (String line : readable.split("\\R")) if (!line.isBlank()) document.add(new Paragraph(line.strip()));
            document.close();
            return out.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Could not render resume PDF", e); }
    }
}
