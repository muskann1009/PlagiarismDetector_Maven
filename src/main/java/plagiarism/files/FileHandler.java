package plagiarism.files;

import plagiarism.model.ComparisonResult;
import plagiarism.model.CsvFormatException;
import plagiarism.model.Document;
import plagiarism.model.InvalidDocumentException;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.StreamTokenizer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// All file reading / writing lives here: character streams, byte streams, StreamTokenizer, CSV.
public class FileHandler {

    // ---------- character streams (text) ----------

    // Reads the text of a file. The file type is decided by the ending of the file name:
    //   .pdf -> PDFBox library, .docx -> Apache POI library, anything else -> plain text.
    public static String readFile(String path) throws IOException {
        String lower = path.toLowerCase();
        if (lower.endsWith(".pdf")) {
            return readPdf(path);
        }
        if (lower.endsWith(".docx")) {
            return readWord(path);
        }
        if (lower.endsWith(".doc")) {
            throw new IOException("Old .doc files are not supported - save the file as .docx");
        }
        return readTextFile(path);
    }

    // True for the file types the program can read.
    public static boolean isSupported(String fileName) {
        String lower = fileName.toLowerCase();
        return lower.endsWith(".txt") || lower.endsWith(".pdf") || lower.endsWith(".docx");
    }

    // PDF: PDFBox opens the file and PDFTextStripper pulls out the text.
    // (A scanned PDF is only a picture, so it has no text and is rejected later as an empty document.)
    private static String readPdf(String path) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(new File(path))) {
            return new PDFTextStripper().getText(pdf).replaceAll("\\s+", " ");
        }
    }

    // Word (.docx): Apache POI reads the paragraphs.
    private static String readWord(String path) throws IOException {
        try (FileInputStream in = new FileInputStream(path);
             XWPFDocument doc = new XWPFDocument(in);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText().replaceAll("\\s+", " ");
        } catch (RuntimeException e) {          // POI throws unchecked exceptions for a damaged file
            throw new IOException("Cannot read Word file: " + e.getMessage(), e);
        }
    }

    // Read a whole text file. FileInputStream (bytes) + InputStreamReader (bytes -> chars, UTF-8)
    // + BufferedReader (reads line by line). try-with-resources closes the file even on errors.
    private static String readTextFile(String path) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append(" ");
            }
        }
        return sb.toString();
    }

    // Read a file and turn it into a Document object.
    public static Document loadDocument(String path) throws IOException, InvalidDocumentException {
        String text = readFile(path);
        return new Document(new File(path).getName(), text);
    }

    // Write text to a file (character stream). Creates the folder if it is missing.
    public static void writeFile(String path, String content) throws IOException {
        File parent = new File(path).getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(path), StandardCharsets.UTF_8))) {
            bw.write(content);
        }
    }

    // ---------- byte streams ----------

    // Count the bytes in a file (FileInputStream reads one byte at a time, -1 = end of file).
    public static long countBytes(String path) throws IOException {
        long bytes = 0;
        try (FileInputStream in = new FileInputStream(path)) {
            while (in.read() != -1) {
                bytes++;
            }
        }
        return bytes;
    }

    // Copy a file (FileInputStream -> FileOutputStream) using a 4 KB buffer.
    public static void copyFile(String from, String to) throws IOException {
        try (FileInputStream in = new FileInputStream(from);
             FileOutputStream out = new FileOutputStream(to)) {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = in.read(buffer)) != -1) {
                out.write(buffer, 0, length);
            }
        }
    }

    // ---------- StreamTokenizer ----------

    // StreamTokenizer splits a stream into tokens (words, numbers, symbols). Here we count the words.
    public static int countWordsWithTokenizer(String path) throws IOException {
        int count = 0;
        try (FileReader fr = new FileReader(path)) {
            StreamTokenizer tokenizer = new StreamTokenizer(fr);
            while (tokenizer.nextToken() != StreamTokenizer.TT_EOF) {
                if (tokenizer.ttype == StreamTokenizer.TT_WORD) {
                    count++;
                }
            }
        }
        return count;
    }

    // ---------- CSV: collections <-> file ----------

    // Collection -> CSV file (export)
    public static void exportCsv(String path, List<ComparisonResult> results) throws IOException {
        StringBuilder sb = new StringBuilder("docA,docB,cosine,jaccard,phraseOverlap,finalScore\n");
        for (ComparisonResult r : results) {
            sb.append(String.format("%s,%s,%.2f,%.2f,%.2f,%.2f%n",
                    cleanName(r.getDocA()), cleanName(r.getDocB()), r.getCosine(), r.getJaccard(),
                    r.getPhraseOverlap(), r.getFinalScore()));
        }
        writeFile(path, sb.toString());
    }

    // A comma inside a name would break the columns, so replace it.
    private static String cleanName(String name) {
        return name.replace(',', '_');
    }

    // CSV file -> collection (import) WITH validation.
    // A bad line throws the unchecked CsvFormatException that says which line is wrong.
    public static List<ComparisonResult> importCsv(String path) throws IOException {
        List<ComparisonResult> results = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8))) {
            br.readLine();                       // skip the header line
            String line;
            int lineNumber = 1;
            while ((line = br.readLine()) != null) {
                lineNumber++;
                if (!line.trim().isEmpty()) {
                    results.add(parseRow(line, lineNumber));
                }
            }
        }
        return results;
    }

    // One CSV line -> one ComparisonResult.
    private static ComparisonResult parseRow(String line, int lineNumber) {
        String[] parts = line.split(",");
        if (parts.length != 6) {
            throw new CsvFormatException("Line " + lineNumber + ": expected 6 columns but found " + parts.length);
        }
        try {
            double cosine = Double.parseDouble(parts[2].trim());          // String -> double (wrapper class)
            double jaccard = Double.parseDouble(parts[3].trim());
            double phrase = Double.parseDouble(parts[4].trim());
            return new ComparisonResult(parts[0].trim(), parts[1].trim(), cosine, jaccard, phrase,
                    Collections.<String>emptyList());
        } catch (IllegalArgumentException e) {   // NumberFormatException is a kind of IllegalArgumentException
            throw new CsvFormatException("Line " + lineNumber + ": " + e.getMessage(), e);
        }
    }
}
