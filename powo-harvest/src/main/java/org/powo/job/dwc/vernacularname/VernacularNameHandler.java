package org.powo.job.dwc.vernacularname;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.VernacularName;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.VernacularNameRepository;

/**
 * Validates and updates vernacular name specific fields.
 */
public final class VernacularNameHandler implements OwnedRecordHandler<VernacularName, VernacularNameRecord> {

	private final ImportSession session;

	private final VernacularNameRepository repository;

	public VernacularNameHandler(ImportSession session, VernacularNameRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public VernacularName find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(VernacularNameRecord record) {
		if (record.getVernacularName() == null) {
			throw DarwinCoreProcessingException.requiredField(
					record.getIdentifier() + " has no vernacular name set",
					RecordType.VernacularName, session.readCount());
		}
	}

	@Override
	public VernacularName create(VernacularNameRecord record) {
		var vernacularName = new VernacularName();
		apply(vernacularName, record);
		return vernacularName;
	}

	@Override
	public void update(VernacularName persisted, VernacularNameRecord record) {
		apply(persisted, record);
	}

	private void apply(VernacularName vernacularName, VernacularNameRecord record) {
		vernacularName.setIdentifier(record.getIdentifier());
		vernacularName.setCountryCode(record.getCountryCode());
		vernacularName.setLanguage(record.getLanguage());
		vernacularName.setLifeStage(record.getLifeStage());
		vernacularName.setLocation(record.getLocation());
		vernacularName.setLocality(record.getLocality());
		vernacularName.setOrganismPart(record.getOrganismPart());
		vernacularName.setPlural(record.getPlural());
		vernacularName.setPreferredName(record.getPreferredName());
		vernacularName.setSex(record.getSex());
		vernacularName.setSource(record.getSource());
		vernacularName.setTaxonRemarks(record.getTaxonRemarks());
		vernacularName.setTemporal(record.getTemporal());
		vernacularName.setVernacularName(record.getVernacularName());
	}

}
