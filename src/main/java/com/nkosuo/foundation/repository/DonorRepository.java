package com.nkosuo.foundation.repository;
import com.nkosuo.foundation.model.Donor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorRepository extends JpaRepository<Donor, Long> {
}
