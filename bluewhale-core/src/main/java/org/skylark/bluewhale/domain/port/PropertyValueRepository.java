package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.PropertyValue;

import java.util.List;

public interface PropertyValueRepository {

    void save(PropertyValue value);

    List<PropertyValue> findByEntityId(UnitId entityId);

    List<PropertyValue> findByPropertyId(String propertyId);
}