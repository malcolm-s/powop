package org.powo.job.dwc.identifier;

import org.powo.job.dwc.pipeline.OwnedRecordHandler;
import org.powo.model.Identifier;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.IdentifierRepository;

/**
 * Updates identifier specific fields.
 */
public final class IdentifierHandler implements OwnedRecordHandler<Identifier> {

	private final IdentifierRepository repository;

	public IdentifierHandler(IdentifierRepository repository) {
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Identifier;
	}

	@Override
	public Identifier find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Override
	public void validate(Identifier identifier) {
	}

	@Override
	public void create(Identifier identifier) {
	}

	@Override
	public void update(Identifier persisted, Identifier identifier) {
		persisted.setFormat(identifier.getFormat());
		persisted.setSubject(identifier.getSubject());
		persisted.setTitle(identifier.getTitle());
	}

}
