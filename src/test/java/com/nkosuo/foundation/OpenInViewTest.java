package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;

@SpringBootTest
class OpenInViewTest {

    @Autowired
    private ApplicationContext context;

    // Spring Boot adds this interceptor only while open-in-view is on.
    @Test
    void sessionIsNotKeptOpenForTheWholeRequest() {
        assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class))
                .isEmpty();
    }
}
