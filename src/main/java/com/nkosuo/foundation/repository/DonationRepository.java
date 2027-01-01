package com.nkosuo.foundation.repository;

import com.nkosuo.foundation.model.Donation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonationRepository extends JpaRepository<Donation, Long> {

    boolean existsByReference(String reference);
}
