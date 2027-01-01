package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.service.DashboardService;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Not @Transactional: a shared session could already hold the donors and hide queries.
@SpringBootTest
class DashboardQueryTest {

    @Autowired
    private DashboardService dashboard;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void summaryShowsEachDonorsCountAndTotal() {
        assertThat(dashboard.summary())
                .contains(new DonorTotal("Adom Trust 1", 4, new BigDecimal("1000.00")));
    }

    @Test
    void summaryUsesOneQueryForAllDonors() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        dashboard.summary();

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }
}
