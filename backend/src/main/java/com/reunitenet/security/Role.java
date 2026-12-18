package com.reunitenet.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.reunitenet.security.Permission.*;

/**
 * Role-based access control: each role grants a fixed set of permissions (unchanged from the legacy app).
 * In Spring Security terms, a user's authorities are "ROLE_<role>" plus the name of every permission,
 * so endpoints can be guarded with hasAuthority('CONFIRM_MATCH').
 */
public enum Role {
    ADMIN("Administrator", "Full access, including user management and data reset",
            EnumSet.allOf(Permission.class)),
    COORDINATOR("Coordinator", "Runs the operation: imports data, confirms matches, closes cases, requests dataset deletion",
            EnumSet.of(VIEW_DATA, LOAD_SAMPLE_DATA, IMPORT_DATA, FILE_REPORT, SEARCH_MATCHES, REQUEST_REVIEW, CONFIRM_MATCH,
                    REJECT_MATCH, MARK_REUNITED, REQUEST_DATASET_DELETION, UNDO_ACTIONS, VIEW_AUDIT, EXPORT_REPORTS)),
    VOLUNTEER("Volunteer", "Files reports, searches and requests reviews; a coordinator confirms matches",
            EnumSet.of(VIEW_DATA, FILE_REPORT, SEARCH_MATCHES, REQUEST_REVIEW));

    private final String label;
    private final String description;
    private final Set<Permission> permissions;

    Role(String label, String description, Set<Permission> permissions) {
        this.label = label;
        this.description = description;
        this.permissions = permissions;
    }

    public boolean grants(Permission p)     { return permissions.contains(p); }
    public String getLabel()                { return label; }
    public String getDescription()          { return description; }
    public Set<Permission> getPermissions() { return EnumSet.copyOf(permissions); }

    /** What Spring Security checks: ROLE_COORDINATOR, IMPORT_DATA, FILE_REPORT, ... */
    public List<GrantedAuthority> authorities() {
        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_" + name()));
        permissions.forEach(p -> list.add(new SimpleGrantedAuthority(p.name())));
        return list;
    }
}
