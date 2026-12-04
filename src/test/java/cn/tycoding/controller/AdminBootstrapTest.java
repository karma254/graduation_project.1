package cn.tycoding.controller;

import cn.tycoding.entity.User;
import cn.tycoding.init.AdminBootstrap;
import cn.tycoding.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationRunner;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {
    @Test
    void createsInitialAdminOnlyWhenNoAdminExistsAndPasswordIsSupplied() throws Exception {
        UserService users = mock(UserService.class);
        when(users.findByRole(1)).thenReturn(Collections.emptyList());
        ApplicationRunner runner = new AdminBootstrap().initialAdmin(users, "fresh-secret-password");

        runner.run(null);

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(users).create(user.capture());
        assertEquals("admin", user.getValue().getUsername());
        assertEquals(1, user.getValue().getRole());
        assertEquals(1, user.getValue().getStatus());
    }

    @Test
    void doesNotResetExistingAdminOrCreatePredictablePassword() throws Exception {
        UserService users = mock(UserService.class);
        when(users.findByRole(1)).thenReturn(Collections.singletonList(new User("admin", "existing")))
                .thenReturn(Collections.emptyList());
        new AdminBootstrap().initialAdmin(users, "new-secret-password").run(null);
        new AdminBootstrap().initialAdmin(users, "short").run(null);
        verify(users, never()).create(any(User.class));
    }
}
