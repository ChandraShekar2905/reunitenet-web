package com.reunitenet.audit;

import com.reunitenet.persistence.AuditEntryEntity;
import com.reunitenet.persistence.AuditEntryRepository;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Observer pattern - concrete observer: writes every action to the audit trail. */
@Component
public class AuditListener {
    private static final String ROLE_PREFIX = "ROLE_";

    private final AuditEntryRepository entries;
    private final Clock clock;

    public AuditListener(AuditEntryRepository entries, Clock clock) {
        this.entries = entries;
        this.clock = clock;
    }

    /**
     * A plain @EventListener runs at once, inside the action's own transaction: the action and its audit entry are
     * saved together or not at all. (Re-match alerts do the opposite and wait for the commit.)
     * MANDATORY: fail loudly if someone publishes this event outside a transaction.
     */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void onAction(ActionPerformed action) {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        String role = user.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(a -> a != null && a.startsWith(ROLE_PREFIX)).map(a -> a.substring(ROLE_PREFIX.length()))
                .findFirst().orElse(null);
        entries.save(new AuditEntryEntity(clock.instant(), user.getName(), role, action.type(), action.caseId(),
                action.description()));
    }
}
