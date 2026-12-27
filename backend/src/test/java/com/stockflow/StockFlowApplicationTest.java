package com.stockflow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class StockFlowApplicationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void startsAndUsesTheTestDatabase() {
        String database = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);

        assertThat(database).isEqualTo("stockflow_test");
    }
}
