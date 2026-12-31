package com.nkosuo.foundation.bootstrap;
import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.DonorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Seeds a staging-sized data set: 120 donors with 4 donations each.
@Component
@org.springframework.core.annotation.Order(1)
public class DataSeeder implements CommandLineRunner {

    private static final String[] NAMES = {"Adom Trust", "Bediako Fund", "Chorkor Outreach", "Densu Care", "Efua Fund", "Fosu Family"};
    private static final String[] NOTES = {"Prefers to give anonymously; never publish the name.", "Call before the end of the quarter, not by email.", "Interested in girls' education projects in the North.", "Matched gift through employer; send the receipt to HR.", "", "Asked to stop the newsletter but keep the annual report."};

    private final DonorRepository donors;
    private final DonationRepository donations;

    public DataSeeder(DonorRepository donors, DonationRepository donations) {
        this.donors = donors;
        this.donations = donations;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (donors.count() > 0) return;
        for (int i = 0; i < 120; i++) {
            String name = NAMES[i % NAMES.length] + " " + (i / NAMES.length + 1);
            Donor p = donors.save(new Donor(name, "donor" + (i + 1) + "@example.com", NOTES[i % NOTES.length]));
            for (int j = 1; j <= 4; j++) {
                Donation c = new Donation(100.0 * j, "REF-" + (i + 1) + "-" + j, LocalDate.now().minusDays(j));
                p.addDonation(c);
                donations.save(c);
            }
        }
    }
}
