package org.powo.job.dwc.taxon;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.ecat.voc.NomenclaturalCode;
import org.gbif.ecat.voc.NomenclaturalStatus;
import org.gbif.ecat.voc.Rank;
import org.powo.api.job.EmonocotTerm;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionException;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class TaxonMapper implements RecordMapping<Taxon> {

	private final Logger logger = LoggerFactory.getLogger(TaxonMapper.class);

	private final ConversionService conversionService;

	public TaxonMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public Taxon newRecord() {
		return new Taxon();
	}

	@Override
	public void mapField(final Taxon object, final String fieldName, final String value) throws BindException {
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

	private void mapDcTerm(Taxon object, DcTerm dcTerm, String value) {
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

	private void mapDwcTerm(Taxon object, DwcTerm dwcTerm, String value) {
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

	private void mapDwcTermRemaining(Taxon object, DwcTerm dwcTerm, String value) {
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

	private void mapDwcTermMore(Taxon object, DwcTerm dwcTerm, String value) {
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

	private void mapDwcTermUsage(Taxon object, DwcTerm dwcTerm, String value) {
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

	private void mapEmonocotTerm(Taxon object, EmonocotTerm emonocotTerm, String value) {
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

	private void setAcceptedNameUsageIdentifier(Taxon object, String value) {
		if (hasValue(value)) {
			if (object.getAcceptedNameUsage() == null) {
				object.setAcceptedNameUsage(new Taxon());
			}
			object.getAcceptedNameUsage().setIdentifier(value);
		}
	}

	private void setAcceptedNameUsageName(Taxon object, String value) {
		if (hasValue(value)) {
			if (object.getAcceptedNameUsage() == null) {
				object.setAcceptedNameUsage(new Taxon());
			}
			object.getAcceptedNameUsage().setScientificName(value);
		}
	}

	private void setOriginalNameUsageIdentifier(Taxon object, String value) {
		if (hasValue(value)) {
			if (object.getOriginalNameUsage() == null) {
				object.setOriginalNameUsage(new Taxon());
			}
			object.getOriginalNameUsage().setIdentifier(value);
		}
	}

	private void setOriginalNameUsageName(Taxon object, String value) {
		if (hasValue(value)) {
			if (object.getOriginalNameUsage() == null) {
				object.setOriginalNameUsage(new Taxon());
			}
			object.getOriginalNameUsage().setScientificName(value);
		}
	}

	private void setParentNameUsageIdentifier(Taxon object, String value) {
		if (hasValue(value)) {
			if (object.getParentNameUsage() == null) {
				object.setParentNameUsage(new Taxon());
			}
			object.getParentNameUsage().setIdentifier(value);
		}
	}

	private void setParentNameUsageName(Taxon object, String value) {
		if (hasValue(value)) {
			if (object.getParentNameUsage() == null) {
				object.setParentNameUsage(new Taxon());
			}
			object.getParentNameUsage().setScientificName(value);
		}
	}

	private static boolean hasValue(String value) {
		return value != null && value.trim().length() != 0;
	}

}
