package com.nkosuo.foundation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "donations")
public class Donation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donor_id")
    private Donor donor;

    private double amount;

    @Column(unique = true)
    private String reference;

    private LocalDate date;

    protected Donation() {
    }

    public Donation(double amount, String reference, LocalDate date) {
        this.amount = amount;
        this.reference = reference;
        this.date = date;
    }

    public Long getId() {
        return id;
    }

    public Donor getDonor() {
        return donor;
    }

    public void setDonor(Donor donor) {
        this.donor = donor;
    }

    public double getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }

    public LocalDate getDate() {
        return date;
    }
}
