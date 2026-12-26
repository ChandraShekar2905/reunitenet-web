package com.reunitenet.persistence;

import com.reunitenet.security.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, String> {

    /** SELECT ... FOR UPDATE: other transactions wait here until this one ends. In a fixed order, so none deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserAccountEntity u WHERE u.role = :role AND u.active = true ORDER BY u.username")
    List<UserAccountEntity> lockActive(Role role);
}
