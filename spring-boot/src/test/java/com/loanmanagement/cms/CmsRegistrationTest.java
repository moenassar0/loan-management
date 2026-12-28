package com.loanmanagement.cms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.transaction.TransactionalTestExecutionListener;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestExecutionListeners({DependencyInjectionTestExecutionListener.class, TransactionalTestExecutionListener.class})
@Transactional
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:registration;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password="
})
class CmsRegistrationTest {
    private static final String ENDPOINT = "/api/cms/register";
    private static final String BODY = """
            {"fullName":"Loan Reviewer","email":"Reviewer@Example.com","password":"example-password-for-tests"}
            """;

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate database;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void registersUserHashesPasswordAndRejectsDuplicateEmail() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("reviewer@example.com"))
                .andExpect(jsonPath("$.role").value("REVIEWER"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        String hash = database.queryForObject("SELECT password_hash FROM cms_users", String.class);
        assertThat(database.queryForObject("""
                SELECT r.code FROM roles r JOIN cms_users u ON u.role_id = r.id WHERE u.email = ?
                """, String.class, "reviewer@example.com")).isEqualTo("REVIEWER");
        assertThat(passwordEncoder.matches("example-password-for-tests", hash)).isTrue();
        mvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY.replace("Reviewer@Example.com", "reviewer@example.com")))
                .andExpect(status().isConflict());
        assertThat(database.queryForObject("SELECT COUNT(*) FROM cms_users", Integer.class)).isOne();
    }

    @Test
    void acceptsDatabaseDefinedRolesAndResolvesTheirFeatures() throws Exception {
        database.update("INSERT INTO roles (code) VALUES ('AUDITOR')");
        database.update("INSERT INTO features (feature_key) VALUES ('loans.view'), ('reviews.view')");
        database.update("""
                INSERT INTO role_features (role_id, feature_key)
                SELECT r.id, f.feature_key FROM roles r CROSS JOIN features f WHERE r.code = 'AUDITOR'
                """);
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("}", ", \"role\": \"AUDITOR\"}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("AUDITOR"));
        assertThat(database.queryForList("""
                SELECT rf.feature_key FROM role_features rf
                JOIN cms_users u ON u.role_id = rf.role_id WHERE u.email = ?
                """, String.class, "reviewer@example.com"))
                .containsExactlyInAnyOrder("loans.view", "reviews.view");
    }

    @Test
    void unknownRoleDoesNotCreateUser() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("}", ", \"role\": \"UNKNOWN\"}")))
                .andExpect(status().isBadRequest());
        assertThat(database.queryForObject("SELECT COUNT(*) FROM cms_users", Integer.class)).isZero();
    }

    @Test
    void rejectsShortPasswordWithoutEchoingIt() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        String password = "tooShort123";
        mvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("example-password-for-tests", password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(content().string(not(containsString(password))));
    }

    @Test
    void returnsSharedErrorForMalformedRegistration() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
