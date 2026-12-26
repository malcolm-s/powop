package org.powo.job.dwc.taxon;

import org.gbif.ecat.voc.NomenclaturalCode;
import org.gbif.ecat.voc.NomenclaturalStatus;
import org.gbif.ecat.voc.Rank;
import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.DarwinCoreRecord;
import org.powo.model.constants.RecordType;
import org.powo.model.constants.TaxonomicStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TaxonRecord implements DarwinCoreRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String bibliographicCitation;

	private String uri;

	private String source;

	private String clazz;

	private String family;

	private String genus;

	private String infraspecificEpithet;

	private String kingdom;

	private String namePublishedInString;

	private Integer namePublishedInYear;

	private NomenclaturalCode nomenclaturalCode;

	private NomenclaturalStatus nomenclaturalStatus;

	private String order;

	private String phylum;

	private String scientificName;

	private String scientificNameAuthorship;

	private String scientificNameID;

	private String specificEpithet;

	private String verbatimTaxonRank;

	private String subgenus;

	private String taxonRemarks;

	private TaxonomicStatus taxonomicStatus;

	private Rank taxonRank;

	private String subfamily;

	private String subtribe;

	private String tribe;

	private String acceptedNameUsageIdentifier;

	private String acceptedNameUsageName;

	private String originalNameUsageIdentifier;

	private String originalNameUsageName;

	private String parentNameUsageIdentifier;

	private String parentNameUsageName;

	@Override
	public RecordType recordType() {
		return RecordType.Taxon;
	}

}
