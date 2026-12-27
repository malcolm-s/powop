package org.powo.job.dwc.taxon;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Taxon;

/**
 * Links taxon names to parent, accepted and original name usages.
 */
public final class TaxonLinkingProcessor implements RecordProcessor<TaxonRecord> {

	private final ImportContext context;

	public TaxonLinkingProcessor(ImportContext context) {
		this.context = context;
	}

	@Override
	public Taxon process(TaxonRecord record) throws Exception {
		context.nextLineNumber();
		if (record.getIdentifier() == null || record.getIdentifier().isEmpty()) {
			throw DarwinCoreProcessingException.noIdentifier();
		}
		var persisted = context.taxon(record.getIdentifier());
		if (persisted == null) {
			throw DarwinCoreProcessingException.cannotFind(record.getIdentifier());
		}

		persisted.setParentNameUsage(linkedTaxon(record.getParentNameUsageIdentifier()));
		persisted.setAcceptedNameUsage(linkedTaxon(record.getAcceptedNameUsageIdentifier()));
		persisted.setOriginalNameUsage(linkedTaxon(record.getOriginalNameUsageIdentifier()));
		persisted.setCreated(record.getCommonFields().getCreated());
		persisted.setModified(record.getCommonFields().getModified());
		persisted.setTaxonomicStatus(record.getTaxonomicStatus());
		persisted.setAuthority(context.source());
		persisted.setClazz(record.getClazz());
		persisted.setBibliographicCitation(record.getBibliographicCitation());
		return persisted;
	}

	private Taxon linkedTaxon(String identifier) {
		if (identifier == null) {
			return null;
		}
		return context.taxon(identifier);
	}

}
