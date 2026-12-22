package org.powo.portal.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.gbif.ecat.voc.EstablishmentMeans;
import org.powo.model.Taxon;
import org.powo.portal.naturalLanguage.PhraseUtilities;
import org.springframework.context.MessageSource;

import com.google.common.collect.ImmutableMap;

public class SummaryDistribution {

	/// notes: replace ? & (?) with " and its native range is likely to be x // its
	/// native range is not known, but is thought to be x
	private static final Map<Pattern, String> transformerDoubtful = new ImmutableMap.Builder<Pattern, String>()
			.put(Pattern.compile("\\(\\?\\)"), "").put(Pattern.compile("\\?^\\)"), "").build();

	private static final Map<Pattern, String> transformerAbreviations = new ImmutableMap.Builder<Pattern, String>()
			.put(Pattern.compile("I\\."), "Island").put(Pattern.compile("Is\\."), "Islands")
			.put(Pattern.compile("Trop\\."), "Tropical").put(Pattern.compile("Arch\\."), "Archipelago")
			.put(Pattern.compile("Co\\."), "County").put(Pattern.compile("Distr\\."), "District")
			.put(Pattern.compile("Pen\\."), "Peninsula").put(Pattern.compile("Subtrop\\."), "Subtropical")
			.put(Pattern.compile("Rep\\."), "Republic").put(Pattern.compile("Mts\\."), "Mountains")
			.put(Pattern.compile("NC\\."), "N. Central").put(Pattern.compile("SC\\."), "S. Central")
			.put(Pattern.compile("WC\\."), "W. Central").put(Pattern.compile("EC\\."), "E. Central")
			.put(Pattern.compile("\\sC\\."), " Central").put(Pattern.compile("^C\\."), "Central")
			.put(Pattern.compile("Throughout"), "throughout")
			// strip trailing punctuation
			.put(Pattern.compile("\\.$"), "").build();

	private Taxon taxon;

	private PhraseUtilities phraseUtils;

	public SummaryDistribution(Taxon taxon, MessageSource messageSource) {
		this.taxon = taxon;
		this.phraseUtils = new PhraseUtilities(messageSource);
	}

	private String wcsDistribution() {
		var distribution = taxon.getTaxonRemarks().trim();
		var doubtful = false;
		for (var transformer : transformerAbreviations.entrySet()) {
			distribution = transformer.getKey().matcher(distribution).replaceAll(transformer.getValue());
		}
		for (var transformer : transformerDoubtful.entrySet()) {
			if (transformer.getKey().matcher(distribution).find()) {
				doubtful = true;
				distribution = transformer.getKey().matcher(distribution).replaceAll(transformer.getValue());
			}
		}
		if (doubtful) {
			return String.format("its native range is likely to be %s", distribution).trim();
		}
		return String.format("its native range is %s", distribution).trim();
	}

	private String tdwgDistribution() {
		var distributionsByContinent = new HashMap<String, List<String>>();
		var distributionList = new ArrayList<String>();
		var onlyNativeData = true;
		if (!taxon.getDistribution().isEmpty()) {
			for (var distribution : taxon.getDistribution()) {
				if (distribution.getEstablishmentMeans() == null) {
					onlyNativeData = onlyNativeData && distribution.getEstablishment() == EstablishmentMeans.Native;
					var key = distribution.getLocation().getContinent().toString();
					if (distributionsByContinent.containsKey(key)) {
						var locations = distributionsByContinent.get(key);
						locations.add(distribution.getLocation().toString());
						distributionsByContinent.put(key, locations);
					} else {
						var locations = new ArrayList<String>();
						locations.add(distribution.getLocation().toString());
						distributionsByContinent.put(key, locations);
					}
				}
			}
		}
		var shortened = phraseUtils.shortenToSuperType(distributionsByContinent);
		for (var list : shortened.values()) {
			distributionList.addAll(list);
		}
		var distribution = phraseUtils.constructList(distributionList);
		if (distribution != null && !distribution.isEmpty()) {
			if (onlyNativeData) {
				return String.format("is native to %s", distribution);
			}
			return String.format("is found in %s", distribution);
		}
		return null;
	}

	public String build() {
		if (taxon.getTaxonRemarks() != null && !taxon.getTaxonRemarks().isEmpty()) {
			return wcsDistribution();
		}
		return tdwgDistribution();
	}

}