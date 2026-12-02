package com.mishcon.portal.catalog;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/** Cost figures for a catalogue's service. Sample data until a real billing source is connected. */
@Entity
@Table(name = "billing")
public class Billing {
    @Id
    String catalogueId;
    String costCentre;
    int monthlyBudget;

    /** Oldest first. The last entry is the current month. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "billing_months", joinColumns = @JoinColumn(name = "catalogue_id"))
    @OrderColumn(name = "position")
    @Column(name = "amount")
    List<Integer> lastSixMonths = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "billing_split", joinColumns = @JoinColumn(name = "catalogue_id"))
    @OrderColumn(name = "position")
    List<CostLine> thisMonthByCapability = new ArrayList<>();

    @Embeddable
    public static class CostLine {
        String capability;
        int amount;

        protected CostLine() {}

        CostLine(String capability, int amount) {
            this.capability = capability;
            this.amount = amount;
        }
    }

    protected Billing() {}

    Billing(String catalogueId, String costCentre, int monthlyBudget, List<Integer> lastSixMonths, List<CostLine> split) {
        this.catalogueId = catalogueId;
        this.costCentre = costCentre;
        this.monthlyBudget = monthlyBudget;
        this.lastSixMonths = new ArrayList<>(lastSixMonths);
        this.thisMonthByCapability = new ArrayList<>(split);
    }
}
