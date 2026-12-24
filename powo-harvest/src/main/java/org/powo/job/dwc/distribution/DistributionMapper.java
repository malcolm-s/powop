package org.powo.job.dwc.distribution;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.gbif.dwc.terms.IucnTerm;
import org.gbif.ecat.voc.EstablishmentMeans;
import org.gbif.ecat.voc.OccurrenceStatus;
import org.gbif.ecat.voc.ThreatStatus;
import org.powo.api.job.TermFactory;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Distribution;
import org.powo.model.Reference;
import org.powo.model.constants.Location;
import org.springframework.core.convert.ConversionService;
import org.springframework.validation.BindException;

public class DistributionMapper implements RecordMapping<Distribution> {

	private final ConversionService conversionService;

	public DistributionMapper(final ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@Override
	public Distribution newRecord() {
		return new Distribution();
	}

	@Override
	public void mapField(final Distribution object, final String fieldName, final String value) throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
		if (term instanceof DwcTerm dwcTerm) {
			mapDwcTerm(object, dwcTerm, value);
		}
		if (term instanceof IucnTerm iucnTerm) {
			mapIucnTerm(object, iucnTerm, value);
		}
	}

	private void mapDcTerm(Distribution object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case identifier:
			object.setIdentifier(value);
			break;
		case source:
			if (value.indexOf(",") != -1) {
				for (var v : value.split(",")) {
					addReference(object, v);
				}
			} else {
				addReference(object, value);
			}
			break;
		default:
			break;
		}
	}

	private void mapDwcTerm(Distribution object, DwcTerm dwcTerm, String value) {
		switch (dwcTerm) {
		case establishmentMeans:
			object.setEstablishmentMeans(conversionService.convert(value, EstablishmentMeans.class));
			break;
		case locality:
			object.setLocality(value);
			break;
		case locationID:
			object.setLocation(conversionService.convert(value, Location.class));
			break;
		case occurrenceRemarks:
			object.setOccurrenceRemarks(value);
			break;
		case occurrenceStatus:
			object.setOccurrenceStatus(conversionService.convert(value, OccurrenceStatus.class));
			break;
		default:
			break;
		}
	}

	private void mapIucnTerm(Distribution object, IucnTerm iucnTerm, String value) {
		if (iucnTerm == IucnTerm.threatStatus) {
			object.setThreatStatus(conversionService.convert(value, ThreatStatus.class));
		}
	}

	private void addReference(Distribution object, String value) {
		var reference = new Reference();
		reference.setIdentifier(value);
		object.getReferences().add(reference);
	}

}
