package org.powo.job.dwc.pipeline;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.model.OwnedEntity;
import org.powo.model.Taxon;

/**
 * Creates, updates and links owned entities in a chunk.
 */
public final class OwnedRecordProcessor<T extends OwnedEntity, R extends OwnedRecord> implements RecordProcessor<R> {

	private final ImportContext context;

	private final OwnedRecordHandler<T, R> handler;

	public OwnedRecordProcessor(ImportContext context, OwnedRecordHandler<T, R> handler) {
		this.context = context;
		this.handler = handler;
	}

	@Override
	public T process(R record) throws Exception {
		context.nextLineNumber();
		var taxon = loadTaxon(record);

		@SuppressWarnings("unchecked")
		var bound = (T) context.lookup(record.getClass(), record.getIdentifier());
		if (bound != null) {
			return null;
		}

		handler.validate(record);
		var persisted = record.getIdentifier() == null ? null : handler.find(record.getIdentifier());
		if (persisted == null) {
			return create(record, taxon);
		}
		context.checkAuthority(record.recordType(), persisted.getAuthority());
		if (context.isUnmodified(persisted, record.getCommonFields())) {
			bind(persisted, record);
			return persisted;
		}
		persisted.setTaxon(taxon);
		context.copyCommonFields(persisted, record.getCommonFields());
		handler.update(persisted, record);
		context.validate(persisted);
		bind(persisted, record);
		return persisted;
	}

	private T create(R record, Taxon taxon) {
		var entity = handler.create(record);
		entity.setTaxon(taxon);
		context.copyCommonFields(entity, record.getCommonFields());
		context.validate(entity);
		bind(entity, record);
		entity.setAuthority(context.source());
		entity.setResource(context.resource());
		return entity;
	}

	private void bind(T entity, R record) {
		context.store(record.getClass(), entity.getIdentifier(), entity);
	}

	private Taxon loadTaxon(R record) {
		var identifier = record.getTaxonIdentifier();
		var taxon = context.taxon(identifier);
		if (taxon == null) {
			throw DarwinCoreProcessingException.cannotFind(identifier);
		}
		return taxon;
	}

}
