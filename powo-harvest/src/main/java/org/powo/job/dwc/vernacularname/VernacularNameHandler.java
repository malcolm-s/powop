package org.powo.job.dwc.vernacularname;

import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.VernacularName;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.VernacularNameRepository;

/**
 * Validates and updates vernacular name specific fields.
 */
public final class VernacularNameHandler implements OwnedRecordHandler<VernacularName> {

	private final ImportSession session;

	private final VernacularNameRepository repository;

	public VernacularNameHandler(ImportSession session, VernacularNameRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.VernacularName;
	}

	@Override
	public VernacularName find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(VernacularName record) {
		if (record.getVernacularName() == null) {
			throw new RequiredFieldException(record + " has no vernacular name set",
					RecordType.VernacularName, session.readCount());
		}
	}

	@Override
	public void create(VernacularName record) {
	}

	@Override
	public void update(VernacularName persisted, VernacularName record) {
		persisted.setCountryCode(record.getCountryCode());
		persisted.setLanguage(record.getLanguage());
		persisted.setLifeStage(record.getLifeStage());
		persisted.setLocation(record.getLocation());
		persisted.setOrganismPart(record.getOrganismPart());
		persisted.setPlural(record.getPlural());
		persisted.setPreferredName(record.getPreferredName());
		persisted.setSex(record.getSex());
		persisted.setSource(record.getSource());
		persisted.setTaxonRemarks(record.getTaxonRemarks());
		persisted.setTemporal(record.getTemporal());
		persisted.setVernacularName(record.getVernacularName());
	}

}
