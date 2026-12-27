package org.powo.job.dwc.concept;

import java.util.Collections;
import java.util.List;

import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.Concept;
import org.powo.persistence.repository.ConceptRepository;

/**
 * Resolves concept references and images and updates specific fields.
 */
public final class ConceptHandler implements NonOwnedRecordHandler<Concept, ConceptRecord> {

	private final ImportContext context;

	private final ConceptRepository repository;

	public ConceptHandler(ImportContext context, ConceptRepository repository) {
		this.context = context;
		this.repository = repository;
	}

	@Override
	public boolean filter(ConceptRecord record) {
		return false;
	}

	@Override
	public String lookupKey(ConceptRecord record) {
		return record.getIdentifier();
	}

	@Override
	public List<String> bindKeys(ConceptRecord record) {
		return Collections.singletonList(record.getIdentifier());
	}

	@Override
	public Concept findPersisted(ConceptRecord record) {
		if (record.getIdentifier() == null) {
			return null;
		}
		return repository.findByIdentifier(record.getIdentifier()).orElse(null);
	}

	@Override
	public Concept create(ConceptRecord record) {
		var concept = new Concept();
		apply(concept, record);
		return concept;
	}

	@Override
	public void update(Concept persisted, ConceptRecord record) {
		apply(persisted, record);
	}

	private void apply(Concept concept, ConceptRecord record) {
		concept.setIdentifier(record.getIdentifier());
		concept.setCreator(record.getCreator());
		concept.setAltLabel(record.getAltLabel());
		concept.setPrefLabel(record.getPrefLabel());
		concept.setDefinition(record.getDefinition());
		concept.setSource(record.getSourceIdentifier() == null ? null
				: context.resolveReference(record.getSourceIdentifier()));
		concept.setPrefSymbol(record.getPrefSymbolIdentifier() == null ? null
				: context.resolveImage(record.getPrefSymbolIdentifier()));
	}

}
