package ru.etu.hotel.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Источник текущего времени. Сервисы получают {@link Clock} через конструктор,
 * поэтому в тестах время можно «заморозить» на нужной дате.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
