package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.service.DashboardService;
import com.nkosuo.foundation.service.ImportService;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.serializer.RedisSerializer;

// An in-memory cache, so the test needs no Redis. Its own database, so the imported
// donation does not change the totals that other tests check.
@SpringBootTest(properties = {
    "spring.cache.type=simple",
    "spring.datasource.url=jdbc:h2:mem:dashboard-cache;DB_CLOSE_DELAY=-1"
})
class DashboardCacheTest {

    private static final long DONOR_ID = 2L;

    @Autowired
    private DashboardService dashboard;

    @Autowired
    private ImportService importer;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void secondReadDoesNotQueryTheDatabase() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        dashboard.summary();
        statistics.clear();

        dashboard.summary();

        assertThat(statistics.getPrepareStatementCount()).isZero();
    }

    @Test
    void successfulImportShowsOnTheNextRead() throws ImportException {
        dashboard.summary();

        importer.importBatch("BATCH-GOOD", List.of(new ImportRow(DONOR_ID, 50, "CACHE-1")));

        assertThat(dashboard.summary())
                .contains(new DonorTotal("Bediako Fund 1", 5, new BigDecimal("1050.00")));
    }

    // The cache in this test never turns the figures into bytes, but Redis does.
    @Test
    void figuresSurviveBeingStoredInRedis() {
        RedisSerializer<Object> serializer = RedisSerializer.java();
        List<DonorTotal> figures = dashboard.summary();

        assertThat(serializer.deserialize(serializer.serialize(figures))).isEqualTo(figures);
    }
}
