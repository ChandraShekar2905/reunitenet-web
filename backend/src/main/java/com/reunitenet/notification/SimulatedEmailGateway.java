package com.reunitenet.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Sends nothing. This is the default, so the public demo can never e-mail a real person.
 * The condition decides at startup whether this bean exists at all.
 */
@Component
@ConditionalOnProperty(name = "reunitenet.email.delivery", havingValue = "simulated", matchIfMissing = true)
public class SimulatedEmailGateway implements EmailGatewayAPI {
    private static final Logger log = LoggerFactory.getLogger(SimulatedEmailGateway.class);

    @Override
    public void send(String toAddress, String subject, String body) {
        log.info("Simulated an e-mail: {}", subject);                     // no address: logs are not for personal data
    }

    @Override public String getName() { return "simulated"; }
}
