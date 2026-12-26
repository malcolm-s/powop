package org.powo.job.dwc.reference;

import java.util.ArrayList;
import java.util.List;

import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.Reference;
import org.powo.persistence.repository.ReferenceRepository;

/**
 * Looks up references by identifier or citation and updates their fields.
 */
public final class ReferenceHandler implements NonOwnedRecordHandler<Reference, ReferenceRecord> {

	private final ReferenceRepository repository;

	public ReferenceHandler(ReferenceRepository repository) {
		this.repository = repository;
	}

	@Override
	public boolean filter(ReferenceRecord record) {
		return false;
	}

	@Override
	public String lookupKey(ReferenceRecord record) {
		if (record.getIdentifier() != null) {
			return record.getIdentifier();
		}
		return record.getBibliographicCitation();
	}

	@Override
	public List<String> bindKeys(ReferenceRecord record) {
		var keys = new ArrayList<String>();
		if (record.getIdentifier() != null) {
			keys.add(record.getIdentifier());
		}
		if (record.getBibliographicCitation() != null) {
			keys.add(record.getBibliographicCitation());
		}
		return keys;
	}

	@Override
	public Reference findPersisted(ReferenceRecord record) {
		if (record.getIdentifier() != null) {
			return repository.findByIdentifierNoFlush(record.getIdentifier()).orElse(null);
		}
		if (record.getBibliographicCitation() != null) {
			return repository.findByBibliographicCitation(record.getBibliographicCitation()).orElse(null);
		}
		return null;
	}

	@Override
	public Reference create(ReferenceRecord record) {
		var reference = new Reference();
		apply(reference, record);
		return reference;
	}

	@Override
	public void update(Reference persisted, ReferenceRecord record) {
		apply(persisted, record);
	}

	private void apply(Reference reference, ReferenceRecord record) {
		reference.setIdentifier(record.getIdentifier());
		reference.setBibliographicCitation(record.getBibliographicCitation());
		reference.setCreator(record.getCreator());
		reference.setDate(record.getDate());
		reference.setDescription(record.getDescription());
		reference.setLanguage(record.getLanguage());
		reference.setSource(record.getSource());
		reference.setSubject(record.getSubject());
		reference.setTaxonRemarks(record.getTaxonRemarks());
		reference.setTitle(record.getTitle());
		reference.setType(record.getType());
		reference.setUri(record.getUri());
	}

}
