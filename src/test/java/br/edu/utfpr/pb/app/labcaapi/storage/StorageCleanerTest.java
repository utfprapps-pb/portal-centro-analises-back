package br.edu.utfpr.pb.app.labcaapi.storage;

import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StorageCleanerTest {

    private static final ZonedDateTime NOW = ZonedDateTime.parse("2026-12-22T00:00:00Z");
    private static final ZonedDateTime OLD = NOW.minusDays(3);
    private static final ZonedDateTime RECENT = NOW.minusHours(5);

    @Test
    void removesOnlyOldUnreferencedFolderFiles() {
        List<StoredItem> items = List.of(
                new StoredItem("001/ref.pdf", OLD),        // referenciado: fica
                new StoredItem("001/orfao.pdf", OLD),      // órfão antigo: sai
                new StoredItem("002/novo.png", RECENT),    // órfão recente (form não salvo): fica
                new StoredItem("solto.txt", OLD),          // fora do padrão pasta/nome: fica
                new StoredItem("a/b/c.txt", OLD),          // fora do padrão pasta/nome: fica
                new StoredItem("003/sem-data.pdf", null)); // sem data: fica

        List<String> orphans = StorageCleaner.orphanKeys(items, Set.of("001/ref.pdf"), NOW);

        assertEquals(List.of("001/orfao.pdf"), orphans);
    }
}
