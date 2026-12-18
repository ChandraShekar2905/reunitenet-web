package com.reunitenet.web;

import com.reunitenet.security.Permission;
import com.reunitenet.security.Role;

import java.util.Set;

/** The signed-in user, with the permissions the frontend uses to show or hide actions. */
public record UserView(String username, String fullName, String role, String roleLabel, Set<Permission> permissions) {

    static UserView of(String username, String fullName, Role role) {
        return new UserView(username, fullName, role.name(), role.getLabel(), role.getPermissions());
    }
}
