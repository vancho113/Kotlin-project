package ru.etu.hotel.model.enums;

/**
 * Вид уборки. Для каждого вида задана нормативная длительность в минутах —
 * она используется при равномерном распределении задач между горничными.
 */
public enum CleaningType {
    /** Ежедневная уборка номера, в котором живёт гость. */
    DAILY(20),
    /** Уборка после выезда гостя: смена белья, подготовка к новому заезду. */
    CHECKOUT(45),
    /** Генеральная уборка. */
    DEEP(90);

    private final int durationMinutes;

    CleaningType(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }
}
