package com.reunitenet.notification;

import com.jayway.jsonpath.JsonPath;
import com.reunitenet.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

/** With delivery=smtp the app talks to a real mail server: here Mailpit, whose web API shows what arrived. */
@SpringBootTest(properties = "reunitenet.email.delivery=smtp")
@Import(TestcontainersConfiguration.class)
@Testcontainers
class SmtpEmailGatewayTest {
    @Container
    static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:v1.35")
            .withExposedPorts(1025, 8025).waitingFor(Wait.forHttp("/readyz").forPort(8025));

    @DynamicPropertySource
    static void mailServer(DynamicPropertyRegistry r) {
        r.add("spring.mail.host", MAILPIT::getHost);
        r.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
    }

    private final EmailGatewayAPI gateway;

    @Autowired
    SmtpEmailGatewayTest(EmailGatewayAPI gateway) { this.gateway = gateway; }

    @Test
    void theMailServerReceivesTheEmail() {
        assertInstanceOf(SmtpEmailGateway.class, gateway);
        gateway.send("aisha@example.org", "ReuniteNet update on CASE-1", "Hello José,\n\nA match has been confirmed.");

        String mail = RestClient.create("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025))
                .get().uri("/api/v1/message/latest").retrieve().body(String.class);
        assertEquals("aisha@example.org", JsonPath.read(mail, "$.To[0].Address"));
        assertEquals("no-reply@reunitenet.com", JsonPath.read(mail, "$.From.Address"));
        assertEquals("ReuniteNet", JsonPath.read(mail, "$.From.Name"));
        assertEquals("ReuniteNet update on CASE-1", JsonPath.read(mail, "$.Subject"));
        String text = JsonPath.read(mail, "$.Text");
        assertTrue(text.startsWith("Hello José,"), text);
    }
}
