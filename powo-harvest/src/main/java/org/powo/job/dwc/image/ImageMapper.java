package org.powo.job.dwc.image;

import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.gbif.dwc.terms.AcTerm;
import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.XmpRightsTerm;
import org.gbif.dwc.terms.XmpTerm;
import org.powo.api.job.ExifTerm;
import org.powo.api.job.Iptc4xmpTerm;
import org.powo.api.job.TermFactory;
import org.powo.api.job.Wgs84Term;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.pipeline.RecordMapping;
import org.powo.model.Image;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.MediaFormat;
import org.powo.model.constants.MediaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.validation.BindException;

import java.util.SortedSet;
import java.util.TreeSet;

public class ImageMapper implements RecordMapping<Image> {

	private final Logger logger = LoggerFactory.getLogger(ImageMapper.class);

	private final ConversionService conversionService;

	private final String imageServer;

	public ImageMapper(final ConversionService conversionService) {
		this(conversionService, null);
	}

	public ImageMapper(final ConversionService conversionService, final String imageServer) {
		this.conversionService = conversionService;
		this.imageServer = imageServer;
	}

	@Override
	public Image newRecord() {
		return new Image();
	}

	@Override
	public void mapField(final Image object, final String fieldName, final String value) throws BindException {
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm dcTerm) {
			mapDcTerm(object, dcTerm, value);
		}
		if (term instanceof AcTerm acTerm) {
			mapAcTerm(object, acTerm, value);
		}
		if (term instanceof Wgs84Term wgs84Term) {
			mapWgs84Term(object, wgs84Term, value);
		}
		if (term instanceof XmpTerm xmpTerm) {
			mapXmpTerm(object, xmpTerm, value);
		}
		if (term instanceof XmpRightsTerm xmpRightsTerm) {
			mapXmpRightsTerm(object, xmpRightsTerm, value);
		}
		if (term instanceof Iptc4xmpTerm iptc4xmpTerm) {
			mapIptc4xmpTerm(object, iptc4xmpTerm, value);
		}
		if (term instanceof ExifTerm exifTerm) {
			mapExifTerm(object, exifTerm, value);
		}
	}

	private void mapDcTerm(Image object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case audience:
			object.setAudience(HtmlSanitizer.sanitize(value));
			break;
		case contributor:
			object.setContributor(HtmlSanitizer.sanitize(value));
			break;
		case creator:
			object.setCreator(HtmlSanitizer.sanitize(value));
			break;
		case description:
			object.setDescription(HtmlSanitizer.sanitize(value));
			break;
		case format:
			object.setFormat(conversionService.convert(value, MediaFormat.class));
			break;
		case identifier:
			object.setIdentifier(value);
			break;
		case publisher:
			object.setPublisher(HtmlSanitizer.sanitize(value));
			break;
		case references:
			object.setReferences(value);
			break;
		default:
			mapDcTermRemaining(object, dcTerm, value);
		}
	}

	private void mapDcTermRemaining(Image object, DcTerm dcTerm, String value) {
		switch (dcTerm) {
		case subject:
			object.setSubject(HtmlSanitizer.sanitize(value));
			break;
		case title:
			object.setTitle(HtmlSanitizer.sanitize(value));
			break;
		case type:
			object.setType(conversionService.convert(value, MediaType.class));
			break;
		default:
			break;
		}
	}

	private void mapAcTerm(Image object, AcTerm acTerm, String value) {
		switch (acTerm) {
		case associatedObservationReference:
			object.setAssociatedObservationReference(HtmlSanitizer.sanitize(value));
			break;
		case associatedSpecimenReference:
			object.setAssociatedSpecimenReference(HtmlSanitizer.sanitize(value));
			break;
		case caption:
			object.setCaption(HtmlSanitizer.sanitize(value));
			break;
		case providerManagedID:
			object.setProviderManagedId(HtmlSanitizer.sanitize(value));
			break;
		case subjectPart:
			object.setSubjectPart(convertDescriptionTypes(value));
			break;
		default:
			mapAcTermDetail(object, acTerm, value);
		}
	}

	private void mapAcTermDetail(Image object, AcTerm acTerm, String value) {
		switch (acTerm) {
		case taxonCoverage:
			if (value != null && value.trim().length() != 0) {
				if (object.getTaxonCoverage() == null) {
					object.setTaxonCoverage(new Taxon());
				}
				object.getTaxonCoverage().setIdentifier(value);
			}
			break;
		case accessURI:
			var uri = imageServer == null ? value : imageServer + value;
			object.setAccessUri(fixAccessUri(uri));
			break;
		case subtype:
			object.setSubType(HtmlSanitizer.sanitize(value));
			break;
		case subjectCategoryVocabulary:
			object.setSubjectCategoryVocabulary(HtmlSanitizer.sanitize(value));
			break;
		default:
			break;
		}
	}

	private SortedSet<DescriptionType> convertDescriptionTypes(String value) {
		var converted = conversionService.convert(value,
				TypeDescriptor.valueOf(String.class),
				TypeDescriptor.collection(SortedSet.class, TypeDescriptor.valueOf(DescriptionType.class)));
		if (converted == null) {
			return null;
		}
		var types = new TreeSet<DescriptionType>();
		for (var item : (Iterable<?>) converted) {
			types.add((DescriptionType) item);
		}
		return types;
	}

	private void mapWgs84Term(Image object, Wgs84Term wgs84Term, String value) {
		switch (wgs84Term) {
		case latitude:
			object.setLatitude(conversionService.convert(value, Double.class));
			break;
		case longitude:
			object.setLongitude(conversionService.convert(value, Double.class));
			break;
		default:
			break;
		}
	}

	private void mapXmpTerm(Image object, XmpTerm xmpTerm, String value) {
		if (xmpTerm == XmpTerm.Rating) {
			object.setRating(conversionService.convert(value, Double.class));
		}
	}

	private void mapXmpRightsTerm(Image object, XmpRightsTerm xmpRightsTerm, String value) {
		if (xmpRightsTerm == XmpRightsTerm.Owner) {
			object.setOwner(value);
		}
	}

	private void mapIptc4xmpTerm(Image object, Iptc4xmpTerm iptc4xmpTerm, String value) {
		switch (iptc4xmpTerm) {
		case WorldRegion:
			object.setWorldRegion(HtmlSanitizer.sanitize(value));
			break;
		case CountryCode:
			object.setCountryCode(HtmlSanitizer.sanitize(value));
			break;
		case CountryName:
			object.setCountryName(HtmlSanitizer.sanitize(value));
			break;
		case ProvinceState:
			object.setProvinceState(HtmlSanitizer.sanitize(value));
			break;
		case Sublocation:
			object.setSublocation(HtmlSanitizer.sanitize(value));
			break;
		default:
			break;
		}
	}

	private void mapExifTerm(Image object, ExifTerm exifTerm, String value) {
		switch (exifTerm) {
		case PixelXDimension:
			object.setPixelXDimension(conversionService.convert(value, Integer.class));
			break;
		case PixelYDimension:
			object.setPixelYDimension(conversionService.convert(value, Integer.class));
			break;
		default:
			break;
		}
	}

	private String fixAccessUri(String accessUri) {
		try {
			var url = parseUrl(accessUri);
			var uri = new URI(url.getProtocol(), url.getUserInfo(), url.getHost(), url.getPort(), url.getPath(),
					url.getQuery(), url.getRef());
			return uri.toString();
		} catch (MalformedURLException | URISyntaxException | UnsupportedEncodingException | IllegalArgumentException e) {
			logger.error("Error parsing Image accessUri from " + accessUri + ": " + e.getMessage());
		}
		return accessUri;
	}

	private URL parseUrl(String accessUri) throws MalformedURLException, UnsupportedEncodingException {
		try {
			return new URL(URLDecoder.decode(accessUri, StandardCharsets.UTF_8.toString()));
		} catch (MalformedURLException e) {
			if (!accessUri.startsWith("http://")) {
				return new URL(URLDecoder.decode("http://" + accessUri, StandardCharsets.UTF_8.toString()));
			}
			throw e;
		}
	}

}
