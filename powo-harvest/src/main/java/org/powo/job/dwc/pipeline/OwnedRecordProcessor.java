package org.powo.job.dwc.pipeline;

import org.powo.job.dwc.exception.CannotFindRecordException;
import org.powo.model.OwnedEntity;

/**
 * Creates, updates and links owned entities in a chunk.
 */
public final class OwnedRecordProcessor<T extends OwnedEntity> implements RecordProcessor<T> {

	private final ImportSession session;

	private final OwnedRecordHandler<T> handler;

	public OwnedRecordProcessor(ImportSession session, OwnedRecordHandler<T> handler) {
		this.session = session;
		this.handler = handler;
	}

	@Override
	public T process(T record) throws Exception {
		session.nextLineNumber();
		var taxon = loadTaxon(record);
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());

		@SuppressWarnings("unchecked")
		var bound = (T) session.lookup(record.getClass(), record.getIdentifier());
		if (bound != null) {
			return null;
		}

		handler.validate(record);
		T persisted = record.getIdentifier() == null ? null : handler.find(record.getIdentifier());
		if (persisted == null) {
			return create(record);
		}
		session.checkAuthority(handler.recordType(), record, persisted.getAuthority());
		if (session.isUnmodified(persisted, record)) {
			bind(persisted);
			return persisted;
		}
		persisted.setTaxon(record.getTaxon());
		session.copyCommonFields(persisted, record);
		handler.update(persisted, record);
		session.validate(record);
		bind(persisted);
		return persisted;
	}

	private T create(T record) {
		handler.create(record);
		session.validate(record);
		bind(record);
		record.setAuthority(session.source());
		record.setResource(session.resource());
		return record;
	}

	private void bind(T record) {
		session.store(record.getClass(), record.getIdentifier(), record);
	}

	private org.powo.model.Taxon loadTaxon(T record) {
		var identifier = record.getTaxon().getIdentifier();
		var taxon = session.taxon(identifier);
		if (taxon == null) {
			throw new CannotFindRecordException(identifier);
		}
		record.setTaxon(taxon);
		return taxon;
	}

}
