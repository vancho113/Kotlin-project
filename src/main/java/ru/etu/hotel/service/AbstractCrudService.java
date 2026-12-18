package ru.etu.hotel.service;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.exception.NotFoundException;
import ru.etu.hotel.model.entity.BaseEntity;

/**
 * Обобщённый CRUD-сервис (наследование + обобщения).
 * <p>
 * Реализует типовые операции «получить все / по id / создать / изменить / удалить»,
 * а наследники описывают только специфику своей сущности: как создать её из запроса,
 * как обновить и как преобразовать в ответ.
 *
 * @param <E>  тип сущности
 * @param <RQ> тип DTO запроса
 * @param <RS> тип DTO ответа
 */
public abstract class AbstractCrudService<E extends BaseEntity, RQ, RS> implements CrudService<RQ, RS> {

    protected final JpaRepository<E, Long> repository;
    private final String entityName;

    protected AbstractCrudService(JpaRepository<E, Long> repository, String entityName) {
        this.repository = repository;
        this.entityName = entityName;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RS> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RS findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Override
    @Transactional
    public RS create(RQ request) {
        E entity = createEntity(request);
        return toResponse(repository.save(entity));
    }

    @Override
    @Transactional
    public RS update(Long id, RQ request) {
        E entity = getEntity(id);
        updateEntity(entity, request);
        return toResponse(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        E entity = getEntity(id);
        beforeDelete(entity);
        repository.delete(entity);
    }

    /** Найти сущность или выбросить {@link NotFoundException}. */
    @Transactional(readOnly = true)
    public E getEntity(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(entityName, id));
    }

    protected abstract E createEntity(RQ request);

    protected abstract void updateEntity(E entity, RQ request);

    protected abstract RS toResponse(E entity);

    /** Проверки перед удалением (например, нельзя удалить категорию, в которой есть номера). */
    protected void beforeDelete(E entity) {
        // по умолчанию проверок нет
    }
}
