package br.edu.utfpr.pb.app.labcaapi.storage;

import br.edu.utfpr.pb.app.labcaapi.exceptions.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class StorageKeysTest {

    @Test
    void keyJoinsFolderAndName() {
        assertEquals("042/abc123.pdf", StorageKeys.key("042", "abc123.pdf"));
    }

    @Test
    void keyAcceptsLegacyNameWithOddExtension() {
        assertEquals("001/0a1b2c.Foto Final.JPG", StorageKeys.key("001", "0a1b2c.Foto Final.JPG"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", ".", "a/b", "a\\b", "", " ", "a\u0000b"})
    void keyRejectsUnsafeNames(String name) {
        assertThrows(ValidationException.class, () -> StorageKeys.key("001", name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", "a/b", "", "-abc", "a b", "a.b"})
    void keyRejectsUnsafeFolders(String folder) {
        assertThrows(ValidationException.class, () -> StorageKeys.key(folder, "x.pdf"));
    }

    @Test
    void folderForUserPadsLikeOldFront() {
        assertEquals("005", StorageKeys.folderForUser(5));
        assertEquals("042", StorageKeys.folderForUser(42));
        assertEquals("1234", StorageKeys.folderForUser(1234));
    }

    @Test
    void newObjectNameKeepsSimpleExtensionOnly() {
        assertTrue(StorageKeys.newObjectName("Relatório.PDF").matches("[0-9a-f]{32}\\.pdf"));
        assertTrue(StorageKeys.newObjectName("semextensao").matches("[0-9a-f]{32}"));
        assertTrue(StorageKeys.newObjectName("x.tar.gz").matches("[0-9a-f]{32}\\.gz"));
        assertTrue(StorageKeys.newObjectName("a.<script>").matches("[0-9a-f]{32}"));
        assertTrue(StorageKeys.newObjectName(null).matches("[0-9a-f]{32}"));
    }

    @Test
    void normalizeContentType() {
        assertEquals("image/png", StorageKeys.normalizeContentType("Image/PNG; charset=x"));
        assertEquals("application/octet-stream", StorageKeys.normalizeContentType(null));
        assertEquals("application/octet-stream", StorageKeys.normalizeContentType(""));
        assertEquals("application/octet-stream", StorageKeys.normalizeContentType("text/html\r\nX: y"));
    }

    @Test
    void safeResponseTypeOnlyKeepsKnownImages() {
        assertEquals("image/jpeg", StorageKeys.safeResponseType("image/jpeg"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType("image/svg+xml"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType("text/html"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType("application/pdf"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType(null));
    }
}
