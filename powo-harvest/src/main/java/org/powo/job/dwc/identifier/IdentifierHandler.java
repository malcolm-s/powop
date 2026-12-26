package org.powo.job.dwc.identifier;

import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Identifier;
import org.powo.persistence.repository.IdentifierRepository;

/**
 * Updates identifier specific fields.
 */
public final class IdentifierHandler implements OwnedRecordHandler<Identifier, IdentifierRecord> {

	private final IdentifierRepository repository;

	public IdentifierHandler(IdentifierRepository repository) {
		this.repository = repository;
	}

	@Override
	public Identifier find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(IdentifierRecord record) {
	}

	@Override
	public Identifier create(IdentifierRecord record) {
		var identifier = new Identifier();
		apply(identifier, record);
		return identifier;
	}

	@Override
	public void update(Identifier persisted, IdentifierRecord record) {
		apply(persisted, record);
	}

	private void apply(Identifier identifier, IdentifierRecord record) {
		identifier.setIdentifier(record.getIdentifier());
		identifier.setFormat(record.getFormat());
		identifier.setSubject(record.getSubject());
		identifier.setTitle(record.getTitle());
	}

}
