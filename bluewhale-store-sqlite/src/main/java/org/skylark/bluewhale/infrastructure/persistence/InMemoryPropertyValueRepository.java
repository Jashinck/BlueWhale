package org.skylark.bluewhale.infrastructure.persistence;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.PropertyValue;
import org.skylark.bluewhale.domain.port.PropertyValueRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
@ConditionalOnProperty(name = "bluewhale.store.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryPropertyValueRepository implements PropertyValueRepository {

    private final CopyOnWriteArrayList<PropertyValue> store = new CopyOnWriteArrayList<>();

    @Override
    public void save(PropertyValue value) {
        store.add(value);
    }

    @Override
    public List<PropertyValue> findByEntityId(UnitId entityId) {
        return store.stream().filter(value -> value.entityId().equals(entityId)).toList();
    }

    @Override
    public List<PropertyValue> findByPropertyId(String propertyId) {
        return store.stream().filter(value -> value.propertyId().equals(propertyId)).toList();
    }
}