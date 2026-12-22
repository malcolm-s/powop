package org.powo.job.dwc.taxon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.easymock.EasyMock;
import org.gbif.ecat.voc.Rank;
import org.junit.jupiter.api.Test;
import org.powo.api.TaxonService;
import org.powo.model.Taxon;

public class CalculateDerivedPropertiesProcessorTest {

	@Test
	public void ignoresNullRank() throws Exception {
		var taxon = taxon("Species", null);
		var service = EasyMock.<TaxonService>createMock(TaxonService.class);
		EasyMock.expect(service.load(1L)).andReturn(taxon);
		EasyMock.replay(service);
		var processor = new CalculateDerivedPropertiesProcessor(service);

		var result = processor.process(1L);

		assertNull(result.getFamily(), "Null rank should not derive family");
		assertNull(result.getOrder(), "Null rank should not derive order");
		EasyMock.verify(service);
	}

	@Test
	public void setsMissingOwnRankFields() throws Exception {
		var family = taxon("Fagaceae", Rank.FAMILY);
		var order = taxon("Rosales", Rank.ORDER);
		var subfamily = taxon("Rosoideae", Rank.Subfamily);
		var subgenus = taxon("Quercus", Rank.SUBGENUS);
		var tribe = taxon("Roseae", Rank.Tribe);
		var subtribe = taxon("Rosinae", Rank.Subtribe);
		var service = EasyMock.<TaxonService>createMock(TaxonService.class);
		EasyMock.expect(service.load(1L)).andReturn(family);
		EasyMock.expect(service.load(2L)).andReturn(order);
		EasyMock.expect(service.load(3L)).andReturn(subfamily);
		EasyMock.expect(service.load(4L)).andReturn(subgenus);
		EasyMock.expect(service.load(5L)).andReturn(tribe);
		EasyMock.expect(service.load(6L)).andReturn(subtribe);
		EasyMock.replay(service);
		var processor = new CalculateDerivedPropertiesProcessor(service);

		assertEquals("Fagaceae", processor.process(1L).getFamily());
		assertEquals("Rosales", processor.process(2L).getOrder());
		assertEquals("Rosoideae", processor.process(3L).getSubfamily());
		assertEquals("Quercus", processor.process(4L).getSubgenus());
		assertEquals("Roseae", processor.process(5L).getTribe());
		assertEquals("Rosinae", processor.process(6L).getSubtribe());
		EasyMock.verify(service);
	}

	@Test
	public void derivesMissingFieldsFromAncestorsAndKeepsExistingValues() throws Exception {
		var order = taxon("Rosales", Rank.ORDER);
		var family = taxon("Rosaceae", Rank.FAMILY);
		family.setParentNameUsage(order);
		var subfamily = taxon("Rosoideae", Rank.Subfamily);
		subfamily.setParentNameUsage(family);
		var tribe = taxon("Roseae", Rank.Tribe);
		tribe.setParentNameUsage(subfamily);
		var subtribe = taxon("Rosinae", Rank.Subtribe);
		subtribe.setParentNameUsage(tribe);
		var child = taxon("Rosa canina", Rank.SPECIES);
		child.setParentNameUsage(subtribe);
		child.setFamily("ExistingFamily");
		var service = EasyMock.<TaxonService>createMock(TaxonService.class);
		EasyMock.expect(service.load(1L)).andReturn(child);
		EasyMock.replay(service);
		var processor = new CalculateDerivedPropertiesProcessor(service);

		var result = processor.process(1L);

		assertEquals("ExistingFamily", result.getFamily(), "Existing family should not be overwritten");
		assertEquals("Rosales", result.getOrder(), "Order should be derived from ancestor");
		assertEquals("Rosoideae", result.getSubfamily(), "Subfamily should be derived from ancestor");
		assertEquals("Roseae", result.getTribe(), "Tribe should be derived from ancestor");
		assertEquals("Rosinae", result.getSubtribe(), "Subtribe should be derived from ancestor");
		EasyMock.verify(service);
	}

	private static Taxon taxon(String scientificName, Rank rank) {
		var taxon = new Taxon();
		taxon.setScientificName(scientificName);
		taxon.setTaxonRank(rank);
		return taxon;
	}
}
