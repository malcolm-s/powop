package org.powo.job.dwc.taxon;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.ecat.voc.NomenclaturalCode;
import org.gbif.ecat.voc.NomenclaturalStatus;
import org.gbif.ecat.voc.Rank;
import org.powo.api.job.EmonocotTerm;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.constants.TaxonomicStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionException;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class TaxonMapper implements RecordMapping<TaxonRecord> {

	private final Logger logger = LoggerFactory.getLogger(TaxonMapper.class);

	private final ConversionService conversionService;

	public TaxonMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public TaxonRecord newRecord() {
		return new TaxonRecord();
	}

	@Override
	public void mapField(final TaxonRecord object, final String fieldName, final String value)
			throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
		if (term instanceof DwcTerm dwcTerm) {
			mapDwcTerm(object, dwcTerm, value);
		}
		if (term instanceof EmonocotTerm emonocotTerm) {
			mapEmonocotTerm(object, emonocotTerm, value);
		}
	}

	private void mapDcTerm(TaxonRecord object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case bibliographicCitation:
			object.setBibliographicCitation(value);
			break;
		case references:
			object.setUri(value);
			break;
		case source:
			object.setSource(value);
			break;
		default:
			break;
		}
	}

	private void mapDwcTerm(TaxonRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case class_:
			object.setClazz(value);
			break;
		case family:
			object.setFamily(value);
			break;
		case genus:
			object.setGenus(value);
			break;
		case infraspecificEpithet:
			object.setInfraspecificEpithet(value);
			break;
		case kingdom:
			object.setKingdom(value);
			break;
		case namePublishedIn:
			object.setNamePublishedInString(value);
			break;
		case namePublishedInYear:
			object.setNamePublishedInYear(conversionService.convert(value, Integer.class));
			break;
		case nomenclaturalCode:
			object.setNomenclaturalCode(conversionService.convert(value, NomenclaturalCode.class));
			break;
		default:
			mapDwcTermRemaining(object, dwcTerm, value);
		}
	}

	private void mapDwcTermRemaining(TaxonRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case nomenclaturalStatus:
			object.setNomenclaturalStatus(conversionService.convert(value, NomenclaturalStatus.class));
			break;
		case order:
			object.setOrder(value);
			break;
		case phylum:
			object.setPhylum(value);
			break;
		case scientificName:
			object.setScientificName(value);
			break;
		case scientificNameAuthorship:
			object.setScientificNameAuthorship(value);
			break;
		case scientificNameID:
			object.setScientificNameID(value);
			break;
		case specificEpithet:
			object.setSpecificEpithet(value);
			break;
		case verbatimTaxonRank:
			object.setVerbatimTaxonRank(value);
			break;
		default:
			mapDwcTermMore(object, dwcTerm, value);
		}
	}

	private void mapDwcTermMore(TaxonRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case subgenus:
			object.setSubgenus(value);
			break;
		case taxonID:
			object.setIdentifier(value);
			break;
		case taxonRemarks:
			object.setTaxonRemarks(value);
			break;
		case taxonomicStatus:
			try {
				object.setTaxonomicStatus(conversionService.convert(value, TaxonomicStatus.class));
			} catch (ConversionException ce) {
				logger.error(ce.getMessage());
			}
			break;
		case taxonRank:
			try {
				object.setTaxonRank(conversionService.convert(value, Rank.class));
			} catch (ConversionException ce) {
				logger.error(ce.getMessage());
			}
			break;
		default:
			mapDwcTermUsage(object, dwcTerm, value);
		}
	}

	private void mapDwcTermUsage(TaxonRecord object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case acceptedNameUsageID:
			setAcceptedNameUsageIdentifier(object, value);
			break;
		case acceptedNameUsage:
			setAcceptedNameUsageName(object, value);
			break;
		case originalNameUsageID:
			setOriginalNameUsageIdentifier(object, value);
			break;
		case originalNameUsage:
			setOriginalNameUsageName(object, value);
			break;
		case parentNameUsageID:
			setParentNameUsageIdentifier(object, value);
			break;
		case parentNameUsage:
			setParentNameUsageName(object, value);
			break;
		default:
			break;
		}
	}

	private void mapEmonocotTerm(TaxonRecord object, EmonocotTerm emonocotTerm, String value) {
		switch (emonocotTerm) {
		case subfamily:
			object.setSubfamily(value);
			break;
		case subtribe:
			object.setSubtribe(value);
			break;
		case tribe:
			object.setTribe(value);
			break;
		default:
			break;
		}
	}

	private void setAcceptedNameUsageIdentifier(TaxonRecord object, String value) {
		if (hasValue(value)) {
			object.setAcceptedNameUsageIdentifier(value);
		}
	}

	private void setAcceptedNameUsageName(TaxonRecord object, String value) {
		if (hasValue(value)) {
			object.setAcceptedNameUsageName(value);
		}
	}

	private void setOriginalNameUsageIdentifier(TaxonRecord object, String value) {
		if (hasValue(value)) {
			object.setOriginalNameUsageIdentifier(value);
		}
	}

	private void setOriginalNameUsageName(TaxonRecord object, String value) {
		if (hasValue(value)) {
			object.setOriginalNameUsageName(value);
		}
	}

	private void setParentNameUsageIdentifier(TaxonRecord object, String value) {
		if (hasValue(value)) {
			object.setParentNameUsageIdentifier(value);
		}
	}

	private void setParentNameUsageName(TaxonRecord object, String value) {
		if (hasValue(value)) {
			object.setParentNameUsageName(value);
		}
	}

	private static boolean hasValue(String value) {
		return value != null && value.trim().length() != 0;
	}

}
