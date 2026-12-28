package com.example.rag;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.rag.service.RagService;
import com.example.rag.service.loader.DocumentLoader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class RagApplicationIntegrationTest {

    @TempDir
    Path tempDir;

    @MockitoBean
    private ChatModel chatModel;

    @MockitoBean
    private EmbeddingModel embeddingModel;

    @Autowired
    private RagService ragService;

    @Autowired
    private DocumentLoader documentLoader;

    @Test
    @DisplayName("should load Spring context and parse multi-page PDF documents")
    void shouldLoadContextAndReadSamplePdf() throws IOException {
        assertThat(ragService.getConfiguration().chunkSize()).isEqualTo(500);
        assertThat(ragService.getConfiguration().chunkOverlap()).isEqualTo(50);

        Path pdfFile = tempDir.resolve("sample.pdf");
        writeSamplePdf(
                pdfFile,
                "Page one introduces retrieval-augmented generation.",
                "Page two explains vector embeddings and privacy risks.");
        List<Document> pages = documentLoader.load(new FileSystemResource(pdfFile), "sample.pdf");

        assertThat(pages).hasSize(2);
        assertThat(pages.get(1).getText()).contains("vector embeddings and privacy risks");
    }

    private void writeSamplePdf(Path outputPath, String... pageTexts) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(font, 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(text);
                    content.endText();
                }
            }
            document.save(outputPath.toFile());
        }
    }
}
