package org.powo.job.dwc.distribution;

import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Distribution;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.DistributionRepository;

/**
 * Validates and updates distribution specific fields and references.
 */
public final class DistributionHandler implements OwnedRecordHandler<Distribution> {

	private final ImportSession session;

	private final DistributionRepository repository;

	public DistributionHandler(ImportSession session, DistributionRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Distribution;
	}

	@Override
	public Distribution find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(Distribution distribution) {
		if (distribution.getLocation() == null) {
			throw new RequiredFieldException("Distribution " + distribution + " at line " + session.lineNumber()
					+ " has no location set", RecordType.Distribution, session.readCount());
		}
	}

	@Override
	public void create(Distribution distribution) {
		session.replaceReferences(distribution.getReferences(), distribution.getReferences());
	}

	@Override
	public void update(Distribution persisted, Distribution distribution) {
		persisted.setEstablishmentMeans(distribution.getEstablishmentMeans());
		persisted.setLocality(distribution.getLocality());
		persisted.setLocation(distribution.getLocation());
		persisted.setOccurrenceRemarks(distribution.getOccurrenceRemarks());
		persisted.setOccurrenceStatus(distribution.getOccurrenceStatus());
		persisted.setThreatStatus(distribution.getThreatStatus());
		session.replaceReferences(persisted.getReferences(), distribution.getReferences());
	}

}
