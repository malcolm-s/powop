package org.powo.job.dwc.measurementorfact;

import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.MeasurementOrFact;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.MeasurementOrFactRepository;

/**
 * Validates and updates measurement specific fields.
 */
public final class MeasurementOrFactHandler implements OwnedRecordHandler<MeasurementOrFact> {

	private final ImportSession session;

	private final MeasurementOrFactRepository repository;

	public MeasurementOrFactHandler(ImportSession session, MeasurementOrFactRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.MeasurementOrFact;
	}

	@Override
	public MeasurementOrFact find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(MeasurementOrFact record) {
		if (record.getMeasurementType() == null) {
			throw new RequiredFieldException(record + " has no measurement type set",
					RecordType.MeasurementOrFact, session.readCount());
		}
	}

	@Override
	public void create(MeasurementOrFact record) {
	}

	@Override
	public void update(MeasurementOrFact persisted, MeasurementOrFact record) {
		persisted.setMeasurementAccuracy(record.getMeasurementAccuracy());
		persisted.setMeasurementDeterminedBy(record.getMeasurementDeterminedBy());
		persisted.setMeasurementDeterminedDate(record.getMeasurementDeterminedDate());
		persisted.setMeasurementMethod(record.getMeasurementMethod());
		persisted.setMeasurementRemarks(record.getMeasurementRemarks());
		persisted.setMeasurementType(record.getMeasurementType());
		persisted.setMeasurementUnit(record.getMeasurementUnit());
		persisted.setMeasurementValue(record.getMeasurementValue());
		persisted.setBibliographicCitation(record.getBibliographicCitation());
		persisted.setSource(record.getSource());
	}

}
