package org.powo.job.dwc.taxon;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.RecordProcessor;
import org.powo.model.Taxon;

/**
 * Creates new taxa and updates existing taxa from the core file.
 */
public final class TaxonProcessor implements RecordProcessor<TaxonRecord> {

	private final ImportSession session;

	public TaxonProcessor(ImportSession session) {
		this.session = session;
	}

	@Override
	public Taxon process(TaxonRecord record) throws Exception {
		session.nextLineNumber();
		if (record.getIdentifier() == null) {
			throw DarwinCoreProcessingException.noIdentifier();
		}

		var persisted = session.taxon(record.getIdentifier());
		if (persisted == null) {
			return create(record);
		}

		session.checkAuthority(record.recordType(), persisted.getAuthority());
		persisted.addAuthorityToTaxonAndRelatedTaxa(session.source());
		if (!session.isUnmodified(persisted, record.getCommonFields())) {
			session.copyCommonFields(persisted, record.getCommonFields());
			copyTaxonFields(persisted, record);
			session.validate(persisted);
		}
		return persisted;
	}

	private Taxon create(TaxonRecord record) {
		var taxon = new Taxon();
		copyTaxonFields(taxon, record);
		session.copyCommonFields(taxon, record.getCommonFields());
		session.validate(taxon);
		taxon.setAuthority(session.source());
		taxon.addAuthorityToTaxonAndRelatedTaxa(session.source());
		taxon.setResource(session.resource());
		return taxon;
	}

	private void copyTaxonFields(Taxon taxon, TaxonRecord record) {
		taxon.setIdentifier(record.getIdentifier());
		taxon.setBibliographicCitation(record.getBibliographicCitation());
		taxon.setClazz(record.getClazz());
		taxon.setFamily(record.getFamily());
		taxon.setGenus(record.getGenus());
		taxon.setInfraspecificEpithet(record.getInfraspecificEpithet());
		taxon.setKingdom(record.getKingdom());
		taxon.setNamePublishedInString(record.getNamePublishedInString());
		taxon.setNamePublishedInYear(record.getNamePublishedInYear());
		taxon.setNomenclaturalCode(record.getNomenclaturalCode());
		taxon.setNomenclaturalStatus(record.getNomenclaturalStatus());
		taxon.setOrder(record.getOrder());
		taxon.setPhylum(record.getPhylum());
		taxon.setScientificName(record.getScientificName());
		taxon.setScientificNameAuthorship(record.getScientificNameAuthorship());
		taxon.setScientificNameID(record.getScientificNameID());
		taxon.setSource(record.getSource());
		taxon.setSpecificEpithet(record.getSpecificEpithet());
		taxon.setSubfamily(record.getSubfamily());
		taxon.setSubgenus(record.getSubgenus());
		taxon.setSubtribe(record.getSubtribe());
		taxon.setTaxonomicStatus(record.getTaxonomicStatus());
		taxon.setTaxonRemarks(record.getTaxonRemarks());
		taxon.setTribe(record.getTribe());
		taxon.setTaxonRank(record.getTaxonRank());
		taxon.setUri(record.getUri());
	}

}
