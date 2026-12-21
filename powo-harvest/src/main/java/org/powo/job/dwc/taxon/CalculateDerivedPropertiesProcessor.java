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
package org.powo.job.dwc.taxon;

import org.gbif.ecat.voc.Rank;
import org.powo.api.TaxonService;
import org.powo.model.Taxon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

@Component
@StepScope
public class CalculateDerivedPropertiesProcessor implements
ItemProcessor<Long, Taxon> {

	private static Logger logger = LoggerFactory.getLogger(CalculateDerivedPropertiesProcessor.class);

	private final TaxonService taxonService;

	public CalculateDerivedPropertiesProcessor(final TaxonService taxonService) {
		this.taxonService = taxonService;
	}

	@Override
	public Taxon process(Long id) throws Exception {
		Taxon taxon = taxonService.load(id, "taxon-page");

		applyOwnRank(taxon, taxon.getTaxonRank(), taxon.getScientificName());
		applyOwnRankRemaining(taxon, taxon.getTaxonRank(), taxon.getScientificName());
		for (Taxon higher : taxon.getHigherClassification()) {
			applyHigherRank(taxon, higher.getTaxonRank(), higher.getScientificName());
			applyHigherRankRemaining(taxon, higher.getTaxonRank(), higher.getScientificName());
		}
		return taxon;
	}

	private void applyOwnRank(Taxon taxon, Rank rank, String scientificName) {
		if (rank == null) {
			return;
		}
		switch (rank) {
		case FAMILY:
			if (taxon.getFamily() == null) {
				taxon.setFamily(scientificName);
			}
			break;
		case ORDER:
			if (taxon.getOrder() == null) {
				taxon.setOrder(scientificName);
			}
			break;
		case Subfamily:
			if (taxon.getSubfamily() == null) {
				taxon.setSubfamily(scientificName);
			}
			break;
		default:
			break;
		}
	}

	private void applyOwnRankRemaining(Taxon taxon, Rank rank, String scientificName) {
		if (rank == null) {
			return;
		}
		switch (rank) {
		case SUBGENUS:
			if (taxon.getSubgenus() == null) {
				taxon.setSubgenus(scientificName);
			}
			break;
		case Subtribe:
			if (taxon.getSubtribe() == null) {
				taxon.setSubtribe(scientificName);
			}
			break;
		case Tribe:
			if (taxon.getTribe() == null) {
				taxon.setTribe(scientificName);
			}
			break;
		default:
			break;
		}
	}

	private void applyHigherRank(Taxon taxon, Rank rank, String scientificName) {
		if (rank == null) {
			return;
		}
		switch (rank) {
		case FAMILY:
			if (taxon.getFamily() == null) {
				taxon.setFamily(scientificName);
			}
			break;
		case ORDER:
			if (taxon.getOrder() == null) {
				taxon.setOrder(scientificName);
			}
			break;
		case Subfamily:
			if (taxon.getSubfamily() == null) {
				taxon.setSubfamily(scientificName);
			}
			break;
		default:
			break;
		}
	}

	private void applyHigherRankRemaining(Taxon taxon, Rank rank, String scientificName) {
		if (rank == null) {
			return;
		}
		switch (rank) {
		case Subtribe:
			if (taxon.getSubtribe() == null) {
				taxon.setSubtribe(scientificName);
			}
			break;
		case Tribe:
			if (taxon.getTribe() == null) {
				taxon.setTribe(scientificName);
			}
			break;
		default:
			break;
		}
	}

}
