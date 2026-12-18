package ru.etu.hotel.service;

import java.util.List;
import java.util.Optional;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.RegisterUserRequest;
import ru.etu.hotel.dto.UpdateUserRequest;
import ru.etu.hotel.dto.UserResponse;
import ru.etu.hotel.exception.BusinessRuleException;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.AppUser;
import ru.etu.hotel.model.entity.Employee;
import ru.etu.hotel.repository.AppUserRepository;

/**
 * Учётные записи пользователей. Реализует {@link UserDetailsService} — Spring Security
 * использует его для загрузки пользователя при входе.
 */
@Service
public class UserService implements UserDetailsService {

    private final AppUserRepository userRepository;
    private final EmployeeService employeeService;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository userRepository, EmployeeService employeeService,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.employeeService = employeeService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + username));
        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }

    @Transactional
    public UserResponse register(RegisterUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessRuleException("Пользователь «" + request.username() + "» уже существует");
        }
        AppUser user = new AppUser(request.username(), passwordEncoder.encode(request.password()), request.role());
        if (request.employeeId() != null) {
            user.setEmployee(employeeService.getEntity(request.employeeId()));
        }
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public UserResponse findByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("Пользователь", username));
    }

    /**
     * Изменить роль, активность, пароль и привязку к сотруднику.
     *
     * @param currentUsername кто выполняет операцию: себя нельзя заблокировать или лишить роли,
     *                        иначе система может остаться без администратора
     */
    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request, String currentUsername) {
        AppUser user = getEntity(id);
        boolean losesAccess = !request.enabled() || request.role() != user.getRole();
        if (losesAccess && user.getUsername().equals(currentUsername)) {
            throw new BusinessRuleException("Нельзя заблокировать себя или изменить собственную роль");
        }
        user.setRole(request.role());
        user.setEnabled(request.enabled());
        user.setEmployee(request.employeeId() == null ? null : employeeService.getEntity(request.employeeId()));
        if (request.password() != null) {
            user.changePasswordHash(passwordEncoder.encode(request.password()));
        }
        return UserResponse.from(user);
    }

    @Transactional
    public void delete(Long id, String currentUsername) {
        AppUser user = getEntity(id);
        if (user.getUsername().equals(currentUsername)) {
            throw new BusinessRuleException("Нельзя удалить собственную учётную запись");
        }
        userRepository.delete(user);
    }

    private AppUser getEntity(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Пользователь", id));
    }

    /** Идентификатор сотрудника, привязанного к учётной записи (например, для «моих задач» горничной). */
    @Transactional(readOnly = true)
    public Optional<Long> findEmployeeId(String username) {
        return userRepository.findByUsername(username)
                .map(AppUser::getEmployee)
                .map(Employee::getId);
    }
}
