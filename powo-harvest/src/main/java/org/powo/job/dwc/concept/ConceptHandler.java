package org.powo.job.dwc.concept;

import java.util.Collections;
import java.util.List;

import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.Concept;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.ConceptRepository;

/**
 * Resolves concept references and images and updates specific fields.
 */
public final class ConceptHandler implements NonOwnedRecordHandler<Concept> {

	private final ImportSession session;

	private final ConceptRepository repository;

	public ConceptHandler(ImportSession session, ConceptRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Concept;
	}

	@Override
	public boolean filter(Concept concept) {
		return false;
	}

	@Override
	public String lookupKey(Concept concept) {
		return concept.getIdentifier();
	}

	@Override
	public List<String> bindKeys(Concept concept) {
		return Collections.singletonList(concept.getIdentifier());
	}

	@Override
	public Concept findPersisted(Concept concept) {
		if (concept.getIdentifier() == null) {
			return null;
		}
		return repository.findByIdentifier(concept.getIdentifier()).orElse(null);
	}

	@Override
	public void persist(Concept concept) {
		if (concept.getSource() != null) {
			var identifier = concept.getSource().getIdentifier();
			concept.setSource(session.resolveReference(identifier));
		}
		if (concept.getPrefSymbol() != null) {
			var identifier = concept.getPrefSymbol().getIdentifier();
			concept.setPrefSymbol(session.resolveImage(identifier));
		}
	}

	@Override
	public void update(Concept persisted, Concept concept) {
		persisted.setCreator(concept.getCreator());
		persisted.setAltLabel(concept.getAltLabel());
		persisted.setPrefLabel(concept.getPrefLabel());
		persisted.setDefinition(concept.getDefinition());
		persisted.setSource(concept.getSource() == null ? null
				: session.resolveReference(concept.getSource().getIdentifier()));
		persisted.setPrefSymbol(concept.getPrefSymbol() == null ? null
				: session.resolveImage(concept.getPrefSymbol().getIdentifier()));
	}

}
