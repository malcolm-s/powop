package org.powo.portal.view.helpers;

import java.util.Arrays;

import org.apache.commons.text.WordUtils;
import org.powo.model.Taxon;
import org.springframework.stereotype.Component;
import org.gbif.ecat.voc.Rank;

import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Options;

@Component
public class NameHelper {

	private static final String[] ranks = {
			"[infrafam.unranked]",
			"[infragen.unranked]",
			"[infrasp.unranked]",
			"[infragen.grex]",
			"c.[infragen.]",
			"infragen.grex",
			"nothosubsect.",
			"nothosubtrib.",
			"supersubtrib.",
			"nothosubgen.",
			"[infragen.]",
			"nothosubsp.",
			"subsubforma",
			"grex_sect.",
			"[infragen]",
			"nothosect.",
			"subgenitor",
			"subsubvar.",
			"supersect.",
			"supertrib.",
			"suprasect.",
			"agamovar.",
			"[epsilon]",
			"gen. ser.",
			"microgen.",
			"nothogrex",
			"nothoser.",
			"nothovar.",
			"superser.",
			"agamosp.",
			"[alpha].",
			"[gamma].",
			"subhybr.",
			"subsect.",
			"subspec.",
			"subtrib.",
			"agglom.",
			"[beta].",
			"convar.",
			"genitor",
			"monstr.",
			"nothof.",
			"subfam.",
			"subgen.",
			"sublus.",
			"subser.",
			"subvar.",
			"f.juv.",
			"Gruppe",
			"modif.",
			"proles",
			"stirps",
			"subsp.",
			"cycl.",
			"forma",
			"group",
			"linea",
			"prol.",
			"sect.",
			"spec.",
			"subf.",
			"trib.",
			"fam.",
			"gen.",
			"grex",
			"lus.",
			"mut.",
			"oec.",
			"psp.",
			"race",
			"ser.",
			"var.",
			"ap.",
			"II.",
			"nm.",
			"f."
	};

	public CharSequence taxonName(Taxon taxon) {
		if (taxon != null && taxon.getScientificName() != null) {
			return italicise(taxon.getScientificName());
		} else {
			return "";
		}
	}

	private String italicise(String scientificName) {
		if (scientificName == null) {
			return "";
		}
		var formatted = "<em lang='la'>" + scientificName + "</em>";
		// look for the rank part of a name string and de-italicise it
		for (var rank : ranks) {
			if (formatted.contains(rank)) {
				formatted = formatted.replace(" " + rank + " ", "</em> " + rank + " <em lang='la'>");
			}
		}
		return formatted;
	}

	public String resultName(String scientificName, String authorship) {
		var result = italicise(scientificName);
		if (authorship != null && !authorship.isEmpty()) {
			result += " <cite>" + authorship + "</cite>";
		}
		return result;
	}

	public String nameAndAuthorText(final Taxon taxon) {
		return String.format("%s %s", taxonName(taxon), taxon.getScientificNameAuthorship());
	}

	public CharSequence nameAndAuthor(final Taxon taxon, final Options options) {
		return new Handlebars.SafeString(nameAndAuthorText(taxon));
	}

	public String taxonNameAndAuthorMarkup(final Taxon taxon) {
		return String.format("%s <small>%s</small>", taxonName(taxon), taxon.getScientificNameAuthorship());
	}

	public CharSequence taxonNameAndAuthor(final Taxon taxon, final Options options) {
		return new Handlebars.SafeString(taxonNameAndAuthorMarkup(taxon));
	}

	public String taxonLinkHtml(final Taxon taxon) {
		return taxonLinkWithLabel(taxon, nameAndAuthorText(taxon));
	}

	private String taxonLinkWithLabel(final Taxon taxon, final String label) {
		return String.format("<a href=\"/taxon/%s\">%s</a>", taxon.getIdentifier(), label);
	}

	public CharSequence taxonLink(final Taxon taxon, final Options options) {
		return new Handlebars.SafeString(
				taxonLinkWithLabel(taxon, options.param(0, nameAndAuthorText(taxon))));
	}

	public CharSequence taxonLinkWithoutAuthor(final Taxon taxon, final Options options) {
		var result = String.format("<a href=\"/taxon/%s\">%s</a>",
				taxon.getIdentifier(),
				taxonName(taxon));
		return new Handlebars.SafeString(result);
	}

	public String childRankText(Taxon taxon) {
		var index = Arrays.asList(Rank.LINNEAN_RANKS).indexOf(taxon.getTaxonRank());
		if(taxon.getTaxonRank() == Rank.FAMILY) {
			return "Genera";
		} else if(index == -1) {
			return "Unknown Rank";
		} else if(index == Rank.LINNEAN_RANKS.length - 1) {
			return "Infraspecifics";
		} else {
			return WordUtils.capitalizeFully(Rank.LINNEAN_RANKS[index+1].toString());
		}
	}

	public CharSequence childRank(Taxon taxon, Options options) {
		return childRankText(taxon);
	}
}