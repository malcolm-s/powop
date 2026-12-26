package org.powo.job.dwc.image;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.powo.job.dwc.pipeline.CommonFields;
import org.powo.job.dwc.pipeline.NonOwnedRecord;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.MediaFormat;
import org.powo.model.constants.MediaType;
import org.powo.model.constants.RecordType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class ImageRecord implements NonOwnedRecord {

	private final CommonFields commonFields = new CommonFields();

	private final List<String> taxonIdentifiers = new ArrayList<>();

	private String identifier;

	private String audience;

	private String contributor;

	private String creator;

	private String description;

	private MediaFormat format;

	private String subject;

	private String title;

	private MediaType type;

	private String publisher;

	private String references;

	private String source;

	private Double latitude;

	private Double longitude;

	private String owner;

	private String associatedObservationReference;

	private String associatedSpecimenReference;

	private String caption;

	private Set<DescriptionType> subjectPart;

	private String taxonCoverageIdentifier;

	private String accessUri;

	private String providerManagedId;

	private String subType;

	private String subjectCategoryVocabulary;

	private String worldRegion;

	private String countryCode;

	private String countryName;

	private String provinceState;

	private String sublocation;

	private Integer pixelXDimension;

	private Integer pixelYDimension;

	private Double rating;

	@Override
	public RecordType recordType() {
		return RecordType.Image;
	}

}
