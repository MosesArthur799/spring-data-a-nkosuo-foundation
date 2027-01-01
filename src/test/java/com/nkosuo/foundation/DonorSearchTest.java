package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import com.nkosuo.foundation.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DonorSearchTest {

    private static final String NAME = "Adom";
    private static final int DONORS_WITH_THAT_NAME = 20;
    private static final String SQL_TYPED_INTO_THE_SEARCH = "' OR '1'='1";

    @Autowired
    private SearchService search;

    @Test
    void searchFindsDonorsByPartOfTheirName() {
        assertThat(search.searchByName(NAME)).hasSize(DONORS_WITH_THAT_NAME);
    }

    @Test
    void sqlTypedIntoTheSearchFindsNobody() {
        assertThat(search.searchByName(SQL_TYPED_INTO_THE_SEARCH)).isEmpty();
    }

    // A record prints every field it has, so a private field added later would show up here.
    @Test
    void searchResultsLeaveOutPrivateDetails() {
        assertThat(search.searchByName(NAME).toString())
                .contains(NAME)
                .doesNotContain("@example.com", "Prefers to give anonymously");
    }
}
