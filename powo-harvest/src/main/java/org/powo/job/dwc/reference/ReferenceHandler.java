package org.powo.job.dwc.reference;

import java.util.ArrayList;
import java.util.List;

import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.Reference;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.ReferenceRepository;

/**
 * Looks up references by identifier or citation and updates their fields.
 */
public final class ReferenceHandler implements NonOwnedRecordHandler<Reference> {

	private final ReferenceRepository repository;

	public ReferenceHandler(ReferenceRepository repository) {
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Reference;
	}

	@Override
	public boolean filter(Reference reference) {
		return false;
	}

	@Override
	public String lookupKey(Reference reference) {
		if (reference.getIdentifier() != null) {
			return reference.getIdentifier();
		}
		return reference.getBibliographicCitation();
	}

	@Override
	public List<String> bindKeys(Reference reference) {
		var keys = new ArrayList<String>();
		if (reference.getIdentifier() != null) {
			keys.add(reference.getIdentifier());
		}
		if (reference.getBibliographicCitation() != null) {
			keys.add(reference.getBibliographicCitation());
		}
		return keys;
	}

	@Override
	public Reference findPersisted(Reference reference) {
		if (reference.getIdentifier() != null) {
			return repository.findByIdentifierNoFlush(reference.getIdentifier()).orElse(null);
		}
		if (reference.getBibliographicCitation() != null) {
			return repository.findByBibliographicCitation(reference.getBibliographicCitation()).orElse(null);
		}
		return null;
	}

	@Override
	public void persist(Reference reference) {
	}

	@Override
	public void update(Reference persisted, Reference reference) {
		persisted.setBibliographicCitation(reference.getBibliographicCitation());
		persisted.setCreator(reference.getCreator());
		persisted.setDate(reference.getDate());
		persisted.setDescription(reference.getDescription());
		persisted.setLanguage(reference.getLanguage());
		persisted.setSource(reference.getSource());
		persisted.setSubject(reference.getSubject());
		persisted.setTaxonRemarks(reference.getTaxonRemarks());
		persisted.setTitle(reference.getTitle());
		persisted.setType(reference.getType());
		persisted.setUri(reference.getUri());
	}

}
