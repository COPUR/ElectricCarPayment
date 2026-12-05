package com.steerco.electriccarpayment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ElectricCarPaymentApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextAndActuatorHealthLoadCleanly() throws Exception {
        assertThat(applicationContext).isNotNull();
        assertThat(applicationContext.getEnvironment().getProperty("spring.application.name"))
            .isEqualTo("ElectricCarPayment");

        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/v1/payments/status"))
            .andExpect(status().is4xxClientError());

        var uds = applicationContext.getBean(org.springframework.security.core.userdetails.UserDetailsService.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> uds.loadUserByUsername("any-user"))
            .isInstanceOf(org.springframework.security.core.userdetails.UsernameNotFoundException.class);

        try (ConfigurableApplicationContext ctx = ElectricCarPaymentApplication.start(
            "--spring.profiles.active=test",
            "--spring.main.web-application-type=none"
        )) {
            assertThat(ctx.isRunning()).isTrue();
        }
        ElectricCarPaymentApplication.main(new String[]{
            "--spring.profiles.active=test",
            "--spring.main.web-application-type=none",
            "--spring.main.register-shutdown-hook=false"
        });
    }
}
