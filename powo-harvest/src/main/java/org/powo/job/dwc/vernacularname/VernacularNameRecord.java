package org.powo.job.dwc.vernacularname;

import java.util.Locale;

import org.gbif.ecat.voc.LifeStage;
import org.gbif.ecat.voc.Sex;
import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.OwnedRecord;
import org.powo.model.constants.Location;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class VernacularNameRecord implements OwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private String identifier;

	private String taxonIdentifier;

	private String countryCode;

	private Locale language;

	private LifeStage lifeStage;

	private String locality;

	private Location location;

	private String organismPart;

	private Boolean plural;

	private Boolean preferredName;

	private Sex sex;

	private String source;

	private String taxonRemarks;

	private String temporal;

	private String vernacularName;

	@Override
	public RecordType recordType() {
		return RecordType.VernacularName;
	}

}
