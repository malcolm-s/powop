package org.powo.job.dwc.pipeline;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.OwnedEntity;
import org.powo.model.Taxon;

/**
 * Creates, updates and links owned entities in a chunk.
 */
public final class OwnedRecordProcessor<T extends OwnedEntity, R extends OwnedRecord> implements RecordProcessor<R> {

	private final ImportSession session;

	private final OwnedRecordHandler<T, R> handler;

	public OwnedRecordProcessor(ImportSession session, OwnedRecordHandler<T, R> handler) {
		this.session = session;
		this.handler = handler;
	}

	@Override
	public T process(R record) throws Exception {
		session.nextLineNumber();
		var taxon = loadTaxon(record);
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());

		@SuppressWarnings("unchecked")
		var bound = (T) session.lookup(record.getClass(), record.getIdentifier());
		if (bound != null) {
			return null;
		}

		handler.validate(record);
		var persisted = record.getIdentifier() == null ? null : handler.find(record.getIdentifier());
		if (persisted == null) {
			return create(record, taxon);
		}
		session.checkAuthority(record.recordType(), persisted.getAuthority());
		if (session.isUnmodified(persisted, record.getCommonFields())) {
			bind(persisted, record);
			return persisted;
		}
		persisted.setTaxon(taxon);
		session.copyCommonFields(persisted, record.getCommonFields());
		handler.update(persisted, record);
		session.validate(persisted);
		bind(persisted, record);
		return persisted;
	}

	private T create(R record, Taxon taxon) {
		var entity = handler.create(record);
		entity.setTaxon(taxon);
		session.copyCommonFields(entity, record.getCommonFields());
		session.validate(entity);
		bind(entity, record);
		entity.setAuthority(session.source());
		entity.setResource(session.resource());
		return entity;
	}

	private void bind(T entity, R record) {
		session.store(record.getClass(), entity.getIdentifier(), entity);
	}

	private Taxon loadTaxon(R record) {
		var identifier = record.getTaxonIdentifier();
		var taxon = session.taxon(identifier);
		if (taxon == null) {
			throw DarwinCoreProcessingException.cannotFind(identifier);
		}
		return taxon;
	}

}
