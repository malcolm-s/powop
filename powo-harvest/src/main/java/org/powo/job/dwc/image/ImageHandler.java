package org.powo.job.dwc.image;

import java.util.Collections;
import java.util.List;

import org.powo.job.dwc.pipeline.ImportContext;
import org.powo.job.dwc.pipeline.NonOwnedRecordHandler;
import org.powo.model.Image;
import org.powo.model.Taxon;
import org.powo.persistence.repository.ImageRepository;

/**
 * Filters images and updates image specific fields.
 */
public final class ImageHandler implements NonOwnedRecordHandler<Image, ImageRecord> {

	private final ImportContext context;

	private final ImageRepository repository;

	public ImageHandler(ImportContext context, ImageRepository repository) {
		this.context = context;
		this.repository = repository;
	}

	@Override
	public boolean filter(ImageRecord record) {
		return record.getFormat() != null && !record.getFormat().isImage();
	}

	@Override
	public String lookupKey(ImageRecord record) {
		return record.getIdentifier();
	}

	@Override
	public List<String> bindKeys(ImageRecord record) {
		return Collections.singletonList(record.getIdentifier());
	}

	@Override
	public Image findPersisted(ImageRecord record) {
		if (record.getIdentifier() == null) {
			return null;
		}
		return repository.findByIdentifier(record.getIdentifier()).orElse(null);
	}

	@Override
	public Image create(ImageRecord record) {
		var image = new Image();
		apply(image, record);
		return image;
	}

	@Override
	public void update(Image persisted, ImageRecord record) {
		apply(persisted, record);
	}

	@Override
	public void linkTaxon(Image image, Taxon taxon) {
		image.getTaxa().add(taxon);
		image.setTaxon(taxon);
	}

	private void apply(Image image, ImageRecord record) {
		image.setIdentifier(record.getIdentifier());
		image.setAudience(record.getAudience());
		image.setContributor(record.getContributor());
		image.setCreator(record.getCreator());
		image.setDescription(record.getDescription());
		image.setFormat(record.getFormat());
		image.setSubject(record.getSubject());
		image.setLatitude(record.getLatitude());
		image.setLongitude(record.getLongitude());
		image.setReferences(record.getReferences());
		image.setTitle(record.getTitle());
		image.setOwner(record.getOwner());
		image.setAssociatedObservationReference(record.getAssociatedObservationReference());
		image.setAssociatedSpecimenReference(record.getAssociatedSpecimenReference());
		image.setCaption(record.getCaption());
		image.setSubjectPart(record.getSubjectPart());
		image.setTaxonCoverage(taxonCoverage(record));
		image.setAccessUri(record.getAccessUri());
		image.setProviderManagedId(record.getProviderManagedId());
		image.setType(record.getType());
		image.setWorldRegion(record.getWorldRegion());
		image.setCountryCode(record.getCountryCode());
		image.setCountryName(record.getCountryName());
		image.setProvinceState(record.getProvinceState());
		image.setSublocation(record.getSublocation());
		image.setPixelXDimension(record.getPixelXDimension());
		image.setPixelYDimension(record.getPixelYDimension());
		image.setRating(record.getRating());
		image.setSubjectCategoryVocabulary(record.getSubjectCategoryVocabulary());
		image.setSource(record.getSource());
	}

	private Taxon taxonCoverage(ImageRecord record) {
		if (record.getTaxonCoverageIdentifier() == null) {
			return null;
		}
		var taxon = new Taxon();
		taxon.setIdentifier(record.getTaxonCoverageIdentifier());
		return taxon;
	}

}
