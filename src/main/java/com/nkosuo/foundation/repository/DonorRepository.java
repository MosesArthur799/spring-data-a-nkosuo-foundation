package com.nkosuo.foundation.repository;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.dto.DonorView;
import com.nkosuo.foundation.model.Donor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DonorRepository extends JpaRepository<Donor, Long> {

    // Left join, so a donor who has not given yet still appears, with a total of 0.
    @Query("""
            select new com.nkosuo.foundation.dto.DonorTotal(
                donor.name, count(donation), coalesce(sum(donation.amount), 0.0))
            from Donor donor
            left join donor.donations donation
            group by donor.id, donor.name
            order by donor.id
            """)
    List<DonorTotal> findDonorTotals();

    @Query(value = """
            select new com.nkosuo.foundation.dto.DonorView(
                donor.id, donor.name, size(donor.donations))
            from Donor donor
            """,
            countQuery = "select count(donor) from Donor donor")
    Page<DonorView> findDonorViews(Pageable pageable);
}
