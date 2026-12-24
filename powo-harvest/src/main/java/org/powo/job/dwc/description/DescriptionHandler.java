package org.powo.job.dwc.description;

import org.powo.job.dwc.exception.RequiredFieldException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Description;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.DescriptionRepository;

/**
 * Validates and updates description specific fields and references.
 */
public final class DescriptionHandler implements OwnedRecordHandler<Description> {

	private final ImportSession session;

	private final DescriptionRepository repository;

	public DescriptionHandler(ImportSession session, DescriptionRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Description;
	}

	@Override
	public Description find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(Description description) {
		if (description.getTypes() == null) {
			throw new RequiredFieldException("Description " + description + " at line " + session.lineNumber()
					+ " has no Feature set", RecordType.Description, session.readCount());
		}
		if (description.getDescription() == null || description.getDescription().length() == 0) {
			throw new RequiredFieldException("Description " + description + " at line " + session.lineNumber()
					+ " has no Content set", RecordType.Description, session.readCount());
		}
	}

	@Override
	public void create(Description description) {
		session.replaceReferences(description.getReferences(), description.getReferences());
	}

	@Override
	public void update(Description persisted, Description description) {
		persisted.setAudience(description.getAudience());
		persisted.setContributor(description.getContributor());
		persisted.setCreator(description.getCreator());
		persisted.setDescription(description.getDescription());
		persisted.setLanguage(description.getLanguage());
		persisted.setSource(description.getSource());
		persisted.setTypes(description.getTypes());
		session.replaceReferences(persisted.getReferences(), description.getReferences());
	}

}
