package ru.etu.hotel.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.etu.hotel.dto.RegisterUserRequest;
import ru.etu.hotel.dto.UpdateUserRequest;
import ru.etu.hotel.dto.UserResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.model.entity.AppUser;
import ru.etu.hotel.model.enums.Role;
import ru.etu.hotel.repository.AppUserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private AppUserRepository userRepository;
    @Mock
    private EmployeeService employeeService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserService userService;

    private AppUser admin;

    @BeforeEach
    void setUp() {
        admin = new AppUser("admin", "old-hash", Role.ADMIN);
        admin.setId(1L);
    }

    @Test
    void registerStoresEncodedPassword() {
        when(passwordEncoder.encode("secret123")).thenReturn("new-hash");
        when(userRepository.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser saved = invocation.getArgument(0);
            assertThat(saved.getPasswordHash()).isEqualTo("new-hash");
            return saved;
        });

        UserResponse response = userService.register(
                new RegisterUserRequest("reception", "secret123", Role.RECEPTIONIST, null));

        assertThat(response.username()).isEqualTo("reception");
        verify(passwordEncoder).encode("secret123");
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(userRepository.existsByUsername("admin")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(new RegisterUserRequest("admin", "secret123", Role.ADMIN, null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loadUserByUsernameMapsRoleAndEnabledFlag() {
        admin.setEnabled(false);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        UserDetails details = userService.loadUserByUsername("admin");

        assertThat(details.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    void loadUserByUsernameFailsForUnknownUser() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.loadUserByUsername("ghost"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void updateWithoutPasswordKeepsOldHash() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        UserResponse response = userService.update(1L,
                new UpdateUserRequest(Role.RECEPTIONIST, true, null, null), "another_admin");

        assertThat(response.role()).isEqualTo(Role.RECEPTIONIST);
        assertThat(admin.getPasswordHash()).isEqualTo("old-hash");
    }

    @Test
    void adminCannotLockHimselfOut() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.update(1L, new UpdateUserRequest(Role.ADMIN, false, null, null), "admin"))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> userService.delete(1L, "admin")).isInstanceOf(BusinessRuleException.class);
        assertThat(admin.isEnabled()).isTrue();
        verify(userRepository, never()).delete(any());
    }
}
