package com.mishcon.portal.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mishcon.portal.common.ApiException;
import org.junit.jupiter.api.Test;

class CatalogIntegrationLinksTest {
    @Test
    void acceptsHttpLinksAndNormalizesEmptyValues() {
        assertEquals("https://freshservice.example/items/12",
                CatalogController.checkedUrl(" https://freshservice.example/items/12 ", "Freshservice URL"));
        assertNull(CatalogController.checkedUrl("  ", "CMDB URL"));
    }

    @Test
    void rejectsNonHttpOrCredentialBearingLinks() {
        assertEquals("BAD_INTEGRATION_URL", assertThrows(ApiException.class,
                () -> CatalogController.checkedUrl("javascript:alert(1)", "Academy URL")).code());
        assertEquals("BAD_INTEGRATION_URL", assertThrows(ApiException.class,
                () -> CatalogController.checkedUrl("https://user:password@example.com/ci/1", "CMDB URL")).code());
    }
}
