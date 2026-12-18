package ru.etu.hotel.service;

import java.util.List;

/**
 * Базовый интерфейс сервисов справочников: гости, номера, категории, услуги, сотрудники.
 * Контроллеры зависят от этого интерфейса, а не от конкретной реализации.
 *
 * @param <RQ> тип DTO запроса
 * @param <RS> тип DTO ответа
 */
public interface CrudService<RQ, RS> {

    List<RS> findAll();

    RS findById(Long id);

    RS create(RQ request);

    RS update(Long id, RQ request);

    void delete(Long id);
}
