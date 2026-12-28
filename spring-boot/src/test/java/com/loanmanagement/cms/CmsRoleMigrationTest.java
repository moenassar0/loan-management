package com.loanmanagement.cms;

import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CmsRoleMigrationTest {
    @Test
    void initializesRolesOnceAndRequiresAnExistingRoleForEachUser() throws Exception {
        try (var source = new SingleConnectionDataSource("jdbc:h2:mem:roles;MODE=MySQL", "sa", "", true)) {
            var migration = new SpringLiquibase();
            migration.setResourceLoader(new DefaultResourceLoader());
            migration.setDataSource(source);
            migration.setChangeLog("classpath:db/changelog/db.changelog-master.xml");
            migration.afterPropertiesSet();
            migration.afterPropertiesSet();

            var jdbc = new JdbcTemplate(source);
            assertThat(jdbc.queryForList("SELECT code FROM roles ORDER BY code", String.class))
                    .containsExactly("ADMIN", "REVIEWER");
            assertThat(jdbc.queryForObject("SELECT code FROM roles WHERE registration_default", String.class))
                    .isEqualTo("REVIEWER");
            String insert = "INSERT INTO cms_users (full_name, email, password_hash, role_id) VALUES ('A', 'a@example.com', 'hash', ?)";
            assertThatThrownBy(() -> jdbc.update(insert, (Long) null))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, -1L))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
