package org.powo.job.dwc.identification;

import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Identification;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.IdentificationRepository;

/**
 * Updates identification specific fields.
 */
public final class IdentificationHandler implements OwnedRecordHandler<Identification> {

	private final IdentificationRepository repository;

	public IdentificationHandler(IdentificationRepository repository) {
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Identification;
	}

	@Override
	public Identification find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(Identification identification) {
	}

	@Override
	public void create(Identification identification) {
	}

	@Override
	public void update(Identification persisted, Identification identification) {
		persisted.setDateIdentified(identification.getDateIdentified());
		persisted.setIdentificationQualifier(identification.getIdentificationQualifier());
		persisted.setIdentificationReferences(identification.getIdentificationReferences());
		persisted.setIdentificationRemarks(identification.getIdentificationRemarks());
		persisted.setIdentificationVerificationStatus(identification.getIdentificationVerificationStatus());
		persisted.setIdentifiedBy(identification.getIdentifiedBy());
		persisted.setTypeStatus(identification.getTypeStatus());
	}

}
