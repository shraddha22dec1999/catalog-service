package com.mishcon.portal.catalog;

import com.mishcon.portal.common.ApiException;
import com.mishcon.portal.common.EventPublisher;
import com.mishcon.portal.common.OpaClient;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/catalogues")
public class CatalogController {
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);

    private final CatalogueRepository repo;
    private final BillingRepository billing;
    private final OpaClient opa;
    private final EventPublisher events;

    public CatalogController(CatalogueRepository repo, BillingRepository billing, OpaClient opa, EventPublisher events) {
        this.repo = repo;
        this.billing = billing;
        this.opa = opa;
        this.events = events;
    }

    // ---- views -----------------------------------------------------------------

    public record CapabilityView(long id, String name, String risk, String description, List<String> options) {
        static CapabilityView of(Capability c) {
            return new CapabilityView(c.id, c.name, c.risk, c.description, List.copyOf(c.options));
        }
    }

    public record ToolView(String name, String tool, String category, String url, String description) {
        static ToolView of(ToolEntry t) {
            return new ToolView(t.name, t.tool, t.category, t.url, t.description);
        }
    }

    public record CatalogueSummary(String id, String name, String department, String businessUnit, String creator,
                                   String l1, String l2, String description, List<String> visibleTo, int capabilityCount) {
        static CatalogueSummary of(Catalogue c) {
            return new CatalogueSummary(c.id, c.name, c.department, c.businessUnit, c.creator, c.l1, c.l2,
                    c.description, List.copyOf(c.visibleTo), c.capabilities.size());
        }
    }

    public record IntegrationLinks(String cmdbCiId, String cmdbUrl, String freshserviceServiceItemId,
                                   String freshserviceUrl, String academyCourseId, String academyUrl,
                                   String knowledgeBaseUrl) {
        static IntegrationLinks of(Catalogue c) {
            return new IntegrationLinks(c.cmdbCiId, c.cmdbUrl, c.freshserviceServiceItemId, c.freshserviceUrl,
                    c.academyCourseId, c.academyUrl, c.knowledgeBaseUrl);
        }
    }

    public record CatalogueDetail(CatalogueSummary catalogue, List<CapabilityView> capabilities,
                                  IntegrationLinks integrationLinks) {}

    public record ServiceDetails(CatalogueSummary catalogue, List<CapabilityView> servicesProvided,
                                 List<ToolView> toolsAndResources, IntegrationLinks integrationLinks) {}

    public record MonthCost(String month, int amount) {}

    public record CapabilityCost(String capability, int amount) {}

    public record BillingView(String costCentre, int monthlyBudget, String contact, List<MonthCost> lastSixMonths,
                              List<CapabilityCost> thisMonthByCapability) {}

    // ---- inputs ----------------------------------------------------------------

    public record CreateCatalogue(@NotBlank String name, @NotBlank String department, @NotBlank String businessUnit,
                                  @NotBlank String teamId, @NotBlank String l1, @NotBlank String l2,
                                  @NotBlank String description) {}

    public record CreateCapability(@NotBlank String name, @NotBlank String risk, @NotBlank String description,
                                   @NotEmpty List<@NotBlank String> options) {}

    public record ToolInput(@NotBlank String name, @NotBlank String tool, @NotBlank String category,
                            @NotBlank String url, String description) {}

    public record UpdateIntegrationLinks(
            @jakarta.validation.constraints.Size(max = 128) String cmdbCiId,
            @jakarta.validation.constraints.Size(max = 500) String cmdbUrl,
            @jakarta.validation.constraints.Size(max = 128) String freshserviceServiceItemId,
            @jakarta.validation.constraints.Size(max = 500) String freshserviceUrl,
            @jakarta.validation.constraints.Size(max = 128) String academyCourseId,
            @jakarta.validation.constraints.Size(max = 500) String academyUrl,
            @jakarta.validation.constraints.Size(max = 500) String knowledgeBaseUrl) {}

    // ---- endpoints -------------------------------------------------------------

    @GetMapping
    @Transactional(readOnly = true)
    public List<CatalogueSummary> list(@RequestHeader("X-User") String user) {
        return repo.findAll().stream().filter(c -> canView(user, c.id)).map(CatalogueSummary::of).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public CatalogueDetail get(@PathVariable String id, @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        requireView(user, id);
        return new CatalogueDetail(CatalogueSummary.of(c), c.capabilities.stream().map(CapabilityView::of).toList(),
                IntegrationLinks.of(c));
    }

    @GetMapping("/{id}/capabilities/{capId}")
    @Transactional(readOnly = true)
    public CapabilityView capability(@PathVariable String id, @PathVariable long capId, @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        requireView(user, id);
        return c.capabilities.stream().filter(x -> x.id == capId).findFirst().map(CapabilityView::of)
                .orElseThrow(() -> ApiException.notFound("Capability"));
    }

    @GetMapping("/{id}/service-details")
    @Transactional(readOnly = true)
    public ServiceDetails serviceDetails(@PathVariable String id, @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        requireView(user, id);
        return new ServiceDetails(CatalogueSummary.of(c),
                c.capabilities.stream().map(CapabilityView::of).toList(),
                c.tools.stream().map(ToolView::of).toList(), IntegrationLinks.of(c));
    }

    /** Billing & Cost. OPA decides who may see it (data.platform.billing roles and super admins). */
    @GetMapping("/{id}/billing")
    @Transactional(readOnly = true)
    public BillingView billing(@PathVariable String id, @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        requireView(user, id);
        if (!opa.decide(Map.of("action", "view_billing", "user", user)).allow()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "BILLING_RESTRICTED",
                    "Billing & Cost is shown to approvers and super admins");
        }
        Billing b = billing.findById(id).orElseThrow(() -> ApiException.notFound("Billing for " + c.name));
        YearMonth now = YearMonth.now();
        int n = b.lastSixMonths.size();
        List<MonthCost> months = IntStream.range(0, n)
                .mapToObj(i -> new MonthCost(now.minusMonths(n - 1 - i).format(MONTH), b.lastSixMonths.get(i))).toList();
        List<CapabilityCost> split = b.thisMonthByCapability.stream()
                .map(l -> new CapabilityCost(l.capability, l.amount)).toList();
        return new BillingView(b.costCentre, b.monthlyBudget, c.creator, months, split);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CatalogueSummary create(@Valid @RequestBody CreateCatalogue in, @RequestHeader("X-User") String user) {
        opa.require(Map.of("action", "create_catalogue", "user", user, "team_id", in.teamId()));
        if (in.l1().equals(in.l2())) {
            throw ApiException.badRequest("SAME_APPROVER", "L1 and L2 must be different people");
        }
        String id = in.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "") + "_catalogue";
        if (repo.existsById(id)) {
            throw ApiException.conflict("CATALOGUE_EXISTS", "A catalogue with this name already exists");
        }
        // A new catalogue is visible to the creator's team (plus the creator, approvers and super
        // admins). Widen it with an OPA configuration request.
        Map<String, Object> profile = opa.query("portal/profile/profile", Map.of("user", user));
        String teamName = null;
        Object availableTeams = profile.get("catalogue_teams");
        if (availableTeams instanceof List<?> teams) {
            for (Object candidate : teams) {
                if (candidate instanceof Map<?, ?> team && in.teamId().equals(team.get("id"))
                        && team.get("name") instanceof String name) {
                    teamName = name;
                    break;
                }
            }
        }
        if (teamName == null) {
            throw ApiException.forbidden("You cannot create a catalogue for this team");
        }
        Catalogue c = repo.save(new Catalogue(id, in.name(), in.department(), in.businessUnit(), user,
                in.l1(), in.l2(), in.description(), List.of(teamName)));
        Map<String, Object> entry = new HashMap<>();
        entry.put("creator", user);
        entry.put("visible_to", List.of(teamName));
        entry.put("approvers", List.of(in.l1(), in.l2()));
        entry.put("team", in.teamId());
        opa.putData("catalogs/" + id, entry);
        events.audit(user, "catalogue.created", null, "Created catalogue " + c.name);
        return CatalogueSummary.of(c);
    }

    @PostMapping("/{id}/capabilities")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CapabilityView addCapability(@PathVariable String id, @Valid @RequestBody CreateCapability in,
                                        @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        opa.require(Map.of("action", "add_access", "user", user, "catalog", id));
        if (!List.of("Low", "Medium", "High").contains(in.risk())) {
            throw ApiException.badRequest("BAD_RISK", "Risk must be Low, Medium or High");
        }
        Capability cap = new Capability(c, in.name(), in.risk(), in.description(), in.options());
        c.capabilities.add(cap);
        repo.saveAndFlush(c);
        events.audit(user, "capability.added", null, "Added " + in.name() + " to " + c.name);
        return CapabilityView.of(c.capabilities.get(c.capabilities.size() - 1));
    }

    @PutMapping("/{id}/tools")
    @Transactional
    public List<ToolView> replaceTools(@PathVariable String id, @Valid @RequestBody List<@Valid ToolInput> in,
                                       @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        opa.require(Map.of("action", "add_access", "user", user, "catalog", id));
        List<ToolEntry> replacement = in.stream()
                .map(t -> new ToolEntry(c, t.name(), t.tool(), t.category(), checkedUrl(t.url(), "Resource URL"), t.description()))
                .toList();
        c.tools.clear();
        c.tools.addAll(replacement);
        repo.saveAndFlush(c);
        events.audit(user, "tools.updated", null, "Updated tools and resources of " + c.name);
        return c.tools.stream().map(ToolView::of).toList();
    }

    @PutMapping("/{id}/integrations")
    @Transactional
    public IntegrationLinks updateIntegrations(@PathVariable String id, @Valid @RequestBody UpdateIntegrationLinks in,
                                               @RequestHeader("X-User") String user) {
        Catalogue c = find(id);
        opa.require(Map.of("action", "add_access", "user", user, "catalog", id));
        c.cmdbCiId = optionalText(in.cmdbCiId());
        c.cmdbUrl = checkedUrl(in.cmdbUrl(), "CMDB URL");
        c.freshserviceServiceItemId = optionalText(in.freshserviceServiceItemId());
        c.freshserviceUrl = checkedUrl(in.freshserviceUrl(), "Freshservice URL");
        c.academyCourseId = optionalText(in.academyCourseId());
        c.academyUrl = checkedUrl(in.academyUrl(), "Academy URL");
        c.knowledgeBaseUrl = checkedUrl(in.knowledgeBaseUrl(), "Knowledge base URL");
        repo.saveAndFlush(c);
        events.audit(user, "catalogue.integrations.updated", null, "Updated integration links for " + c.name);
        return IntegrationLinks.of(c);
    }

    /** Internal: used by the request service (through the BFF) to read approvers and capability details. */
    @GetMapping("/internal/{id}")
    @Transactional(readOnly = true)
    public CatalogueDetail internal(@PathVariable String id) {
        Catalogue c = find(id);
        return new CatalogueDetail(CatalogueSummary.of(c), c.capabilities.stream().map(CapabilityView::of).toList(),
                IntegrationLinks.of(c));
    }

    // ---- helpers ---------------------------------------------------------------

    private Catalogue find(String id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Catalogue"));
    }

    private boolean canView(String user, String id) {
        return opa.decide(Map.of("action", "view_catalog", "user", user, "catalog", id)).allow();
    }

    private void requireView(String user, String id) {
        if (!canView(user, id)) {
            throw ApiException.forbidden("You cannot see this catalogue");
        }
    }

    private static String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static String checkedUrl(String value, String label) {
        String normalized = optionalText(value);
        if (normalized == null) return null;
        try {
            URI uri = URI.create(normalized);
            if (!uri.isAbsolute() || uri.getHost() == null || uri.getUserInfo() != null
                    || !List.of("http", "https").contains(uri.getScheme().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException();
            }
            return uri.toASCIIString();
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("BAD_INTEGRATION_URL", label + " must be an absolute http(s) URL without embedded credentials");
        }
    }
}
