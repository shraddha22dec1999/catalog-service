package com.mishcon.portal.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeedDataTest {
    @SuppressWarnings("unchecked")
    static <T> T fake(Class<T> type, List<Object> saved) {
        return (T) java.lang.reflect.Proxy.newProxyInstance(
                SeedDataTest.class.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> {
                    if (m.getName().equals("count")) return 0L;
                    if (m.getName().equals("saveAll")) { saved.addAll((List<Object>) a[0]); return saved; }
                    return null;
                });
    }

    @Test
    void seedingStoresCataloguesWithCardsAndBilling() {
        List<Object> catalogues = new ArrayList<>();
        List<Object> bills = new ArrayList<>();
        new SeedData(fake(CatalogueRepository.class, catalogues), fake(BillingRepository.class, bills)).run();
        assertEquals(4, catalogues.size());
        assertFalse(((Catalogue) catalogues.get(0)).capabilities.isEmpty());
        assertTrue(catalogues.stream().map(c -> (Catalogue) c).anyMatch(c -> c.id.equals(SeedData.GOVERNANCE)
                && c.capabilities.get(0).name.equals(SeedData.OPA_CAPABILITY)));
        assertEquals(4, bills.size());
        bills.forEach(b -> assertEquals(6, ((Billing) b).lastSixMonths.size()));
    }
}
