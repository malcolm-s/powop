package org.powo.job.dwc.image;

import java.util.Collections;
import java.util.List;

import org.powo.job.dwc.pipeline.ImportSession;
import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.Image;
import org.powo.model.constants.RecordType;
import org.powo.persistence.repository.ImageRepository;

/**
 * Filters images and updates image specific fields.
 */
public final class ImageHandler implements NonOwnedRecordHandler<Image> {

	private final ImportSession session;

	private final ImageRepository repository;

	public ImageHandler(ImportSession session, ImageRepository repository) {
		this.session = session;
		this.repository = repository;
	}

	@Override
	public RecordType recordType() {
		return RecordType.Image;
	}

	@Override
	public boolean filter(Image image) {
		return image.getFormat() != null && !image.getFormat().isImage();
	}

	@Override
	public String lookupKey(Image image) {
		return image.getIdentifier();
	}

	@Override
	public List<String> bindKeys(Image image) {
		return Collections.singletonList(image.getIdentifier());
	}

	@Override
	public Image findPersisted(Image image) {
		if (image.getIdentifier() == null) {
			return null;
		}
		return repository.findByIdentifier(image.getIdentifier()).orElse(null);
	}

	@Override
	public void persist(Image image) {
		if (!image.getTaxa().isEmpty()) {
			image.setTaxon(image.getTaxa().iterator().next());
		}
	}

	@Override
	public void update(Image persisted, Image image) {
		persisted.setAudience(image.getAudience());
		persisted.setContributor(image.getContributor());
		persisted.setCreator(image.getCreator());
		persisted.setDescription(image.getDescription());
		persisted.setFormat(image.getFormat());
		persisted.setLatitude(image.getLatitude());
		persisted.setLongitude(image.getLongitude());
		persisted.setReferences(image.getReferences());
		persisted.setTaxon(image.getTaxon());
		persisted.setTitle(image.getTitle());
		persisted.setOwner(image.getOwner());
		persisted.setAssociatedObservationReference(image.getAssociatedObservationReference());
		persisted.setAssociatedSpecimenReference(image.getAssociatedSpecimenReference());
		persisted.setCaption(image.getCaption());
		persisted.setSubjectPart(image.getSubjectPart());
		persisted.setTaxonCoverage(image.getTaxonCoverage());
		persisted.setAccessUri(image.getAccessUri());
		persisted.setProviderManagedId(image.getProviderManagedId());
		persisted.setType(image.getType());
		persisted.setWorldRegion(image.getWorldRegion());
		persisted.setCountryCode(image.getCountryCode());
		persisted.setCountryName(image.getCountryName());
		persisted.setProvinceState(image.getProvinceState());
		persisted.setSublocation(image.getSublocation());
		persisted.setPixelXDimension(image.getPixelXDimension());
		persisted.setPixelYDimension(image.getPixelYDimension());
		persisted.setRating(image.getRating());
		persisted.setSubjectCategoryVocabulary(image.getSubjectCategoryVocabulary());
		persisted.setSource(image.getSource());
	}

}
