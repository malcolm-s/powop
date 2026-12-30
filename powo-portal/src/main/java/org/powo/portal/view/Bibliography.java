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
package org.powo.portal.view;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toCollection;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.compare.ReferenceComparator;
import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.google.common.collect.Streams;

public final class Bibliography {

	private static final String DEFAULT_SORT = "citation";
	private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"']+");

	private Map<String, Set<Reference>> liturature;
	private Set<Reference> accepted;
	private Set<Reference> notAccepted;
	private Taxon taxon;
	private String sort;

	public Bibliography(Taxon taxon) {
		this(taxon, DEFAULT_SORT);
	}

	public Bibliography(Taxon taxon, String sort) {
		this.taxon = taxon;
		this.sort = normalizeSort(sort);
		var comparator = comparator(this.sort);

		Stream<Reference> referenceStream;
		if(taxon.looksAccepted()) {
			referenceStream = Streams.concat(
					taxon.getReferences().stream(),
					taxon.getDescriptions().stream().flatMap(d -> d.getReferences().stream()),
					taxon.getDistribution().stream().flatMap(d -> d.getReferences().stream()),
					taxon.getSynonymNameUsages().stream().flatMap(
							synonym -> synonym.getDescriptions().stream().flatMap(
									description -> description.getReferences().stream())));
		} else {
			referenceStream = taxon.getReferences().stream();
		}

		var groups = referenceStream.collect(groupingBy(r -> classify(r),
				toCollection(() -> new TreeSet<>(new ReferenceComparator()))));

		accepted = sorted(groups.remove("Accepted"), comparator);
		notAccepted = sorted(groups.remove("Not accepted"), comparator);
		var literature = new LinkedHashMap<String, Set<Reference>>();
		for (var entry : groups.entrySet()) {
			literature.put(entry.getKey(), sorted(entry.getValue(), comparator));
		}
		liturature = literature.isEmpty() ? null : literature;
	}

	public static String normalizeSort(String value) {
		if ("newest".equals(value) || "oldest".equals(value)) {
			return value;
		}
		return DEFAULT_SORT;
	}

	private static Comparator<Reference> comparator(String sort) {
		var byCitation = new ReferenceComparator();
		return switch (sort) {
			case "newest" -> byDate(Comparator.<String>reverseOrder()).thenComparing(byCitation);
			case "oldest" -> byDate(Comparator.<String>naturalOrder()).thenComparing(byCitation);
			default -> byCitation;
		};
	}

	private static Comparator<Reference> byDate(Comparator<String> order) {
		var dateOrder = Comparator.nullsLast(order);
		var citationOrder = Comparator.nullsLast(Comparator.<String>naturalOrder());
		return Comparator.<Reference, String>comparing(Reference::getDate, dateOrder)
				.thenComparing(Reference::getBibliographicCitation, citationOrder);
	}

	private static Set<Reference> sorted(Collection<Reference> references, Comparator<Reference> comparator) {
		if (references == null || references.isEmpty()) {
			return null;
		}
		var result = new LinkedHashSet<Reference>();
		references.stream().sorted(comparator).forEach(result::add);
		return result;
	}

	private String classify(Reference reference) {
		var subject = Strings.nullToEmpty(reference.getSubject());
		String classification;

		if(!Strings.isNullOrEmpty(subject)) {
			if(subject.contains("Accepted") || subject.contains("Artificial Hybrid")) {
				classification = "Accepted";
			} else {
				classification = "Not accepted";
			}
		} else if (reference.getAuthority() != null && reference.getAuthority().getTitle() != null){
			classification = reference.getAuthority().getTitle();
		} else {
			classification = "Literature";
		}

		return classification;
	}

	public Map<String, Set<Reference>> getLiturature() {
		return liturature;
	}

	public Set<Reference> getAccepted() {
		return accepted;
	}

	public Set<Reference> getNotAccepted() {
		return notAccepted;
	}

	public String getSort() {
		return sort;
	}

	public boolean isSort(String value) {
		return sort.equals(value);
	}

	public String citation(Reference reference) {
		var citation = reference.getBibliographicCitation();
		if (citation == null) {
			return "";
		}
		var matcher = URL_PATTERN.matcher(citation);
		var result = new StringBuilder();
		var last = 0;
		while (matcher.find()) {
			result.append(citation, last, matcher.start());
			var url = matcher.group();
			var end = url.length();
			while (end > 0 && ".,;:)]}".indexOf(url.charAt(end - 1)) >= 0) {
				end--;
			}
			var trimmed = url.substring(0, end);
			result.append("<a href=\"").append(trimmed).append("\">").append(trimmed).append("</a>");
			result.append(url.substring(end));
			last = matcher.end();
		}
		result.append(citation, last, citation.length());
		return result.toString();
	}

	public String toString() {
		var sb = new StringBuilder();
		if(accepted != null) {
			sb.append("\nAccepted: ");
			sb.append(accepted.toString());
		}

		if(notAccepted != null) {
			sb.append("\nSynonomized: ");
			sb.append(notAccepted.toString());
		}

		if(liturature != null) {
			sb.append("\nOthers: ");
			sb.append(Joiner.on(", ").withKeyValueSeparator("=").join(liturature));
		}

		return sb.toString();
	}

	public boolean isEmpty() {
		return (taxon == null || Strings.isNullOrEmpty(taxon.getNamePublishedInString())) &&
				!hasReferences();
	}

	public boolean hasReferences() {
		return hasItems(getAccepted()) || hasItems(getNotAccepted()) || hasItems(getLiturature());
	}

	private boolean hasItems(Collection<?> values) {
		return values != null && !values.isEmpty();
	}

	private boolean hasItems(Map<?, ?> values) {
		return values != null && !values.isEmpty();
	}
}
