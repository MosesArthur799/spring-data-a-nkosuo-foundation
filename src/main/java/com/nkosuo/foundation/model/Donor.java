package com.nkosuo.foundation.model;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Donor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;

    // Free-form notes staff type in. No fixed structure.
    @Column(length = 2000)
    private String notes;

    @OneToMany(mappedBy = "donor", fetch = FetchType.LAZY)
    private List<Donation> donations = new ArrayList<>();

    protected Donor() {}
    public Donor(String name, String email, String notes) { this.name = name; this.email = email; this.notes = notes; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getNotes() { return notes; }
    public List<Donation> getDonations() { return donations; }
    public void addDonation(Donation c) { donations.add(c); c.setDonor(this); }
}
