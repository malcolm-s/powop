package org.powo.portal.view.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.powo.model.Taxon;
import org.gbif.ecat.voc.Rank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class NameHelperTest {

	private Taxon taxon;
	private NameHelper helper;

	@BeforeEach
	public void setUp() {
		taxon = new Taxon();
		taxon.setIdentifier("urn:lsid:ipni.org:names:1-1");
		taxon.setScientificName("Aralidiaceae");
		taxon.setScientificNameAuthorship("Philipson & B.C.Stone");
		taxon.setTaxonRank(Rank.FAMILY);
		helper = new NameHelper();
	}

	@Test
	public void testNameAndAuthor() {
		assertEquals("<em lang='la'>Aralidiaceae</em> Philipson & B.C.Stone", helper.nameAndAuthorText(taxon));
		assertEquals("<em lang='la'>Aralidiaceae</em> <small>Philipson & B.C.Stone</small>",
				helper.taxonNameAndAuthorMarkup(taxon));
	}

	@Test
	public void testLink() {
		assertEquals(
				"<a href=\"/taxon/urn:lsid:ipni.org:names:1-1\"><em lang='la'>Aralidiaceae</em> Philipson & B.C.Stone</a>",
				helper.taxonLinkHtml(taxon));
		assertEquals(
				"<a href=\"/taxon/urn:lsid:ipni.org:names:1-1\"><em lang='la'>Aralidiaceae</em></a>",
				helper.taxonLinkWithoutAuthor(taxon));
	}

	@Test
	public void testChildRank() {
		assertEquals("Genera", helper.childRankText(taxon));
	}
}
