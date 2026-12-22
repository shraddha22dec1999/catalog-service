package com.mishcon.portal.catalog;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "portal.demo-data", name = "enabled", havingValue = "true")
class SeedData implements CommandLineRunner {
    static final String GOVERNANCE = "gov_catalogue";
    static final String OPA_CAPABILITY = "OPA Configurations";
    static final String PEOPLE_LIFECYCLE = "people_lifecycle_catalogue";
    static final String JOINER_CAPABILITY = "Joiner journey";
    static final String LEAVER_CAPABILITY = "Leaver journey";
    static final String WORKPLACE = "workplace_catalogue";
    static final String FINANCE = "finance_catalogue";
    static final String INFRA = "infra_catalogue";

    private final CatalogueRepository repo;
    private final BillingRepository billing;

    SeedData(CatalogueRepository repo, BillingRepository billing) {
        this.repo = repo;
        this.billing = billing;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            ensurePeopleLifecycleCatalogue();
            ensureVerticalCatalogues();
            return;
        }
        seedInitialCatalogues();
    }

    /** Catalogues added after the first release: created on an existing database when missing. */
    private void ensureVerticalCatalogues() {
        List<Catalogue> missing = verticalCatalogues().stream().filter(c -> !repo.existsById(c.id)).toList();
        repo.saveAll(missing);
        billing.saveAll(missing.stream().map(SeedData::verticalBilling).toList());
    }

    /** Workplace, Finance and Infrastructure: what the joiner plans in OPA draw on. */
    static List<Catalogue> verticalCatalogues() {
        Catalogue workplace = new Catalogue(WORKPLACE, "Workplace & Devices", "Technology", "Workplace Technology",
                "rahul", "rahul", "amit",
                "Laptops, phones, building passes and Microsoft 365. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of("All teams"));
        add(workplace, "Laptop", "Low", "A laptop set up with the firm's standard build.", "Windows laptop", "MacBook");
        add(workplace, "Mobile phone", "Low", "A company phone with email and Teams.", "iPhone", "Android phone");
        add(workplace, "Building access pass", "Medium", "Entry to the office.", "Head office pass", "Visitor pass");
        add(workplace, "Email and Microsoft 365", "Low", "Mailbox, Teams and OneDrive.",
                "Mailbox and Teams", "Shared mailbox access");
        tool(workplace, "IT service desk", "Freshservice", "Support", "https://freshservice.example.com/support", "Raise and track IT issues");
        tool(workplace, "Device guide", "Confluence", "Documentation", "https://confluence.example.com/spaces/WPT", "Setting up your laptop and phone");

        Catalogue finance = new Catalogue(FINANCE, "Finance Systems", "Finance", "Finance",
                "neha", "neha", "vikram",
                "Access to the firm's finance systems. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of("Finance"));
        add(finance, "SAP Finance access", "High", "Ledgers and reporting in SAP.", "Read only", "Journal entry", "Approver");
        add(finance, "Expense system", "Low", "Submit and approve expenses.", "Submitter", "Approver");
        add(finance, "Payments portal", "High", "Supplier and client payments.", "View payments", "Release payments");
        tool(finance, "Finance procedures", "Confluence", "Documentation", "https://confluence.example.com/spaces/FIN", "Month-end and controls");
        tool(finance, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/FIN", "Finance systems requests");

        Catalogue infra = new Catalogue(INFRA, "Infrastructure & Network", "Technology", "Infrastructure",
                "rahul", "rahul", "amit",
                "Network, VPN and server access. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of("Infrastructure", "Cloud", "Sol Engg", "Product"));
        add(infra, "VPN access", "Medium", "Reach the internal network from outside the office.", "Standard VPN", "Privileged VPN");
        add(infra, "Server access", "High", "Log in to on-premises servers.", "Read only", "Administrator (time-bound)");
        add(infra, "Firewall change", "High", "Open or close a port.", "Open a port", "Close a port");
        tool(infra, "Runbooks", "Confluence", "Operations", "https://confluence.example.com/spaces/INFRA", "Network and server runbooks");
        tool(infra, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/INFRA", "Infrastructure changes");
        return List.of(workplace, finance, infra);
    }

    private static Billing verticalBilling(Catalogue c) {
        return switch (c.id) {
            case WORKPLACE -> new Billing(c.id, "CC-3100", 25000, List.of(18200, 19100, 20400, 19800, 21600, 22300), List.of(
                    cost("Laptop", 14500), cost("Mobile phone", 4200), cost("Building access pass", 600),
                    cost("Email and Microsoft 365", 3000)));
            case FINANCE -> new Billing(c.id, "CC-2200", 9000, List.of(6100, 6300, 6250, 6800, 7100, 7400), List.of(
                    cost("SAP Finance access", 5200), cost("Expense system", 900), cost("Payments portal", 1300)));
            default -> new Billing(c.id, "CC-5300", 15000, List.of(9800, 10200, 11100, 11900, 12400, 12900), List.of(
                    cost("VPN access", 3100), cost("Server access", 6200), cost("Firewall change", 3600)));
        };
    }

    private void seedInitialCatalogues() {
        Catalogue app = new Catalogue("app_engg_catalogue", "Product", "Technology", "Engineering", "manpreet",
                "manpreet", "amit",
                "From repo to release. Everything your application needs. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of("Product"));
        add(app, "Grant repository access", "Medium", "Work with code in a GitHub repository.",
                "Read access", "Write access", "Admin access", "Reviewer access");
        add(app, "Run GitHub workflow", "Low", "Trigger build and release workflows.",
                "Run a build workflow", "Run a release workflow");
        add(app, "Create a Jira project", "Low", "Set up a project for your team.",
                "Software project", "Service project", "Business project");
        add(app, "Request an API key", "Medium", "Keys for internal APIs.",
                "Create a key", "Rotate a key", "Revoke a key");
        tool(app, "Source code", "GitHub", "Code", "https://github.example.com/mishcon/product-services", "Source code, branches and release workflows");
        tool(app, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/PRD", "Sprint board for the Product team");
        tool(app, "Team documentation", "Confluence", "Documentation", "https://confluence.example.com/spaces/PRD", "Design notes and team pages");
        tool(app, "Operations runbook", "Confluence", "Operations", "https://confluence.example.com/spaces/PRD/runbook", "How to release and roll back");

        Catalogue cloud = new Catalogue("cloud_catalogue", "Cloud & Infrastructure", "Infrastructure", "Platform",
                "amit", "manpreet", "amit",
                "Provision environments and keep your infrastructure running smoothly. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of("Product", "Sol Engg"));
        add(cloud, "Provision an environment", "High", "New dev, test or prod environment.",
                "Create a dev environment", "Create a test environment", "Create a prod environment",
                "Resize or extend an environment", "Decommission an environment");
        add(cloud, "Create a resource group", "Medium", "Resource group with tags and budget.",
                "Create a resource group", "Set tags and budget", "Delete a resource group");
        add(cloud, "Manage cloud access", "High", "Change who can reach a cloud account.",
                "Grant access to a cloud account", "Revoke access", "Change a role");
        add(cloud, "Request a cloud role", "High", "Time-bound role in a cloud account.",
                "Reader", "Contributor", "Owner (time-bound)");
        tool(cloud, "Source code", "GitHub", "Code", "https://github.example.com/mishcon/infra-platform", "Infrastructure as code");
        tool(cloud, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/INF", "Infrastructure work and incidents");
        tool(cloud, "Team documentation", "Confluence", "Documentation", "https://confluence.example.com/spaces/INF", "Architecture and standards");

        Catalogue iam = new Catalogue("iam_catalogue", "Identity & Access", "Security", "Security",
                "amit", "manpreet", "amit",
                "Joiners, leavers and directory groups. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of("All teams"));
        add(iam, "Create an AD group", "Medium", "New directory group.",
                "Create a security group", "Create a distribution list", "Change group owner");
        add(iam, "Add member to AD group", "Low", "Add or remove group members.",
                "Add a member", "Remove a member", "Add a member for a limited time");
        add(iam, "Jira or Confluence access", "Low", "Project and space access.",
                "Jira project access", "Confluence space access", "Admin rights on a project");
        tool(iam, "Source code", "GitHub", "Code", "https://github.example.com/mishcon/iam-automation", "Joiner, mover and leaver automation");
        tool(iam, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/IAM", "Identity requests");

        Catalogue gov = new Catalogue(GOVERNANCE, "Platform Governance", "Technology", "Platform",
                "amit", "manpreet", "amit",
                "Changes to OPA, the policy engine behind this portal. Each card is a capability. Pick what you want to do under it to raise a request.",
                List.of());
        add(gov, OPA_CAPABILITY, "High",
                "Change what OPA decides: who sees which catalogue, which teams exist, which menus roles see. Applied automatically once approved.",
                "Change catalogue visibility", "Register a team", "Change menu access", "Update a team", "Manage super admins");
        tool(gov, "Policy source", "GitHub", "Code", "https://github.example.com/mishcon/opa-policies", "Rego policies and OPA data");
        tool(gov, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/GOV", "Policy change requests");

        Catalogue lifecycle = peopleLifecycle();
        List<Catalogue> verticals = verticalCatalogues();
        List<Catalogue> all = new java.util.ArrayList<>(List.of(app, cloud, iam, gov, lifecycle));
        all.addAll(verticals);
        repo.saveAll(all);
        billing.saveAll(verticals.stream().map(SeedData::verticalBilling).toList());
        billing.saveAll(List.of(
                new Billing(app.id, "CC-4410", 12000, List.of(8200, 8900, 9400, 9100, 10300, 10800), List.of(
                        cost("Grant repository access", 3900), cost("Run GitHub workflow", 4700),
                        cost("Create a Jira project", 1200), cost("Request an API key", 1000))),
                new Billing(cloud.id, "CC-5120", 40000, List.of(27500, 29800, 31200, 33900, 36100, 38400), List.of(
                        cost("Provision an environment", 18200), cost("Create a resource group", 6400),
                        cost("Manage cloud access", 3800), cost("Request a cloud role", 10000))),
                new Billing(iam.id, "CC-6001", 5000, List.of(2900, 3100, 3000, 3400, 3600, 3700), List.of(
                        cost("Create an AD group", 800),
                        cost("Add member to AD group", 700), cost("Jira or Confluence access", 800))),
                new Billing(gov.id, "CC-9001", 3000, List.of(1100, 1200, 1300, 1250, 1400, 1500), List.of(
                        cost(OPA_CAPABILITY, 1500))),
                lifecycleBilling(lifecycle)));
    }

    private void ensurePeopleLifecycleCatalogue() {
        repo.findById("iam_catalogue").ifPresent(catalogue -> {
            catalogue.capabilities.removeIf(capability -> capability.name.equals("Onboard a joiner"));
            repo.save(catalogue);
        });
        billing.findById("iam_catalogue").ifPresent(bill -> {
            bill.thisMonthByCapability.removeIf(cost -> cost.capability.equals("Onboard a joiner"));
            billing.save(bill);
        });
        repo.findById(PEOPLE_LIFECYCLE).ifPresentOrElse(catalogue -> {
            catalogue.creator = "hr";
            catalogue.l1 = "manpreet";
            catalogue.l2 = "amit";
            catalogue.visibleTo.clear();
            catalogue.visibleTo.add("All teams");
            catalogue.description = "Employee self-service joiner and leaver journeys.";
            catalogue.capabilities.stream()
                    .filter(capability -> capability.name.equals(JOINER_CAPABILITY))
                    .findFirst().ifPresent(capability -> {
                        capability.description = "Start onboarding for your own joiner journey.";
                        capability.options.clear();
                        capability.options.add("Start my joiner onboarding");
                    });
            catalogue.capabilities.stream()
                    .filter(capability -> capability.name.equals(LEAVER_CAPABILITY))
                    .findFirst().ifPresent(capability -> {
                        capability.description = "Submit your resignation and choose your last working day.";
                        capability.options.clear();
                        capability.options.add("Submit my resignation");
                    });
            repo.save(catalogue);
        }, () -> repo.save(peopleLifecycle()));
        if (billing.findById(PEOPLE_LIFECYCLE).isEmpty()) {
            billing.save(lifecycleBilling(peopleLifecycle()));
        }
    }

    private static Catalogue peopleLifecycle() {
        Catalogue lifecycle = new Catalogue(PEOPLE_LIFECYCLE, "People Lifecycle", "People", "Human Resources",
                "hr", "manpreet", "amit",
                "Employee self-service joiner and leaver journeys.",
                List.of("All teams"));
        add(lifecycle, JOINER_CAPABILITY, "Medium", "Start onboarding for your own joiner journey.",
                "Start my joiner onboarding");
        add(lifecycle, LEAVER_CAPABILITY, "High", "Submit your resignation and choose your last working day.",
                "Submit my resignation");
        tool(lifecycle, "People source", "PeopleHub", "People", "https://peoplehub.example.com/joiners-leavers",
                "Joiner and leaver records");
        tool(lifecycle, "Work board", "Jira", "Work tracking", "https://jira.example.com/boards/PEOPLE",
                "People lifecycle requests");
        return lifecycle;
    }

    private static Billing lifecycleBilling(Catalogue lifecycle) {
        return new Billing(lifecycle.id, "CC-7001", 6000, List.of(3300, 3500, 3700, 3900, 4100, 4300), List.of(
                cost(JOINER_CAPABILITY, 2500), cost(LEAVER_CAPABILITY, 1800)));
    }

    private static void add(Catalogue catalogue, String name, String risk, String description, String... options) {
        catalogue.capabilities.add(new Capability(catalogue, name, risk, description, List.of(options)));
    }

    private static void tool(Catalogue catalogue, String name, String tool, String category, String url, String description) {
        catalogue.tools.add(new ToolEntry(catalogue, name, tool, category, url, description));
    }

    private static Billing.CostLine cost(String capability, int amount) {
        return new Billing.CostLine(capability, amount);
    }
}
