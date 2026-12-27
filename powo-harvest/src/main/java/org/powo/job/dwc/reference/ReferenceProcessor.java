package org.powo.job.dwc.reference;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Reference;

/**
 * Creates and updates references without loading their taxa. The taxon link is
 * collected as a pending pair and written after the reference is flushed.
 */
public final class ReferenceProcessor implements RecordProcessor<ReferenceRecord> {

	private final ImportSession session;

	private final ReferenceHandler handler;

	public ReferenceProcessor(ImportSession session, ReferenceHandler handler) {
		this.session = session;
		this.handler = handler;
	}

	@Override
	public Reference process(ReferenceRecord record) throws Exception {
		session.nextLineNumber();
		if (handler.filter(record)) {
			return null;
		}
		var taxonIdentifier = taxonIdentifier(record);
		if (!session.taxonExists(taxonIdentifier)) {
			throw DarwinCoreProcessingException.cannotFind(taxonIdentifier);
		}

		var bound = (Reference) session.lookup(record.getClass(), handler.lookupKey(record));
		if (bound != null) {
			session.addReferenceLink(bound.getIdentifier(), taxonIdentifier);
			return null;
		}

		var persisted = handler.findPersisted(record);
		if (persisted == null) {
			return create(record, taxonIdentifier);
		}
		session.checkAuthority(record.recordType(), persisted.getAuthority());
		if (session.isUnmodified(persisted, record.getCommonFields())) {
			bind(persisted, record);
			session.addReferenceLink(persisted.getIdentifier(), taxonIdentifier);
			return persisted;
		}
		session.copyCommonFields(persisted, record.getCommonFields());
		handler.update(persisted, record);
		session.validate(persisted);
		bind(persisted, record);
		session.addReferenceLink(persisted.getIdentifier(), taxonIdentifier);
		return persisted;
	}

	private Reference create(ReferenceRecord record, String taxonIdentifier) {
		var reference = handler.create(record);
		session.copyCommonFields(reference, record.getCommonFields());
		session.validate(reference);
		bind(reference, record);
		reference.setAuthority(session.source());
		reference.setResource(session.resource());
		session.addReferenceLink(reference.getIdentifier(), taxonIdentifier);
		return reference;
	}

	private void bind(Reference entity, ReferenceRecord record) {
		for (var key : handler.bindKeys(record)) {
			session.store(record.getClass(), key, entity);
		}
	}

	private String taxonIdentifier(ReferenceRecord record) {
		var identifiers = record.getTaxonIdentifiers();
		return identifiers.isEmpty() ? null : identifiers.iterator().next();
	}

}
