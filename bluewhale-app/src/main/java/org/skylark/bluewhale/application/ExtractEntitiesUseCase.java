package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;
import org.skylark.bluewhale.domain.knowledge.EntityMention;
import org.skylark.bluewhale.domain.knowledge.KnowledgeValidationGate;
import org.skylark.bluewhale.domain.port.EntityExtractionPort;
import org.skylark.bluewhale.domain.port.OntologyPort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ExtractEntitiesUseCase {

    private final EntityExtractionPort extractionPort;
    private final ResolveEntitiesUseCase resolveEntities;
    private final OntologyPort ontologyPort;

    public ExtractEntitiesUseCase(EntityExtractionPort extractionPort,
                                  ResolveEntitiesUseCase resolveEntities, OntologyPort ontologyPort) {
        this.extractionPort = extractionPort;
        this.resolveEntities = resolveEntities;
        this.ontologyPort = ontologyPort;
    }

    public List<Entity> extract(String sourceText, Scope scope, UnitId sourceUnitId) {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(ontologyPort.load());
        List<Entity> entities = new ArrayList<>();
        for (EntityMention mention : extractionPort.extractEntities(sourceText)) {
            if (!gate.validateEntityType(mention.entityType()).isAccepted()) {
                continue;
            }
            entities.add(resolveEntities.resolve(mention, scope, sourceUnitId));
        }
        return entities;
    }
}