package org.skylark.bluewhale.domain.ontology;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record OntologySchema(
        String version,
        List<PropertyDef> properties,
        List<EntityType> entityTypes,
        List<RelationType> relationTypes
) {

    public OntologySchema {
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("ontology version is required");
        }
        properties = properties == null ? List.of() : List.copyOf(properties);
        entityTypes = entityTypes == null ? List.of() : List.copyOf(entityTypes);
        relationTypes = relationTypes == null ? List.of() : List.copyOf(relationTypes);
        Set<String> propertyIds = new HashSet<>();
        for (PropertyDef property : properties) {
            if (!propertyIds.add(property.id())) {
                throw new IllegalArgumentException("duplicate ontology property: " + property.id());
            }
        }
        Set<String> entityIds = new HashSet<>();
        for (EntityType entityType : entityTypes) {
            if (!entityIds.add(entityType.id())) {
                throw new IllegalArgumentException("duplicate entity type: " + entityType.id());
            }
        }
        Set<String> relationIds = new HashSet<>();
        for (RelationType relationType : relationTypes) {
            if (!relationIds.add(relationType.id())) {
                throw new IllegalArgumentException("duplicate relation type: " + relationType.id());
            }
            if (relationType.domain() != null && !entityIds.contains(relationType.domain())) {
                throw new IllegalArgumentException("relation domain references unknown entity type: " + relationType.domain());
            }
            if (relationType.range() != null && !entityIds.contains(relationType.range())) {
                throw new IllegalArgumentException("relation range references unknown entity type: " + relationType.range());
            }
        }
    }

    public boolean hasProperty(String id) {
        return property(id).isPresent();
    }

    public Optional<PropertyDef> property(String id) {
        return properties.stream().filter(property -> property.id().equals(id)).findFirst();
    }

    public boolean isAllowedValue(String propertyId, String value) {
        return property(propertyId).map(def -> def.allows(value)).orElse(false);
    }

    public List<PropertyDef> requiredBindProperties() {
        return properties.stream().filter(PropertyDef::bindsRequired).toList();
    }

    public boolean hasEntityType(String id) {
        return entityType(id).isPresent();
    }

    public Optional<EntityType> entityType(String id) {
        return entityTypes.stream().filter(type -> type.id().equals(id)).findFirst();
    }

    public boolean hasRelationType(String id) {
        return relationType(id).isPresent();
    }

    public Optional<RelationType> relationType(String id) {
        return relationTypes.stream().filter(type -> type.id().equals(id)).findFirst();
    }

    public boolean isSubtypeOf(String child, String ancestor) {
        if (child == null || ancestor == null) {
            return false;
        }
        Set<String> visited = new HashSet<>();
        String current = child;
        while (current != null && visited.add(current)) {
            if (current.equals(ancestor)) {
                return true;
            }
            current = entityType(current).map(EntityType::parent).orElse(null);
        }
        return false;
    }
}