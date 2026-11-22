package org.skylark.bluewhale.infrastructure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.skylark.bluewhale.domain.knowledge.EvidenceGrade;
import org.skylark.bluewhale.domain.knowledge.WikiFrontmatter;
import org.skylark.bluewhale.domain.knowledge.WikiPage;
import org.skylark.bluewhale.domain.port.ConnectorPort;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitWikiStoreAdapterTest {

    private static final Instant NOW = Instant.parse("2026-11-12T08:00:00Z");

    @TempDir
    Path tempDir;

    @Test
    void writeThenReadRoundTrips() {
        GitWikiStoreAdapter store = new GitWikiStoreAdapter(tempDir.resolve("wiki"));
        WikiFrontmatter frontmatter = new WikiFrontmatter("qualification_level", EvidenceGrade.SOURCE,
                NOW, "generic", "v1", List.of("amount"), List.of("amount"));
        WikiPage page = new WikiPage("rules/overload_cap.md", frontmatter, "# 载重\n合格司机正常承运。", "sha256:input");

        store.write(page);

        assertTrue(store.exists("rules/overload_cap.md"));
        WikiPage read = store.read("rules/overload_cap.md");
        assertEquals("qualification_level", read.frontmatter().bindsProperty());
        assertEquals(EvidenceGrade.SOURCE, read.frontmatter().grade());
        assertEquals(NOW, read.frontmatter().effectiveFrom());
        assertEquals(List.of("amount"), read.frontmatter().needs());
        assertEquals("# 载重\n合格司机正常承运。", read.markdown());
        assertTrue(read.sourceHash().startsWith("sha256:"));
        assertEquals(List.of("rules/overload_cap.md"), store.listPages());
    }

    @Test
    void connectorFetchesFileContent() throws Exception {
        Path source = tempDir.resolve("source.md");
        Files.writeString(source, "源文档内容");

        ConnectorPort.FetchedContent fetched = new FilesystemConnectorAdapter().fetch(source.toString());

        assertEquals("源文档内容", fetched.content());
        assertTrue(fetched.contentHash().startsWith("sha256:"));
    }
}