package org.powo.job.dwc.measurementorfact;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.MeasurementOrFact;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.MeasurementOrFactRepository;

/**
 * Validates and updates measurement specific fields.
 */
public final class MeasurementOrFactHandler
		implements OwnedRecordHandler<MeasurementOrFact, MeasurementOrFactRecord> {

	private final ImportSession session;

	private final MeasurementOrFactRepository repository;

	public MeasurementOrFactHandler(ImportSession session, MeasurementOrFactRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public MeasurementOrFact find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(MeasurementOrFactRecord record) {
		if (record.getMeasurementType() == null) {
			throw DarwinCoreProcessingException.requiredField(
					record.getIdentifier() + " has no measurement type set",
					RecordType.MeasurementOrFact, session.readCount());
		}
	}

	@Override
	public MeasurementOrFact create(MeasurementOrFactRecord record) {
		var measurement = new MeasurementOrFact();
		apply(measurement, record);
		return measurement;
	}

	@Override
	public void update(MeasurementOrFact persisted, MeasurementOrFactRecord record) {
		apply(persisted, record);
	}

	private void apply(MeasurementOrFact measurement, MeasurementOrFactRecord record) {
		measurement.setIdentifier(record.getIdentifier());
		measurement.setMeasurementAccuracy(record.getMeasurementAccuracy());
		measurement.setMeasurementDeterminedBy(record.getMeasurementDeterminedBy());
		measurement.setMeasurementDeterminedDate(record.getMeasurementDeterminedDate());
		measurement.setMeasurementMethod(record.getMeasurementMethod());
		measurement.setMeasurementRemarks(record.getMeasurementRemarks());
		measurement.setMeasurementType(record.getMeasurementType());
		measurement.setMeasurementUnit(record.getMeasurementUnit());
		measurement.setMeasurementValue(record.getMeasurementValue());
		measurement.setBibliographicCitation(record.getBibliographicCitation());
		measurement.setSource(record.getSource());
	}

}
