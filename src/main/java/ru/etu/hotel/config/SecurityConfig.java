package ru.etu.hotel.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.ConcurrentSessionControlAuthenticationStrategy;
import org.springframework.security.web.authentication.session.RegisterSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Настройки безопасности.
 * <ul>
 *     <li>аутентификация: JSON-запрос {@code POST /api/auth/login} (создаёт сессию) или HTTP Basic;</li>
 *     <li>пароли хранятся в БД в виде BCrypt-хэша;</li>
 *     <li>доступ к эндпоинтам зависит от роли: ADMIN, RECEPTIONIST, HOUSEKEEPER;</li>
 *     <li>сессии: защита от фиксации сессии, не более одной активной сессии на пользователя,
 *     реестр сессий для просмотра и принудительного завершения администратором.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String RECEPTIONIST = "RECEPTIONIST";
    private static final String HOUSEKEEPER = "HOUSEKEEPER";

    private static final int MAX_SESSIONS_PER_USER = 1;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessionRegistry,
                                                   SecurityContextRepository securityContextRepository)
            throws Exception {
        http
                // API вызывается из Postman/curl и тестов. Для браузерного фронтенда с cookie-сессиями
                // CSRF-защиту нужно включить (например, CookieCsrfTokenRepository).
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        // публичная информация: номера, категории, услуги, отзывы
                        .requestMatchers(HttpMethod.GET, "/api/rooms/**", "/api/room-categories/**",
                                "/api/extras/**", "/api/reviews/**").permitAll()
                        // администрирование
                        .requestMatchers("/api/auth/users/**", "/api/auth/sessions/**").hasRole(ADMIN)
                        .requestMatchers("/api/reports/**", "/api/employees/**").hasRole(ADMIN)
                        .requestMatchers("/api/rooms/**", "/api/room-categories/**", "/api/extras/**")
                        .hasRole(ADMIN)
                        .requestMatchers("/api/reviews/**").hasRole(ADMIN)
                        // график уборки: горничная видит график и отмечает выполнение
                        .requestMatchers(HttpMethod.GET, "/api/cleaning-tasks/**")
                        .hasAnyRole(ADMIN, RECEPTIONIST, HOUSEKEEPER)
                        .requestMatchers(HttpMethod.POST, "/api/cleaning-tasks/*/start",
                                "/api/cleaning-tasks/*/complete").hasAnyRole(ADMIN, HOUSEKEEPER)
                        .requestMatchers("/api/cleaning-tasks/**").hasAnyRole(ADMIN, RECEPTIONIST)
                        // ресепшен
                        .requestMatchers("/api/guests/**", "/api/bookings/**").hasAnyRole(ADMIN, RECEPTIONIST)
                        .anyRequest().authenticated())

                .httpBasic(Customizer.withDefaults())
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.OK))
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"))

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        // запросы в завершённой сессии отклоняются: по умолчанию Spring отвечает 200 с текстом
                        .maximumSessions(MAX_SESSIONS_PER_USER)
                        .expiredSessionStrategy(event -> event.getResponse()
                                .sendError(HttpStatus.UNAUTHORIZED.value(), "Сессия завершена"))
                        .sessionRegistry(sessionRegistry))

                // вместо редиректа на страницу входа возвращаем 401 — так удобнее для REST-клиентов
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

        return http.build();
    }

    /** Проверяет логин и пароль через {@code UserService} и {@code PasswordEncoder}. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /** Хранит данные вошедшего пользователя в HTTP-сессии. */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Что происходит с сессиями при входе:
     * <ol>
     *     <li>прежняя сессия этого пользователя завершается (одна активная сессия на пользователя);</li>
     *     <li>идентификатор сессии меняется — защита от session fixation;</li>
     *     <li>новая сессия записывается в реестр.</li>
     * </ol>
     */
    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(SessionRegistry sessionRegistry) {
        var concurrency = new ConcurrentSessionControlAuthenticationStrategy(sessionRegistry);
        concurrency.setMaximumSessions(MAX_SESSIONS_PER_USER);
        return new CompositeSessionAuthenticationStrategy(List.of(
                concurrency,
                new ChangeSessionIdAuthenticationStrategy(),
                new RegisterSessionAuthenticationStrategy(sessionRegistry)));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Сообщает реестру сессий о создании и уничтожении HTTP-сессий. */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}
