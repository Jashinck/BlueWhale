package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;
import org.skylark.bluewhale.domain.knowledge.KnowledgeValidationGate;
import org.skylark.bluewhale.domain.knowledge.RelationFact;
import org.skylark.bluewhale.domain.knowledge.RelationMention;
import org.skylark.bluewhale.domain.port.ClockPort;
import org.skylark.bluewhale.domain.port.EntityRepository;
import org.skylark.bluewhale.domain.port.OntologyPort;
import org.skylark.bluewhale.domain.port.RelationExtractionPort;
import org.skylark.bluewhale.domain.port.RelationFactRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ExtractRelationsUseCase {

    private final RelationExtractionPort extractionPort;
    private final EntityRepository entityRepository;
    private final RelationFactRepository relationFactRepository;
    private final OntologyPort ontologyPort;
    private final ClockPort clock;

    public ExtractRelationsUseCase(RelationExtractionPort extractionPort, EntityRepository entityRepository,
                                   RelationFactRepository relationFactRepository, OntologyPort ontologyPort,
                                   ClockPort clock) {
        this.extractionPort = extractionPort;
        this.entityRepository = entityRepository;
        this.relationFactRepository = relationFactRepository;
        this.ontologyPort = ontologyPort;
        this.clock = clock;
    }

    public List<RelationFact> extract(String sourceText, Scope scope, UnitId sourceUnitId) {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(ontologyPort.load());
        List<Entity> entities = entityRepository.findByScope(scope);
        List<RelationFact> facts = new ArrayList<>();
        for (RelationMention mention : extractionPort.extractRelations(sourceText)) {
            Entity from = findByName(entities, mention.fromName());
            Entity to = findByName(entities, mention.toName());
            if (from == null || to == null) {
                continue;
            }
            if (!gate.validateRelation(mention.relationType(), from.entityType(), to.entityType()).isAccepted()) {
                continue;
            }
            RelationFact fact = new RelationFact(UnitId.generate(), from.id(), to.id(),
                    mention.relationType(), clock.now(), null, mention.evidenceSpan(), sourceUnitId);
            relationFactRepository.save(fact);
            facts.add(fact);
        }
        return facts;
    }

    private static Entity findByName(List<Entity> entities, String name) {
        return entities.stream().filter(entity -> entity.matchesAlias(name)).findFirst().orElse(null);
    }
}