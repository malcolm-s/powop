package org.powo.job.dwc.description;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Description;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.DescriptionRepository;

/**
 * Validates and updates description specific fields and references.
 */
public final class DescriptionHandler implements OwnedRecordHandler<Description, DescriptionRecord> {

	private final ImportContext context;

	private final DescriptionRepository repository;

	public DescriptionHandler(ImportContext context, DescriptionRepository repository) {
		this.context = context;
		this.repository = repository;
	}

	@Override
	public Description find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(DescriptionRecord record) {
		if (record.getTypes() == null) {
			throw DarwinCoreProcessingException.requiredField(
					"Description " + record.getIdentifier() + " at line " + context.lineNumber()
							+ " has no Feature set",
					RecordType.Description, context.readCount());
		}
		if (record.getDescription() == null || record.getDescription().length() == 0) {
			throw DarwinCoreProcessingException.requiredField(
					"Description " + record.getIdentifier() + " at line " + context.lineNumber()
							+ " has no Content set",
					RecordType.Description, context.readCount());
		}
	}

	@Override
	public Description create(DescriptionRecord record) {
		var description = new Description();
		apply(description, record);
		return description;
	}

	@Override
	public void update(Description persisted, DescriptionRecord record) {
		apply(persisted, record);
	}

	private void apply(Description description, DescriptionRecord record) {
		description.setIdentifier(record.getIdentifier());
		description.setAudience(record.getAudience());
		description.setContributor(record.getContributor());
		description.setCreator(record.getCreator());
		description.setDescription(record.getDescription());
		description.setLanguage(record.getLanguage());
		description.setSource(record.getSource());
		description.setTypes(record.getTypes());
		context.replaceReferences(description.getReferences(), record.getReferenceIdentifiers());
	}

}
