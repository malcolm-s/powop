package org.powo.job.dwc.taxon;

import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Taxon;

/**
 * Adds the resource organisation to the archive taxa and related taxa after the
 * file steps. The loaded taxon is managed, so the changes flush with the chunk
 * transaction and no item is returned to the writer.
 */
public final class TaxonAuthorityProcessor implements RecordProcessor<TaxonRecord> {

	private final ImportSession session;

	public TaxonAuthorityProcessor(ImportSession session) {
		this.session = session;
	}

	@Override
	public Taxon process(TaxonRecord record) throws Exception {
		session.nextLineNumber();
		if (!session.hasImportedRows()) {
			return null;
		}
		var identifier = record.getIdentifier();
		if (identifier == null || identifier.isEmpty()) {
			return null;
		}
		var taxon = session.taxon(identifier);
		if (taxon == null) {
			return null;
		}
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());
		return null;
	}

}
