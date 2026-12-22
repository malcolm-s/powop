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

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.stereotype.Component;
import jakarta.validation.Validator;
import org.powo.persistence.repository.TaxonRepository;
import org.powo.api.TaxonService;
import org.powo.api.ResourceService;
import org.powo.api.OrganisationService;
import org.powo.job.dwc.exception.CannotFindRecordException;
import org.powo.job.dwc.exception.NoIdentifierException;
import org.powo.job.dwc.read.DarwinCoreProcessor;
import org.powo.model.Taxon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component("taxonLinkingProcessor")
@StepScope
public class LinkingProcessor extends DarwinCoreProcessor<Taxon> {
	private Logger logger = LoggerFactory.getLogger(LinkingProcessor.class);

	/**
	 * We use a repository query with flush mode COMMIT here rather than {@link TaxonService} so that
	 * changes to the taxon are not immediately flushed.
	 */
	private final TaxonRepository taxonRepository;

	public LinkingProcessor(final OrganisationService organisationService, final Validator validator,
			final TaxonService taxonService, final ResourceService resourceService,
			final TaxonRepository taxonRepository) {
		super(organisationService, validator, taxonService, resourceService);
		this.taxonRepository = taxonRepository;
	}

	@Override
	public Taxon doProcess(Taxon taxon) throws Exception {
		if (taxon.getIdentifier() == null || taxon.getIdentifier().isEmpty()) {
			throw new NoIdentifierException(taxon);
		}
		var persistedTaxon = taxonRepository.findByIdentifierWithCommitFlush(taxon.getIdentifier()).orElse(null);

		if (persistedTaxon == null) {
			throw new CannotFindRecordException(taxon.getIdentifier());
		}

		linkRecords(taxon, persistedTaxon);

		persistedTaxon.setCreated(taxon.getCreated());
		persistedTaxon.setModified(taxon.getModified());
		persistedTaxon.setTaxonomicStatus(taxon.getTaxonomicStatus());
		persistedTaxon.setAuthority(getSource());
		persistedTaxon.addAuthorityToTaxonAndRelatedTaxa(getSource());
		persistedTaxon.setClazz(taxon.getClazz());
		persistedTaxon.setBibliographicCitation(taxon.getBibliographicCitation());

		return persistedTaxon;
	}

	private Taxon linkRecords(Taxon taxon, Taxon persistedTaxon) throws Exception {
		if (taxon.getParentNameUsage() != null) {
			logger.debug("setting {} as a child of {}",  taxon.getIdentifier(), taxon.getParentNameUsage().getIdentifier());
			var parentIdentifier = taxon.getParentNameUsage().getIdentifier();
			persistedTaxon.setParentNameUsage(
					taxonRepository.findByIdentifierWithCommitFlush(parentIdentifier).orElse(null));
		} else {
			logger.debug("clearing parent name usage of {} ", persistedTaxon.getIdentifications());
			persistedTaxon.setParentNameUsage(null);
		}

		if (taxon.getAcceptedNameUsage() != null) {
			logger.debug("setting {} as a synonym of {}", taxon.getIdentifier(), taxon.getAcceptedNameUsage().getIdentifier());
			var acceptedIdentifier = taxon.getAcceptedNameUsage().getIdentifier();
			persistedTaxon.setAcceptedNameUsage(
					taxonRepository.findByIdentifierWithCommitFlush(acceptedIdentifier).orElse(null));
		} else {
			logger.debug("clearing accepted name usage of {} ", persistedTaxon.getIdentifications());
			persistedTaxon.setAcceptedNameUsage(null);
		}

		if (taxon.getOriginalNameUsage() != null) {
			logger.debug("setting {} as an orginal name of {}", taxon.getIdentifier(),
					taxon.getOriginalNameUsage().getIdentifier());
			var originalIdentifier = taxon.getOriginalNameUsage().getIdentifier();
			persistedTaxon.setOriginalNameUsage(
					taxonRepository.findByIdentifierWithCommitFlush(originalIdentifier).orElse(null));
		} else {
			logger.debug("clearing original name usage of {} ", persistedTaxon.getIdentifications());
			persistedTaxon.setOriginalNameUsage(null);
		}

		return taxon;
	}

}