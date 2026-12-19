package com.legaldms.dmsbackend.storage;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StoragePathsTest {

    @Test
    void objectNameUsesOpaqueIdsAndVersionOnly() {
        UUID caseId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID documentId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        String objectName = StoragePaths.objectName(caseId, documentId, 3);

        assertThat(objectName)
                .isEqualTo("11111111-1111-1111-1111-111111111111/"
                        + "22222222-2222-2222-2222-222222222222/v3.ive");
        assertThat(objectName).doesNotContain("pdf", "secret-title", "docx");
    }

    @Test
    void rejectsNonPositiveVersion() {
        assertThatThrownBy(() -> StoragePaths.objectName(UUID.randomUUID(), UUID.randomUUID(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
