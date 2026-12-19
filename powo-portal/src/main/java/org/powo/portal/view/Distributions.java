package org.powo.portal.view;

import static java.util.stream.Collectors.toList;
import static org.gbif.ecat.voc.EstablishmentMeans.Introduced;
import static org.gbif.ecat.voc.EstablishmentMeans.Native;
import static org.gbif.ecat.voc.OccurrenceStatus.Present;
import static org.gbif.ecat.voc.OccurrenceStatus.Doubtful;
import static org.gbif.ecat.voc.OccurrenceStatus.Absent;
import static org.gbif.ecat.voc.ThreatStatus.Extinct;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.powo.model.Distribution;
import org.powo.model.Taxon;
import org.powo.model.registry.Organisation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;

@JsonInclude(Include.NON_EMPTY)
public class Distributions {

	private final Set<Distribution> distributions;

	@Getter
	private final List<Distribution> natives;

	@Getter
	private final List<Distribution> present;

	@Getter
	private final List<Distribution> introduced;

	@Getter
	private final List<Distribution> doubtful;

	@Getter
	private final List<Distribution> extinct;

	@Getter
	private final List<Distribution> absent;

	@Getter
	@JsonIgnore
	private final Set<Organisation> sources;

	private final Comparator<Distribution> byLocality = (left, right) -> left.getLocality()
			.compareToIgnoreCase(right.getLocality());

	public Distributions(Taxon taxon) {
		this.distributions = taxon.getDistribution();
		this.sources = new HashSet<>();
		for (Distribution d : distributions) {
			sources.add(d.getAuthority());
		}
		this.natives = filterBy(d -> Native.equals(d.getEstablishment()));
		this.present = filterBy(d -> Present.equals(d.getEstablishment()));
		this.introduced = filterBy(d -> Introduced.equals(d.getEstablishment()));
		this.doubtful = filterBy(d -> Doubtful.equals(d.getOccurrenceStatus()));
		this.extinct = filterBy(d -> Extinct.equals(d.getThreatStatus()));
		this.absent = filterBy(d -> Absent.equals(d.getOccurrenceStatus()));
	}

	private List<Distribution> filterBy(Predicate<Distribution> predicate) {
		return distributions.stream()
				.filter(predicate)
				.sorted(byLocality)
				.collect(toList());
	}
}
