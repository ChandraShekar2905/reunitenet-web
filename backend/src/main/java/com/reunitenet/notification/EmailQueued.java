package com.reunitenet.notification;

/** Observer pattern - the event published when an e-mail has been saved and is waiting to be sent. */
public record EmailQueued(Long notificationId) { }
