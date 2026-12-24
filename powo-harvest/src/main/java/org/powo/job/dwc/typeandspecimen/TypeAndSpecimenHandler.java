package org.powo.job.dwc.typeandspecimen;

import java.util.ArrayList;
import java.util.List;

import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.TypeAndSpecimen;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.TypeAndSpecimenRepository;

/**
 * Looks up type specimens by identifier or catalog number and updates fields.
 */
public final class TypeAndSpecimenHandler implements NonOwnedRecordHandler<TypeAndSpecimen> {

	private final TypeAndSpecimenRepository repository;

	public TypeAndSpecimenHandler(TypeAndSpecimenRepository repository) {
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.TypeAndSpecimen;
	}

	@Override
	public boolean filter(TypeAndSpecimen record) {
		return false;
	}

	@Override
	public String lookupKey(TypeAndSpecimen record) {
		if (record.getIdentifier() != null) {
			return record.getIdentifier();
		}
		return record.getCatalogNumber();
	}

	@Override
	public List<String> bindKeys(TypeAndSpecimen record) {
		var keys = new ArrayList<String>();
		if (record.getIdentifier() != null) {
			keys.add(record.getIdentifier());
		}
		if (record.getCatalogNumber() != null) {
			keys.add(record.getCatalogNumber());
		}
		return keys;
	}

	@Override
	public TypeAndSpecimen findPersisted(TypeAndSpecimen record) {
		if (record.getIdentifier() != null) {
			return repository.findByIdentifier(record.getIdentifier()).orElse(null);
		}
		if (record.getCatalogNumber() != null) {
			return repository.findByCatalogNumber(record.getCatalogNumber()).orElse(null);
		}
		return null;
	}

	@Override
	public void persist(TypeAndSpecimen record) {
	}

	@Override
	public void update(TypeAndSpecimen persisted, TypeAndSpecimen record) {
		persisted.setBibliographicCitation(record.getBibliographicCitation());
		persisted.setCatalogNumber(record.getCatalogNumber());
		persisted.setCollectionCode(record.getCollectionCode());
		persisted.setDecimalLatitude(record.getDecimalLatitude());
		persisted.setDecimalLongitude(record.getDecimalLongitude());
		persisted.setInstitutionCode(record.getInstitutionCode());
		persisted.setLocality(record.getLocality());
		persisted.setRecordedBy(record.getRecordedBy());
		persisted.setScientificName(record.getScientificName());
		persisted.setSex(record.getSex());
		persisted.setSource(record.getSource());
		persisted.setTaxonRank(record.getTaxonRank());
		persisted.setTypeDesignatedBy(record.getTypeDesignatedBy());
		persisted.setTypeDesignationType(record.getTypeDesignationType());
		persisted.setTypeStatus(record.getTypeStatus());
		persisted.setVerbatimEventDate(record.getVerbatimEventDate());
		persisted.setVerbatimLabel(record.getVerbatimLabel());
		persisted.setVerbatimLatitude(record.getVerbatimLatitude());
		persisted.setVerbatimLongitude(record.getVerbatimLongitude());
	}

}
