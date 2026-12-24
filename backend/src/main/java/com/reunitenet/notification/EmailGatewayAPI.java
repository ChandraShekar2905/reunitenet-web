package com.reunitenet.notification;

/** Adapter pattern - target: how the app sends an e-mail, whatever delivers it. Throws if it can't be delivered. */
public interface EmailGatewayAPI {
    void send(String toAddress, String subject, String body);

    /** Stored with each e-mail as its delivery method, e.g. "simulated". */
    String getName();
}
