package com.nkosuo.foundation.bootstrap;

import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.DonorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Seeds a staging-sized data set: 120 donors with 4 donations each.
@Component
@Order(1)
public class DataSeeder implements CommandLineRunner {

    private static final int DONOR_COUNT = 120;
    private static final int DONATIONS_PER_DONOR = 4;
    private static final long AMOUNT_STEP = 100;

    private static final String[] NAMES = {
        "Adom Trust",
        "Bediako Fund",
        "Chorkor Outreach",
        "Densu Care",
        "Efua Fund",
        "Fosu Family"
    };
    private static final String[] NOTES = {
        "Prefers to give anonymously; never publish the name.",
        "Call before the end of the quarter, not by email.",
        "Interested in girls' education projects in the North.",
        "Matched gift through employer; send the receipt to HR.",
        "",
        "Asked to stop the newsletter but keep the annual report."
    };

    private final DonorRepository donors;
    private final DonationRepository donations;

    public DataSeeder(DonorRepository donors, DonationRepository donations) {
        this.donors = donors;
        this.donations = donations;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (donors.count() > 0) {
            return;
        }
        for (int i = 0; i < DONOR_COUNT; i++) {
            seedDonor(i);
        }
    }

    private void seedDonor(int index) {
        int donorNumber = index + 1;
        String name = NAMES[index % NAMES.length] + " " + (index / NAMES.length + 1);
        String email = "donor" + donorNumber + "@example.com";
        Donor donor = donors.save(new Donor(name, email, NOTES[index % NOTES.length]));
        for (int i = 1; i <= DONATIONS_PER_DONOR; i++) {
            Donation donation = new Donation(
                    BigDecimal.valueOf(AMOUNT_STEP * i),
                    "REF-" + donorNumber + "-" + i,
                    LocalDate.now().minusDays(i));
            donor.addDonation(donation);
            donations.save(donation);
        }
    }
}
