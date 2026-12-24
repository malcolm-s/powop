package org.powo.job.dwc.taxon;

import org.powo.job.dwc.exception.NoIdentifierException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Taxon;
import org.powo.model.constants.RecordType;

/**
 * Creates new taxa and updates existing taxa from the core file.
 */
public final class TaxonProcessor implements RecordProcessor<Taxon> {

	private final ImportSession session;

	public TaxonProcessor(ImportSession session) {
		this.session = session;
	}

	@Override
	public Taxon process(Taxon taxon) throws Exception {
		session.nextLineNumber();
		if (taxon.getIdentifier() == null) {
			throw new NoIdentifierException(taxon);
		}

		var persisted = session.taxon(taxon.getIdentifier());
		if (persisted == null) {
			return create(taxon);
		}

		session.checkAuthority(RecordType.Taxon, taxon, persisted.getAuthority());
		persisted.addAuthorityToTaxonAndRelatedTaxa(session.source());
		if (!session.isUnmodified(persisted, taxon)) {
			session.copyCommonFields(persisted, taxon);
			copyTaxonFields(persisted, taxon);
			session.validate(taxon);
		}
		return persisted;
	}

	private Taxon create(Taxon taxon) {
		session.validate(taxon);
		taxon.setAuthority(session.source());
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());
		taxon.setResource(session.resource());
		taxon.setParentNameUsage(null);
		taxon.setAcceptedNameUsage(null);
		taxon.setOriginalNameUsage(null);
		return taxon;
	}

	private void copyTaxonFields(Taxon persisted, Taxon taxon) {
		persisted.setBibliographicCitation(taxon.getBibliographicCitation());
		persisted.setClazz(taxon.getClazz());
		persisted.setFamily(taxon.getFamily());
		persisted.setGenus(taxon.getGenus());
		persisted.setInfraspecificEpithet(taxon.getInfraspecificEpithet());
		persisted.setKingdom(taxon.getKingdom());
		persisted.setNamePublishedInString(taxon.getNamePublishedInString());
		persisted.setNamePublishedInYear(taxon.getNamePublishedInYear());
		persisted.setNomenclaturalCode(taxon.getNomenclaturalCode());
		persisted.setNomenclaturalStatus(taxon.getNomenclaturalStatus());
		persisted.setOrder(taxon.getOrder());
		persisted.setPhylum(taxon.getPhylum());
		persisted.setScientificName(taxon.getScientificName());
		persisted.setScientificNameAuthorship(taxon.getScientificNameAuthorship());
		persisted.setScientificNameID(taxon.getScientificNameID());
		persisted.setSource(taxon.getSource());
		persisted.setSpecificEpithet(taxon.getSpecificEpithet());
		persisted.setSubfamily(taxon.getSubfamily());
		persisted.setSubgenus(taxon.getSubgenus());
		persisted.setSubtribe(taxon.getSubtribe());
		persisted.setTaxonomicStatus(taxon.getTaxonomicStatus());
		persisted.setTaxonRemarks(taxon.getTaxonRemarks());
		persisted.setTribe(taxon.getTribe());
		persisted.setTaxonRank(taxon.getTaxonRank());
		persisted.setUri(taxon.getUri());
	}

}
