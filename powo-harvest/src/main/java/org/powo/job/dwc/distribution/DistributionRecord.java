package org.powo.job.dwc.distribution;

import java.util.ArrayList;
import java.util.List;

import org.gbif.ecat.voc.EstablishmentMeans;
import org.gbif.ecat.voc.OccurrenceStatus;
import org.gbif.ecat.voc.ThreatStatus;
import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.OwnedRecord;
import org.powo.model.constants.Location;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class DistributionRecord implements OwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String taxonIdentifier;

	private Location location;

	private String locality;

	private String occurrenceRemarks;

	private OccurrenceStatus occurrenceStatus;

	private EstablishmentMeans establishmentMeans;

	private ThreatStatus threatStatus;

	private final List<String> referenceIdentifiers = new ArrayList<>();

	@Override
	public RecordType recordType() {
		return RecordType.Distribution;
	}

}
