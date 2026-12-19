package org.powo.portal.view;

import java.util.Map;

import org.apache.commons.lang3.ArrayUtils;
import org.powo.model.Description;
import org.powo.model.Taxon;
import org.powo.model.constants.DescriptionType;
import org.powo.model.constants.TaxonomicStatus;
import org.springframework.context.MessageSource;

public class Summary {

	private Taxon taxon;

	private MessageSource messageSource;

	public Summary(Taxon taxon, MessageSource messageSource) {
		this.taxon = taxon;
		this.messageSource = messageSource;
	}

	private String existingDescription() {
		for (Description description : taxon.getDescriptions()) {
			if (description.getTypes().contains(DescriptionType.summary)) {
				return description.getDescription();
			}
		}
		return null;
	}

	private String taxonRank() {
		if (taxon.getTaxonRank() != null) {
			return taxon.getTaxonRank().toString().toLowerCase();
		}
		return "taxon";
	}

	private static final Map<TaxonomicStatus, String> TAXON_STATUS_LABELS = Map.ofEntries(
			Map.entry(TaxonomicStatus.Synonym, "synonym"),
			Map.entry(TaxonomicStatus.Heterotypic_Synonym, "synonym"),
			Map.entry(TaxonomicStatus.Homotypic_Synonym, "synonym"),
			Map.entry(TaxonomicStatus.DeterminationSynonym, "synonym"),
			Map.entry(TaxonomicStatus.IntermediateRankSynonym, "synonym"),
			Map.entry(TaxonomicStatus.Proparte_Synonym, "synonym"),
			Map.entry(TaxonomicStatus.Accepted, "accepted"),
			Map.entry(TaxonomicStatus.PartiallyAccepted, "partially accepted (unresolved)"),
			Map.entry(TaxonomicStatus.Artificial_Hybrid, "an artifical hybrid"),
			Map.entry(TaxonomicStatus.Doubtful, "misapplied name"),
			Map.entry(TaxonomicStatus.Misapplied, "misapplied name"),
			Map.entry(TaxonomicStatus.Unplaced, "an unplaced name"));

	public String taxonStatus() {
		if (taxon.getTaxonomicStatus() == null) {
			return null;
		}
		return TAXON_STATUS_LABELS.get(taxon.getTaxonomicStatus());
	}

	private String createAcceptedNameSummary() {
		if (existingDescription() != null) {
			return existingDescription();
		}
		String[] elements = {
				taxonRank(),
				taxonStatus(),
				new SummaryDistribution(taxon, messageSource).build(),
				new SummaryUses().build(taxon, messageSource)
		};

		elements = ArrayUtils.removeAllOccurences(elements, null);
		elements = ArrayUtils.removeAllOccurences(elements, "");
		if (elements.length < 2) {
			return null;
		}
		String descriptionString = String.format("This %s is %s", elements[0], elements[1]);
		if (elements.length > 2) {
			descriptionString += String.format(", and %s", elements[2]);
		}
		if (elements.length > 3) {
			descriptionString += String.format(". It is %s", elements[3]);
		}
		return descriptionString += ".";
	}

	private String createSynonymNameSummary() {
		String string = String.format("This is a %s", taxonStatus());
		if (taxon.getAcceptedNameUsage() != null) {
			string += " of ";
		}
		return string;
	}

	private String createUnplacedNameSummary() {
		return "This is an unplaced name.";
	}

	public String build() {
		if (taxon.isAccepted() || taxon.getTaxonomicStatus() == TaxonomicStatus.Artificial_Hybrid) {
			return createAcceptedNameSummary();
		}
		if (taxon.isSynonym() || taxon.getTaxonomicStatus() == TaxonomicStatus.Misapplied) {
			return createSynonymNameSummary();
		}
		if (TaxonomicStatus.Unplaced.equals(taxon.getTaxonomicStatus())) {
			return createUnplacedNameSummary();
		}
		return "";
	}
}
