package com.nkosuo.foundation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(
        name = "donations",
        indexes = @Index(name = "idx_donations_donor", columnList = "donor_id"))
public class Donation {

    public static final int AMOUNT_DECIMALS = 2;
    private static final int AMOUNT_DIGITS = 19;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @Column(nullable = false, precision = AMOUNT_DIGITS, scale = AMOUNT_DECIMALS)
    private BigDecimal amount;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(nullable = false)
    private LocalDate date;

    @CreatedBy
    @Column(nullable = false, updatable = false)
    private String recordedBy;

    protected Donation() {
    }

    public Donation(BigDecimal amount, String reference, LocalDate date) {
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

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getRecordedBy() {
        return recordedBy;
    }
}
