package com.legaldms.dmsbackend.service;

import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileAnalysisServiceTest {

    private final FileAnalysisService service = new FileAnalysisService();

    @Test
    void acceptsSupportedTypesDetectedFromContent(@TempDir Path tempDir) throws IOException {
        assertAccepted(tempDir, "sample.txt", "plain text".getBytes(StandardCharsets.UTF_8), "text/plain");
        assertAccepted(tempDir, "sample.pdf", minimalPdf(), "application/pdf");
        assertAccepted(tempDir, "sample.png", pngHeader(), "image/png");
        assertAccepted(tempDir, "sample.jpg", jpegHeader(), "image/jpeg");
        assertAccepted(tempDir, "sample.docx", docx(), "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        assertAccepted(tempDir, "sample.doc", doc(), "application/msword");
    }

    @Test
    void detectsTypeFromContentNotClientFileName(@TempDir Path tempDir) throws IOException {
        Path disguised = tempDir.resolve("notes.txt");
        Files.write(disguised, pngHeader());

        assertThat(service.detectAllowedMimeType(disguised, "notes.txt")).isEqualTo("image/png");
    }

    @Test
    void rejectsDisallowedContentEvenWithAllowedExtension(@TempDir Path tempDir) throws IOException {
        Path html = tempDir.resolve("evil.txt");
        Files.write(html, "<html><body>not allowed</body></html>".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.detectAllowedMimeType(html, "evil.txt"))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void acceptsEmptyTxtOnlyWithTxtExtension(@TempDir Path tempDir) throws IOException {
        Path emptyTxt = tempDir.resolve("empty.txt");
        Path emptyBin = tempDir.resolve("empty.bin");
        Files.write(emptyTxt, new byte[0]);
        Files.write(emptyBin, new byte[0]);

        assertThat(service.detectAllowedMimeType(emptyTxt, "empty.txt")).isEqualTo("text/plain");
        assertThatThrownBy(() -> service.detectAllowedMimeType(emptyBin, "empty.bin"))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void extractsTextForPdfDocxAndTxtTypesOnly(@TempDir Path tempDir) throws IOException {
        Path txt = tempDir.resolve("sample.txt");
        Files.write(txt, "  searchable evidence text \n".getBytes(StandardCharsets.UTF_8));
        assertThat(service.extractText(txt, "text/plain")).isEqualTo("searchable evidence text");

        Path docx = tempDir.resolve("sample.docx");
        Files.write(docx, docx());
        assertThat(service.extractText(docx, "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .contains("evidence text");

        Path image = tempDir.resolve("sample.png");
        Files.write(image, pngHeader());
        assertThat(service.extractText(image, "image/png")).isNull();
    }

    private void assertAccepted(Path tempDir, String fileName, byte[] content, String expectedMime) throws IOException {
        Path file = tempDir.resolve(fileName);
        Files.write(file, content);
        assertThat(service.detectAllowedMimeType(file, fileName)).isEqualTo(expectedMime);
    }

    private static byte[] minimalPdf() {
        return ("%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\ntrailer\n<< /Root 1 0 R >>\n%%EOF\n")
                .getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] pngHeader() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0, 0, 0, 13, 'I', 'H', 'D', 'R', 0, 0, 0, 1, 0, 0, 0, 1, 8, 2, 0, 0, 0};
    }

    private static byte[] jpegHeader() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16,
                'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1, 0, 1, 0, 0};
    }

    private static byte[] docx() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                    + "</Types>").getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("_rels/.rels"));
            zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                    + "</Relationships>").getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                    + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                    + "<w:body><w:p><w:r><w:t>evidence text</w:t></w:r></w:p></w:body></w:document>")
                    .getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }

    private static byte[] doc() throws IOException {
        try (POIFSFileSystem fs = new POIFSFileSystem()) {
            fs.createDocument(new ByteArrayInputStream(new byte[4096]), "WordDocument");
            fs.createDocument(new ByteArrayInputStream(new byte[512]), "1Table");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            fs.writeFilesystem(out);
            return out.toByteArray();
        }
    }
}
