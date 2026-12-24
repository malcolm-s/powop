package org.powo.job.dwc.taxon;

import org.powo.job.dwc.exception.CannotFindRecordException;
import org.powo.job.dwc.exception.NoIdentifierException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Taxon;

/**
 * Links taxon names to parent, accepted and original name usages.
 */
public final class TaxonLinkingProcessor implements RecordProcessor<Taxon> {

	private final ImportSession session;

	public TaxonLinkingProcessor(ImportSession session) {
		this.session = session;
	}

	@Override
	public Taxon process(Taxon taxon) throws Exception {
		session.nextLineNumber();
		if (taxon.getIdentifier() == null || taxon.getIdentifier().isEmpty()) {
			throw new NoIdentifierException(taxon);
		}
		var persistedTaxon = session.taxonNoFlush(taxon.getIdentifier());
		if (persistedTaxon == null) {
			throw new CannotFindRecordException(taxon.getIdentifier());
		}

		linkRecords(taxon, persistedTaxon);
		persistedTaxon.setCreated(taxon.getCreated());
		persistedTaxon.setModified(taxon.getModified());
		persistedTaxon.setTaxonomicStatus(taxon.getTaxonomicStatus());
		persistedTaxon.setAuthority(session.source());
		persistedTaxon.addAuthorityToTaxonAndRelatedTaxa(session.source());
		persistedTaxon.setClazz(taxon.getClazz());
		persistedTaxon.setBibliographicCitation(taxon.getBibliographicCitation());
		return persistedTaxon;
	}

	private void linkRecords(Taxon taxon, Taxon persistedTaxon) {
		persistedTaxon.setParentNameUsage(linkedTaxon(taxon.getParentNameUsage()));
		persistedTaxon.setAcceptedNameUsage(linkedTaxon(taxon.getAcceptedNameUsage()));
		persistedTaxon.setOriginalNameUsage(linkedTaxon(taxon.getOriginalNameUsage()));
	}

	private Taxon linkedTaxon(Taxon referenced) {
		if (referenced == null) {
			return null;
		}
		return session.taxonNoFlush(referenced.getIdentifier());
	}

}
