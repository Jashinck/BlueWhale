package org.skylark.bluewhale.domain.rule;

import java.util.List;
import java.util.Map;

public final class FactSet {

    private final Map<String, Object> facts;

    private FactSet(Map<String, Object> facts) {
        this.facts = Map.copyOf(facts);
    }

    public static FactSet of(Map<String, Object> facts) {
        return new FactSet(facts == null ? Map.of() : facts);
    }

    public Map<String, Object> asMap() {
        return facts;
    }

    public boolean containsAll(List<String> keys) {
        return missing(keys).isEmpty();
    }

    public List<String> missing(List<String> keys) {
        if (keys == null) {
            return List.of();
        }
        return keys.stream().filter(key -> !facts.containsKey(key)).toList();
    }
}