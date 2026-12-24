package org.powo.job.dwc.pipeline;

import org.powo.job.dwc.exception.CannotFindRecordException;
import org.powo.model.BaseData;
import org.powo.model.NonOwned;

/**
 * Creates, updates and links non owned entities in a chunk.
 */
public final class NonOwnedRecordProcessor<T extends BaseData & NonOwned> implements RecordProcessor<T> {

	private final ImportSession session;

	private final NonOwnedRecordHandler<T> handler;

	public NonOwnedRecordProcessor(ImportSession session, NonOwnedRecordHandler<T> handler) {
		this.session = session;
		this.handler = handler;
	}

	@Override
	public T process(T record) throws Exception {
		session.nextLineNumber();
		if (handler.filter(record)) {
			return null;
		}
		var taxon = loadTaxon(record);
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());

		@SuppressWarnings("unchecked")
		var bound = (T) session.lookup(record.getClass(), handler.lookupKey(record));
		if (bound != null) {
			if (taxon != null) {
				bound.getTaxa().add(taxon);
			}
			return null;
		}

		var persisted = handler.findPersisted(record);
		if (persisted == null) {
			return create(record);
		}
		session.checkAuthority(handler.recordType(), record, persisted.getAuthority());
		if (session.isUnmodified(persisted, record)) {
			if (taxon != null && !persisted.getTaxa().contains(taxon)) {
				bind(persisted);
				persisted.getTaxa().add(taxon);
			}
			return persisted;
		}
		session.copyCommonFields(persisted, record);
		handler.update(persisted, record);
		if (taxon != null) {
			persisted.getTaxa().add(taxon);
		}
		session.validate(record);
		bind(persisted);
		return persisted;
	}

	private T create(T record) {
		handler.persist(record);
		session.validate(record);
		bind(record);
		record.setAuthority(session.source());
		record.setResource(session.resource());
		return record;
	}

	private void bind(T record) {
		for (var key : handler.bindKeys(record)) {
			session.store(record.getClass(), key, record);
		}
	}

	private org.powo.model.Taxon loadTaxon(T record) {
		var identifier = record.getTaxa().iterator().next().getIdentifier();
		var taxon = session.taxonNoFlush(identifier);
		if (taxon == null) {
			throw new CannotFindRecordException(identifier);
		}
		record.getTaxa().clear();
		record.getTaxa().add(taxon);
		return taxon;
	}

}
