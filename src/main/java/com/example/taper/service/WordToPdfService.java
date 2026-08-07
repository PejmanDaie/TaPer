package com.example.taper.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;

@Service
public class WordToPdfService {

    private static final Logger log = LoggerFactory.getLogger(WordToPdfService.class);

    public byte[] convertWordToPdf(byte[] wordContent) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            File tempWordFile = File.createTempFile("resume_", ".docx");
            FileOutputStream wordFos = new FileOutputStream(tempWordFile);
            wordFos.write(wordContent);
            wordFos.close();

            File tempPdfFile = File.createTempFile("resume_", ".pdf");

            ProcessBuilder pb = new ProcessBuilder(
                    "libreoffice", "--headless", "--convert-to", "pdf",
                    "--outdir", tempPdfFile.getParent(),
                    tempWordFile.getAbsolutePath()
            );
            pb.redirectErrorStream(true);

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                log.warn("LibreOffice conversion returned exit code: {}", exitCode);
            }

            if (tempPdfFile.exists()) {
                FileInputStream pdfFis = new FileInputStream(tempPdfFile);
                byte[] pdfBytes = pdfFis.readAllBytes();
                pdfFis.close();

                tempWordFile.delete();
                tempPdfFile.delete();

                log.debug("Successfully converted Word to PDF");
                return pdfBytes;
            } else {
                log.warn("PDF file was not created by LibreOffice");
                return wordContent;
            }
        } catch (IOException | InterruptedException e) {
            log.warn("Error converting Word to PDF using LibreOffice, returning Word file as fallback", e);
            return wordContent;
        }
    }
}
