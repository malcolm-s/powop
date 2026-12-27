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

	private final ImportContext context;

	private final NonOwnedRecordHandler<T, R> handler;

	public NonOwnedRecordProcessor(ImportContext context, NonOwnedRecordHandler<T, R> handler) {
		this.context = context;
		this.handler = handler;
	}

	@Override
	public T process(R record) throws Exception {
		context.nextLineNumber();
		if (handler.filter(record)) {
			return null;
		}
		var taxon = loadTaxon(record);

		@SuppressWarnings("unchecked")
		var bound = (T) context.lookup(record.getClass(), handler.lookupKey(record));
		if (bound != null) {
			bound.getTaxa().add(taxon);
			return null;
		}

		var persisted = handler.findPersisted(record);
		if (persisted == null) {
			return create(record, taxon);
		}
		context.checkAuthority(record.recordType(), persisted.getAuthority());
		if (context.isUnmodified(persisted, record.getCommonFields())) {
			if (!persisted.getTaxa().contains(taxon)) {
				bind(persisted, record);
				persisted.getTaxa().add(taxon);
			}
			return persisted;
		}
		context.copyCommonFields(persisted, record.getCommonFields());
		handler.update(persisted, record);
		persisted.getTaxa().add(taxon);
		context.validate(persisted);
		bind(persisted, record);
		return persisted;
	}

	private T create(R record, Taxon taxon) {
		var entity = handler.create(record);
		handler.linkTaxon(entity, taxon);
		context.copyCommonFields(entity, record.getCommonFields());
		context.validate(entity);
		bind(entity, record);
		entity.setAuthority(context.source());
		entity.setResource(context.resource());
		return entity;
	}

	private void bind(T entity, R record) {
		for (var key : handler.bindKeys(record)) {
			context.store(record.getClass(), key, entity);
		}
	}

	private Taxon loadTaxon(R record) {
		var identifier = record.getTaxonIdentifiers().iterator().next();
		var taxon = context.taxon(identifier);
		if (taxon == null) {
			throw DarwinCoreProcessingException.cannotFind(identifier);
		}
		return taxon;
	}

}
