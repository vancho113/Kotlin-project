package ru.etu.hotel.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.etu.hotel.dto.ActiveSessionResponse;
import ru.etu.hotel.dto.CurrentUserResponse;
import ru.etu.hotel.dto.LoginRequest;
import ru.etu.hotel.dto.LoginResponse;
import ru.etu.hotel.dto.RegisterUserRequest;
import ru.etu.hotel.dto.UpdateUserRequest;
import ru.etu.hotel.dto.UserResponse;
import ru.etu.hotel.service.UserService;

/**
 * Пользователи и сессии.
 * <p>
 * Вход: {@code POST /api/auth/login} (JSON: username, password) — создаёт HTTP-сессию (cookie JSESSIONID)
 * или HTTP Basic в каждом запросе. Выход: {@code POST /api/auth/logout} (обрабатывает Spring Security).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final SessionRegistry sessionRegistry;
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionStrategy;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(UserService userService, SessionRegistry sessionRegistry,
                          AuthenticationManager authenticationManager,
                          SessionAuthenticationStrategy sessionStrategy,
                          SecurityContextRepository securityContextRepository) {
        this.userService = userService;
        this.sessionRegistry = sessionRegistry;
        this.authenticationManager = authenticationManager;
        this.sessionStrategy = sessionStrategy;
        this.securityContextRepository = securityContextRepository;
    }

    /** Вход: проверяет логин и пароль и сохраняет пользователя в HTTP-сессии. Неверные данные — 401. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest credentials,
                               HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(credentials.username(), credentials.password()));
        sessionStrategy.onAuthentication(authentication, request, response);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        UserResponse user = userService.findByUsername(authentication.getName());
        return new LoginResponse("Успешный вход в систему", user.id(), user.username(), user.role());
    }

    /** Кто я: имя, роли и идентификатор текущей сессии. */
    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        List<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        return new CurrentUserResponse(authentication.getName(), authorities,
                session == null ? null : session.getId());
    }

    /** Создать учётную запись сотрудника (только ADMIN). */
    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterUserRequest request) {
        return userService.register(request);
    }

    @GetMapping("/users")
    public List<UserResponse> users() {
        return userService.findAll();
    }

    @GetMapping("/users/{id}")
    public UserResponse user(@PathVariable Long id) {
        return userService.findById(id);
    }

    /** Изменить учётную запись. Открытые сессии пользователя завершаются, чтобы новые права вступили в силу. */
    @PutMapping("/users/{id}")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request,
                                   Authentication authentication) {
        UserResponse user = userService.update(id, request, authentication.getName());
        expireSessions(user.username());
        return user;
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id, Authentication authentication) {
        String username = userService.findById(id).username();
        userService.delete(id, authentication.getName());
        expireSessions(username);
    }

    /** Активные сессии всех пользователей (только ADMIN). */
    @GetMapping("/sessions")
    public List<ActiveSessionResponse> sessions() {
        return sessionRegistry.getAllPrincipals().stream()
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .map(info -> new ActiveSessionResponse(usernameOf(info.getPrincipal()), info.getSessionId(),
                        info.getLastRequest(), info.isExpired()))
                .toList();
    }

    /** Принудительно завершить все сессии пользователя (только ADMIN). */
    @DeleteMapping("/sessions/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void expireSessions(@PathVariable String username) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(principal -> usernameOf(principal).equals(username))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }

    private static String usernameOf(Object principal) {
        return principal instanceof UserDetails details ? details.getUsername() : String.valueOf(principal);
    }
}
