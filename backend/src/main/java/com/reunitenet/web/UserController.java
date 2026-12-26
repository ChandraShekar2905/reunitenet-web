package com.reunitenet.web;

import com.reunitenet.security.Permission;
import com.reunitenet.security.Role;
import com.reunitenet.service.UserAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Accounts, for administrators. Disabling, a new role and a new password also end the user's open sessions. */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserAdminService users;

    public UserController(UserAdminService users) { this.users = users; }

    public record NewUserRequest(@NotBlank String username, @NotBlank @Size(max = 100) String fullName,
                                 @Email @Size(max = 254) String email, @NotNull Role role, @NotNull String password) { }

    public record RoleRequest(@NotNull Role role) { }

    public record PasswordRequest(@NotNull String password) { }

    public record RoleView(Role role, String label, String description, Set<Permission> permissions) { }

    @GetMapping
    public List<AccountView> list() {
        return users.list().stream().map(AccountView::of).toList();
    }

    /** What each role may do: the page's permission table. */
    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('MANAGE_USERS')")
    public List<RoleView> roles() {
        return Arrays.stream(Role.values())
                .map(r -> new RoleView(r, r.getLabel(), r.getDescription(), r.getPermissions())).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountView create(@Valid @RequestBody NewUserRequest r, Authentication me) {
        return AccountView.of(users.create(me.getName(), r.username(), r.fullName(), r.email(), r.role(), r.password()));
    }

    @PostMapping("/{username}/role")
    public AccountView changeRole(@PathVariable String username, @Valid @RequestBody RoleRequest r, Authentication me) {
        return AccountView.of(users.changeRole(me.getName(), username, r.role()));
    }

    @PostMapping("/{username}/disable")
    public AccountView disable(@PathVariable String username, Authentication me) {
        return AccountView.of(users.disable(me.getName(), username));
    }

    @PostMapping("/{username}/enable")
    public AccountView enable(@PathVariable String username, Authentication me) {
        return AccountView.of(users.enable(me.getName(), username));
    }

    @PostMapping("/{username}/unlock")
    public AccountView unlock(@PathVariable String username, Authentication me) {
        return AccountView.of(users.unlock(me.getName(), username));
    }

    @PostMapping("/{username}/password")
    public AccountView resetPassword(@PathVariable String username, @Valid @RequestBody PasswordRequest r, Authentication me) {
        return AccountView.of(users.resetPassword(me.getName(), username, r.password()));
    }
}
