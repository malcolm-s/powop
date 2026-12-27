package org.powo.job.dwc.distribution;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Distribution;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.DistributionRepository;

/**
 * Validates and updates distribution specific fields and references.
 */
public final class DistributionHandler implements OwnedRecordHandler<Distribution, DistributionRecord> {

	private final ImportContext context;

	private final DistributionRepository repository;

	public DistributionHandler(ImportContext context, DistributionRepository repository) {
		this.context = context;
		this.repository = repository;
	}

	@Override
	public Distribution find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(DistributionRecord record) {
		if (record.getLocation() == null) {
			throw DarwinCoreProcessingException.requiredField(
					"Distribution " + record.getIdentifier() + " at line " + context.lineNumber()
							+ " has no location set",
					RecordType.Distribution, context.readCount());
		}
	}

	@Override
	public Distribution create(DistributionRecord record) {
		var distribution = new Distribution();
		apply(distribution, record);
		return distribution;
	}

	@Override
	public void update(Distribution persisted, DistributionRecord record) {
		apply(persisted, record);
	}

	private void apply(Distribution distribution, DistributionRecord record) {
		distribution.setIdentifier(record.getIdentifier());
		distribution.setEstablishmentMeans(record.getEstablishmentMeans());
		distribution.setLocality(record.getLocality());
		distribution.setLocation(record.getLocation());
		distribution.setOccurrenceRemarks(record.getOccurrenceRemarks());
		distribution.setOccurrenceStatus(record.getOccurrenceStatus());
		distribution.setThreatStatus(record.getThreatStatus());
		context.replaceReferences(distribution.getReferences(), record.getReferenceIdentifiers());
	}

}
