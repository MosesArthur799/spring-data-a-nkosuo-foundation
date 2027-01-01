package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

// Not @Transactional: a shared session could already hold the donors and hide queries.
@SpringBootTest
class DonorListTest {

    private static final String DONORS_URL = "/api/donors";
    private static final int PAGE_SIZE = 20;
    private static final int PAGE_AND_COUNT_QUERIES = 2;
    private static final int FIRST_ID_ON_SECOND_PAGE = PAGE_SIZE + 1;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listSendsOnePageOfDonors() throws Exception {
        mockMvc.perform(get(DONORS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..donationCount", hasSize(PAGE_SIZE)));
    }

    @Test
    void listUsesOneQueryForThePageAndOneForTheCount() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        mockMvc.perform(get(DONORS_URL)).andExpect(status().isOk());

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(PAGE_AND_COUNT_QUERIES);
    }

    @Test
    void secondPageStartsWhereTheFirstPageEnds() throws Exception {
        mockMvc.perform(get(DONORS_URL).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(FIRST_ID_ON_SECOND_PAGE));
    }

    @Test
    void negativePageNumberIsRejected() throws Exception {
        mockMvc.perform(get(DONORS_URL).param("page", "-1"))
                .andExpect(status().isBadRequest());
    }
}
