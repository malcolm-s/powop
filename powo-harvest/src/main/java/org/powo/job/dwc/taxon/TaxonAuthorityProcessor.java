package org.powo.job.dwc.taxon;

import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Taxon;

/**
 * Adds the resource organisation to the archive taxa and related taxa after the
 * file steps. The loaded taxon is managed, so the changes flush with the chunk
 * transaction and no item is returned to the writer.
 */
public final class TaxonAuthorityProcessor implements RecordProcessor<TaxonRecord> {

	private final ImportContext context;

	public TaxonAuthorityProcessor(ImportContext context) {
		this.context = context;
	}

	@Override
	public Taxon process(TaxonRecord record) throws Exception {
		context.nextLineNumber();
		if (!context.hasImportedRows()) {
			return null;
		}
		var identifier = record.getIdentifier();
		if (identifier == null || identifier.isEmpty()) {
			return null;
		}
		var taxon = context.taxon(identifier);
		if (taxon == null) {
			return null;
		}
		taxon.addAuthorityToTaxonAndRelatedTaxa(context.source());
		return null;
	}

}
