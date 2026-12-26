package org.powo.job.dwc.typeandspecimen;

import java.util.ArrayList;
import java.util.List;

import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.TypeAndSpecimen;
import org.powo.persistence.repository.TypeAndSpecimenRepository;

/**
 * Looks up type specimens by identifier or catalog number and updates fields.
 */
public final class TypeAndSpecimenHandler
		implements NonOwnedRecordHandler<TypeAndSpecimen, TypeAndSpecimenRecord> {

	private final TypeAndSpecimenRepository repository;

	public TypeAndSpecimenHandler(TypeAndSpecimenRepository repository) {
		this.repository = repository;
	}

	@Override
	public boolean filter(TypeAndSpecimenRecord record) {
		return false;
	}

	@Override
	public String lookupKey(TypeAndSpecimenRecord record) {
		if (record.getIdentifier() != null) {
			return record.getIdentifier();
		}
		return record.getCatalogNumber();
	}

	@Override
	public List<String> bindKeys(TypeAndSpecimenRecord record) {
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
	public TypeAndSpecimen findPersisted(TypeAndSpecimenRecord record) {
		if (record.getIdentifier() != null) {
			return repository.findByIdentifier(record.getIdentifier()).orElse(null);
		}
		if (record.getCatalogNumber() != null) {
			return repository.findByCatalogNumber(record.getCatalogNumber()).orElse(null);
		}
		return null;
	}

	@Override
	public TypeAndSpecimen create(TypeAndSpecimenRecord record) {
		var typeAndSpecimen = new TypeAndSpecimen();
		apply(typeAndSpecimen, record);
		return typeAndSpecimen;
	}

	@Override
	public void update(TypeAndSpecimen persisted, TypeAndSpecimenRecord record) {
		apply(persisted, record);
	}

	private void apply(TypeAndSpecimen typeAndSpecimen, TypeAndSpecimenRecord record) {
		typeAndSpecimen.setIdentifier(record.getIdentifier());
		typeAndSpecimen.setBibliographicCitation(record.getBibliographicCitation());
		typeAndSpecimen.setCatalogNumber(record.getCatalogNumber());
		typeAndSpecimen.setCollectionCode(record.getCollectionCode());
		typeAndSpecimen.setDecimalLatitude(record.getDecimalLatitude());
		typeAndSpecimen.setDecimalLongitude(record.getDecimalLongitude());
		typeAndSpecimen.setInstitutionCode(record.getInstitutionCode());
		typeAndSpecimen.setLocality(record.getLocality());
		typeAndSpecimen.setRecordedBy(record.getRecordedBy());
		typeAndSpecimen.setScientificName(record.getScientificName());
		typeAndSpecimen.setSex(record.getSex());
		typeAndSpecimen.setSource(record.getSource());
		typeAndSpecimen.setTaxonRank(record.getTaxonRank());
		typeAndSpecimen.setTypeDesignatedBy(record.getTypeDesignatedBy());
		typeAndSpecimen.setTypeDesignationType(record.getTypeDesignationType());
		typeAndSpecimen.setTypeStatus(record.getTypeStatus());
		typeAndSpecimen.setVerbatimEventDate(record.getVerbatimEventDate());
		typeAndSpecimen.setVerbatimLabel(record.getVerbatimLabel());
		typeAndSpecimen.setVerbatimLatitude(record.getVerbatimLatitude());
		typeAndSpecimen.setVerbatimLongitude(record.getVerbatimLongitude());
	}

}
