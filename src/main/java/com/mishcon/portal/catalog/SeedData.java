package com.mishcon.portal.catalog;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Sample data so the service is useful on first start. The people and teams match opa/data.json.
 * Billing figures and tool URLs are placeholders. Delete this class when you load real catalogues.
 */
@Component
class SeedData implements CommandLineRunner {
    /** The catalogue that holds OPA configuration changes. The UI's OPA configuration page uses it. */
    static final String GOVERNANCE = "gov_catalogue";
    static final String OPA_CAPABILITY = "OPA Configurations";

    private final CatalogueRepository repo;
    private final BillingRepository billing;

    SeedData(CatalogueRepository repo, BillingRepository billing) {
        this.repo = repo;
        this.billing = billing;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            return;
        }
        Catalogue app = new Catalogue("app_engg_catalogue", "Product", "Technology", "Engineering", "sol_engg_lead",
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
        add(iam, "Onboard a joiner", "Medium",
                "A new person joins their team in the portal on their start date, with accounts, mailbox, baseline groups and MFA.",
                "Onboard a new employee");
        add(iam, "Offboard a leaver", "High",
                "On their last working day: all access revoked, open requests cancelled, removed from the portal.",
                "Offboard an employee");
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

        repo.saveAll(List.of(app, cloud, iam, gov));

        billing.saveAll(List.of(
                new Billing(app.id, "CC-4410", 12000, List.of(8200, 8900, 9400, 9100, 10300, 10800), List.of(
                        cost("Grant repository access", 3900), cost("Run GitHub workflow", 4700),
                        cost("Create a Jira project", 1200), cost("Request an API key", 1000))),
                new Billing(cloud.id, "CC-5120", 40000, List.of(27500, 29800, 31200, 33900, 36100, 38400), List.of(
                        cost("Provision an environment", 18200), cost("Create a resource group", 6400),
                        cost("Manage cloud access", 3800), cost("Request a cloud role", 10000))),
                new Billing(iam.id, "CC-6001", 5000, List.of(2900, 3100, 3000, 3400, 3600, 3700), List.of(
                        cost("Onboard a joiner", 1400), cost("Offboard a leaver", 600), cost("Create an AD group", 800),
                        cost("Add member to AD group", 700), cost("Jira or Confluence access", 800))),
                new Billing(gov.id, "CC-9001", 3000, List.of(1100, 1200, 1300, 1250, 1400, 1500), List.of(
                        cost(OPA_CAPABILITY, 1500)))));
    }

    private static void add(Catalogue c, String name, String risk, String desc, String... options) {
        c.capabilities.add(new Capability(c, name, risk, desc, List.of(options)));
    }

    private static void tool(Catalogue c, String name, String tool, String category, String url, String desc) {
        c.tools.add(new ToolEntry(c, name, tool, category, url, desc));
    }

    private static Billing.CostLine cost(String capability, int amount) {
        return new Billing.CostLine(capability, amount);
    }
}
