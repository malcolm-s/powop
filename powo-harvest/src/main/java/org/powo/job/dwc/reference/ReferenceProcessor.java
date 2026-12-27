package org.powo.job.dwc.reference;

import java.util.ArrayList;
import java.util.List;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.persistence.repository.ReferenceRepository;

/**
 * Creates and updates references without loading their taxa. New references
 * carry a light taxon link for the chunk writer. Existing references get a
 * direct link row insert.
 */
public final class ReferenceProcessor implements RecordProcessor<ReferenceRecord> {

	private final ImportContext context;

	private final ReferenceRepository repository;

	public ReferenceProcessor(ImportContext context, ReferenceRepository repository) {
		this.context = context;
		this.repository = repository;
	}

	@Override
	public Reference process(ReferenceRecord record) throws Exception {
		context.nextLineNumber();
		var taxonIdentifier = taxonIdentifier(record);
		var taxon = context.taxon(taxonIdentifier);
		if (taxon == null) {
			throw DarwinCoreProcessingException.cannotFind(taxonIdentifier);
		}

		var bound = (Reference) context.lookup(ReferenceRecord.class, lookupKey(record));
		if (bound != null) {
			link(bound, taxon, taxonIdentifier);
			return null;
		}

		var persisted = findPersisted(record);
		if (persisted == null) {
			return create(record, taxon);
		}
		context.checkAuthority(record.recordType(), persisted.getAuthority());
		if (context.isUnmodified(persisted, record.getCommonFields())) {
			bind(persisted, record);
			link(persisted, taxon, taxonIdentifier);
			return persisted;
		}
		context.copyCommonFields(persisted, record.getCommonFields());
		apply(persisted, record);
		context.validate(persisted);
		bind(persisted, record);
		link(persisted, taxon, taxonIdentifier);
		return persisted;
	}

	private Reference create(ReferenceRecord record, Taxon taxon) {
		var reference = new Reference();
		apply(reference, record);
		context.copyCommonFields(reference, record.getCommonFields());
		context.validate(reference);
		reference.getTaxa().add(taxon);
		bind(reference, record);
		reference.setAuthority(context.source());
		reference.setResource(context.resource());
		return reference;
	}

	private void link(Reference reference, Taxon taxon, String taxonIdentifier) {
		if (reference.getId() == null) {
			reference.getTaxa().add(taxon);
			return;
		}
		if (reference.getIdentifier() != null) {
			repository.linkTaxon(reference.getIdentifier(), taxonIdentifier);
		}
	}

	private Reference findPersisted(ReferenceRecord record) {
		if (record.getIdentifier() != null) {
			return repository.findByIdentifier(record.getIdentifier()).orElse(null);
		}
		if (record.getBibliographicCitation() != null) {
			return repository.findByBibliographicCitation(record.getBibliographicCitation()).orElse(null);
		}
		return null;
	}

	private String lookupKey(ReferenceRecord record) {
		if (record.getIdentifier() != null) {
			return record.getIdentifier();
		}
		return record.getBibliographicCitation();
	}

	private List<String> bindKeys(ReferenceRecord record) {
		var keys = new ArrayList<String>();
		if (record.getIdentifier() != null) {
			keys.add(record.getIdentifier());
		}
		if (record.getBibliographicCitation() != null) {
			keys.add(record.getBibliographicCitation());
		}
		return keys;
	}

	private void bind(Reference entity, ReferenceRecord record) {
		for (var key : bindKeys(record)) {
			context.store(ReferenceRecord.class, key, entity);
		}
	}

	private void apply(Reference reference, ReferenceRecord record) {
		reference.setIdentifier(record.getIdentifier());
		reference.setBibliographicCitation(record.getBibliographicCitation());
		reference.setCreator(record.getCreator());
		reference.setDate(record.getDate());
		reference.setDescription(record.getDescription());
		reference.setLanguage(record.getLanguage());
		reference.setSource(record.getSource());
		reference.setSubject(record.getSubject());
		reference.setTaxonRemarks(record.getTaxonRemarks());
		reference.setTitle(record.getTitle());
		reference.setType(record.getType());
		reference.setUri(record.getUri());
	}

	private String taxonIdentifier(ReferenceRecord record) {
		var identifiers = record.getTaxonIdentifiers();
		return identifiers.isEmpty() ? null : identifiers.iterator().next();
	}

}
