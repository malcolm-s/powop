/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.job.dwc.image;

import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.SortedSet;
import java.util.TreeSet;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.XmpRightsTerm;
import org.gbif.dwc.terms.XmpTerm;
import org.powo.api.job.ExifTerm;
import org.powo.api.job.Iptc4xmpTerm;
import org.powo.api.job.TermFactory;
import org.powo.api.job.Wgs84Term;
import org.powo.common.HtmlSanitizer;
import org.powo.job.dwc.read.NonOwnedFieldSetMapper;
import org.powo.model.Image;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.MediaFormat;
import org.powo.model.constants.MediaType;
import org.gbif.dwc.terms.AcTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.validation.BindException;

public class FieldSetMapper extends NonOwnedFieldSetMapper<Image> {

	private String imageServer;

	public void setImageServer(String imageServer){
		this.imageServer = imageServer;
	}

	public FieldSetMapper(final ConversionService conversionService) {
		super(Image.class, conversionService);
	}

	private Logger logger = LoggerFactory.getLogger(FieldSetMapper.class);

	@Override
	public void mapField(final Image object, final String fieldName, final String value) throws BindException {
		super.mapField(object, fieldName, value);
		var term = TermFactory.findTerm(fieldName);
		if (term instanceof DcTerm) {
			mapDcTerm(object, (DcTerm) term, value);
		}
		if (term instanceof AcTerm) {
			mapAcTerm(object, (AcTerm) term, value);
		}
		if (term instanceof Wgs84Term) {
			mapWgs84Term(object, (Wgs84Term) term, value);
		}
		if (term instanceof XmpTerm) {
			mapXmpTerm(object, (XmpTerm) term, value);
		}
		if (term instanceof XmpRightsTerm) {
			mapXmpRightsTerm(object, (XmpRightsTerm) term, value);
		}
		if (term instanceof Iptc4xmpTerm) {
			mapIptc4xmpTerm(object, (Iptc4xmpTerm) term, value);
		}
		if (term instanceof ExifTerm) {
			mapExifTerm(object, (ExifTerm) term, value);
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
			var mediaType = conversionService.convert(value, MediaType.class);
			object.setType(mediaType);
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
			object.setAssociatedObservationReference(HtmlSanitizer.sanitize(value));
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
					var taxon = new Taxon();
					object.setTaxonCoverage(taxon);
				}
				object.getTaxonCoverage().setIdentifier(value);
			}
			break;
		case accessURI:
			String uri;
			if (imageServer == null) {
				uri = value;
			} else {
				uri = imageServer + value;
			}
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
		switch (xmpTerm) {
		case Rating:
			object.setRating(conversionService.convert(value, Double.class));
			break;
		default:
			break;
		}
	}

	private void mapXmpRightsTerm(Image object, XmpRightsTerm xmpRightsTerm, String value) {
		switch (xmpRightsTerm) {
		case Owner:
			object.setOwner(value);
			break;
		default:
			break;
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

	private SortedSet<DescriptionType> convertDescriptionTypes(String value) {
		var converted = conversionService.convert(value,
				TypeDescriptor.valueOf(String.class),
				TypeDescriptor.collection(SortedSet.class, TypeDescriptor.valueOf(DescriptionType.class)));
		var types = new TreeSet<DescriptionType>();
		if (converted instanceof Iterable<?> values) {
			for (var item : values) {
				types.add(DescriptionType.class.cast(item));
			}
		}
		return types;
	}

	/**
	 * Decode and re-encode the provided URI, to ensure it is valid.
	 */
	private String fixAccessUri(String accessUri) {
		try {
			var url = parseUrl(accessUri);
			// The URI constructor is used to correctly encode the URL components (which is not done by url.toURI()).
			var uri = new URI(url.getProtocol(), url.getUserInfo(), url.getHost(), url.getPort(), url.getPath(),
					url.getQuery(), url.getRef());
			return uri.toString();
		} catch (MalformedURLException | URISyntaxException | UnsupportedEncodingException | IllegalArgumentException e) {
			logger.error("Error parsing Image accessUri from " + accessUri + ": " + e.getMessage());
		}
		return accessUri;
	}

	/**
	 * Attempt to parse a URL, prepending "http://" if the first attempt fails and
	 * the protocol is missing.
	 */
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
