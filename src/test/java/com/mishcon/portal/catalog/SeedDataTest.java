package com.mishcon.portal.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SeedDataTest {
    @SuppressWarnings("unchecked")
    static <T> T fake(Class<T> type, List<Object> saved) {
        return (T) java.lang.reflect.Proxy.newProxyInstance(
                SeedDataTest.class.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
                    if (method.getName().equals("count")) return 0L;
                    if (method.getName().equals("saveAll")) {
                        saved.addAll((List<Object>) args[0]);
                        return saved;
                    }
                    return null;
                });
    }

    @Test
    void seedsEveryCatalogueAndItsBillingData() {
        List<Object> catalogues = new ArrayList<>();
        List<Object> bills = new ArrayList<>();

        new SeedData(fake(CatalogueRepository.class, catalogues), fake(BillingRepository.class, bills)).run();

        assertEquals(8, catalogues.size());
        assertTrue(catalogues.stream().map(Catalogue.class::cast).anyMatch(c ->
                c.id.equals(SeedData.WORKPLACE) && c.capabilities.stream().anyMatch(a ->
                        a.name.equals("Laptop") && a.options.contains("MacBook"))));
        assertFalse(((Catalogue) catalogues.get(0)).capabilities.isEmpty());
        assertEquals("manpreet", ((Catalogue) catalogues.get(0)).creator);
        assertTrue(catalogues.stream().map(Catalogue.class::cast).anyMatch(c ->
                c.id.equals(SeedData.GOVERNANCE) && c.capabilities.get(0).name.equals(SeedData.OPA_CAPABILITY)));
        assertTrue(catalogues.stream().map(Catalogue.class::cast).anyMatch(c ->
                c.id.equals(SeedData.PEOPLE_LIFECYCLE)
                        && c.capabilities.stream().anyMatch(a -> a.name.equals(SeedData.JOINER_CAPABILITY))
                        && c.capabilities.stream().anyMatch(a -> a.name.equals(SeedData.LEAVER_CAPABILITY))));
        Catalogue iam = catalogues.stream().map(Catalogue.class::cast)
                .filter(c -> c.id.equals("iam_catalogue")).findFirst().orElseThrow();
        assertTrue(iam.capabilities.stream().noneMatch(a -> a.name.equals("Onboard a joiner")));
        assertEquals(8, bills.size());
        bills.forEach(b -> assertEquals(6, ((Billing) b).lastSixMonths.size()));
    }

    @Test
    void leavesAnExistingPeopleLifecycleCatalogueUntouched() {
        List<Object> saved = new ArrayList<>();
        Catalogue existing = new Catalogue(SeedData.PEOPLE_LIFECYCLE, "People Lifecycle", "People",
                "Human Resources", "amit", "manpreet", "amit", "Existing", List.of("All teams"));
        CatalogueRepository catalogues = (CatalogueRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{CatalogueRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "count" -> 1L;
                    case "existsById" -> true;
                    case "findById" -> Optional.of(existing);
                    case "save" -> {
                        saved.add(args[0]);
                        yield args[0];
                    }
                    default -> null;
                });
        BillingRepository billing = (BillingRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{BillingRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.of(new Billing(SeedData.PEOPLE_LIFECYCLE, "CC-7001", 6000,
                            List.of(1, 2, 3, 4, 5, 6), List.of()));
                    default -> null;
                });

        new SeedData(catalogues, billing).run();

        assertEquals(2, saved.size());
        Catalogue lifecycle = (Catalogue) saved.get(1);
        assertEquals("hr", lifecycle.creator);
        assertEquals(List.of("All teams"), lifecycle.visibleTo);
    }

    @Test
    void addsPeopleLifecycleCatalogueToAnExistingDatabase() {
        List<Object> catalogues = new ArrayList<>();
        List<Object> bills = new ArrayList<>();
        CatalogueRepository repo = (CatalogueRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{CatalogueRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "count" -> 1L;
                    case "existsById" -> true;
                    case "findById" -> Optional.empty();
                    case "save" -> {
                        catalogues.add(args[0]);
                        yield args[0];
                    }
                    default -> null;
                });
        BillingRepository billing = (BillingRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{BillingRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.empty();
                    case "save" -> {
                        bills.add(args[0]);
                        yield args[0];
                    }
                    default -> null;
                });

        new SeedData(repo, billing).run();

        assertEquals(1, catalogues.size());
        assertEquals(SeedData.PEOPLE_LIFECYCLE, ((Catalogue) catalogues.get(0)).id);
        assertEquals(1, bills.size());
        assertEquals(SeedData.PEOPLE_LIFECYCLE, ((Billing) bills.get(0)).catalogueId);
    }

    @Test
    void removesTheLegacyIAMJoinerCard() {
        Catalogue iam = new Catalogue("iam_catalogue", "Identity & Access", "Security", "Security",
                "amit", "manpreet", "amit", "IAM", List.of("All teams"));
        iam.capabilities.add(new Capability(iam, "Onboard a joiner", "Medium", "Legacy", List.of("Create accounts")));
        iam.capabilities.add(new Capability(iam, "Create an AD group", "Medium", "Current", List.of("Create")));
        Billing bill = new Billing("iam_catalogue", "CC-6001", 5000,
                List.of(1, 2, 3, 4, 5, 6),
                List.of(new Billing.CostLine("Onboard a joiner", 1400),
                        new Billing.CostLine("Create an AD group", 800)));
        CatalogueRepository repo = (CatalogueRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{CatalogueRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "count" -> 1L;
                    case "existsById" -> true;
                    case "findById" -> args[0].equals("iam_catalogue") ? Optional.of(iam)
                            : Optional.of(new Catalogue(SeedData.PEOPLE_LIFECYCLE, "People Lifecycle",
                                    "People", "Human Resources", "hr", "manpreet", "amit", "Existing",
                                    List.of("People")));
                    case "save" -> args[0];
                    default -> null;
                });
        BillingRepository billing = (BillingRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{BillingRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> args[0].equals("iam_catalogue") ? Optional.of(bill)
                            : Optional.of(new Billing(SeedData.PEOPLE_LIFECYCLE, "CC-7001", 6000,
                                    List.of(1, 2, 3, 4, 5, 6), List.of()));
                    case "save" -> args[0];
                    default -> null;
                });

        new SeedData(repo, billing).run();

        assertTrue(iam.capabilities.stream().noneMatch(a -> a.name.equals("Onboard a joiner")));
        assertTrue(bill.thisMonthByCapability.stream().noneMatch(c -> c.capability.equals("Onboard a joiner")));
    }

    @Test
    void addsTheVerticalCataloguesToAnExistingDatabase() {
        List<Object> catalogues = new ArrayList<>();
        List<Object> bills = new ArrayList<>();
        CatalogueRepository repo = (CatalogueRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{CatalogueRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "count" -> 1L;
                    case "existsById" -> !args[0].equals(SeedData.FINANCE);
                    case "findById" -> Optional.empty();
                    case "saveAll" -> {
                        catalogues.addAll((List<?>) args[0]);
                        yield args[0];
                    }
                    case "save" -> args[0];
                    default -> null;
                });
        BillingRepository billing = (BillingRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{BillingRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.of(new Billing(SeedData.PEOPLE_LIFECYCLE, "CC-7001", 6000,
                            List.of(1, 2, 3, 4, 5, 6), List.of()));
                    case "saveAll" -> {
                        bills.addAll((List<?>) args[0]);
                        yield args[0];
                    }
                    default -> args == null ? null : args[0];
                });

        new SeedData(repo, billing).run();

        assertEquals(List.of(SeedData.FINANCE), catalogues.stream().map(c -> ((Catalogue) c).id).toList());
        assertEquals(1, bills.size());
    }
}
