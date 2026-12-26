package org.powo.job.dwc.pipeline;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.BaseData;
import org.powo.model.NonOwned;
import org.powo.model.Taxon;

/**
 * Creates, updates and links non owned entities in a chunk.
 */
public final class NonOwnedRecordProcessor<T extends BaseData & NonOwned, R extends NonOwnedRecord>
		implements RecordProcessor<R> {

	private final ImportSession session;

	private final NonOwnedRecordHandler<T, R> handler;

	public NonOwnedRecordProcessor(ImportSession session, NonOwnedRecordHandler<T, R> handler) {
		this.session = session;
		this.handler = handler;
	}

	@Override
	public T process(R record) throws Exception {
		session.nextLineNumber();
		if (handler.filter(record)) {
			return null;
		}
		var taxon = loadTaxon(record);
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());

		@SuppressWarnings("unchecked")
		var bound = (T) session.lookup(record.getClass(), handler.lookupKey(record));
		if (bound != null) {
			bound.getTaxa().add(taxon);
			return null;
		}

		var persisted = handler.findPersisted(record);
		if (persisted == null) {
			return create(record, taxon);
		}
		session.checkAuthority(record.recordType(), persisted.getAuthority());
		if (session.isUnmodified(persisted, record.getCommonFields())) {
			if (!persisted.getTaxa().contains(taxon)) {
				bind(persisted, record);
				persisted.getTaxa().add(taxon);
			}
			return persisted;
		}
		session.copyCommonFields(persisted, record.getCommonFields());
		handler.update(persisted, record);
		persisted.getTaxa().add(taxon);
		session.validate(persisted);
		bind(persisted, record);
		return persisted;
	}

	private T create(R record, Taxon taxon) {
		var entity = handler.create(record);
		handler.linkTaxon(entity, taxon);
		session.copyCommonFields(entity, record.getCommonFields());
		session.validate(entity);
		bind(entity, record);
		entity.setAuthority(session.source());
		entity.setResource(session.resource());
		return entity;
	}

	private void bind(T entity, R record) {
		for (var key : handler.bindKeys(record)) {
			session.store(record.getClass(), key, entity);
		}
	}

	private Taxon loadTaxon(R record) {
		var identifier = record.getTaxonIdentifiers().iterator().next();
		var taxon = session.taxonNoFlush(identifier);
		if (taxon == null) {
			throw DarwinCoreProcessingException.cannotFind(identifier);
		}
		return taxon;
	}

}
