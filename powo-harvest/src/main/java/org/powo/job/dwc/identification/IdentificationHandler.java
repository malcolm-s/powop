package org.powo.job.dwc.identification;

import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Identification;
import org.powo.persistence.repository.IdentificationRepository;

/**
 * Updates identification specific fields.
 */
public final class IdentificationHandler implements OwnedRecordHandler<Identification, IdentificationRecord> {

	private final IdentificationRepository repository;

	public IdentificationHandler(IdentificationRepository repository) {
		this.repository = repository;
	}

	@Override
	public Identification find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(IdentificationRecord record) {
	}

	@Override
	public Identification create(IdentificationRecord record) {
		var identification = new Identification();
		apply(identification, record);
		return identification;
	}

	@Override
	public void update(Identification persisted, IdentificationRecord record) {
		apply(persisted, record);
	}

	private void apply(Identification identification, IdentificationRecord record) {
		identification.setIdentifier(record.getIdentifier());
		identification.setDateIdentified(record.getDateIdentified());
		identification.setIdentificationQualifier(record.getIdentificationQualifier());
		identification.setIdentificationReferences(record.getIdentificationReferences());
		identification.setIdentificationRemarks(record.getIdentificationRemarks());
		identification.setIdentificationVerificationStatus(record.getIdentificationVerificationStatus());
		identification.setIdentifiedBy(record.getIdentifiedBy());
		identification.setTypeStatus(record.getTypeStatus());
	}

}
