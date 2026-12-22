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
package org.powo.service.impl;

import java.util.List;

import org.powo.api.TaxonService;
import org.powo.model.Taxon;
import org.powo.model.constants.TaxonomicStatus;
import org.powo.pager.DefaultPageImpl;
import org.powo.pager.Page;
import org.powo.persistence.repository.TaxonRepository;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.ExampleMatcher.StringMatcher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaxonServiceImpl extends ServiceImpl<Taxon, TaxonRepository> implements TaxonService {

	public TaxonServiceImpl(TaxonRepository repository) {
		super(repository, Taxon.class);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Taxon> loadChildren(final String identifier, final Integer pageSize, final Integer pageNumber) {
		var pageable = pageSize == null ? Pageable.unpaged()
				: PageRequest.of(pageNumber == null ? 0 : pageNumber, pageSize);
		if (identifier == null) {
			return repository
					.findByParentNameUsageIsNullAndScientificNameIsNotNullAndTaxonomicStatusOrderByScientificName(
							TaxonomicStatus.Accepted, pageable);
		}
		return repository.findByParentNameUsageIdentifierOrderByScientificName(identifier, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Taxon> searchByExample(Taxon example, boolean ignoreCase, boolean useLike) {
		var matcher = ExampleMatcher.matching()
				.withIgnorePaths("id")
				.withIgnoreCase(ignoreCase)
				.withStringMatcher(useLike ? StringMatcher.CONTAINING : StringMatcher.EXACT);
		var results = repository.findAll(Example.of(example, matcher));
		return new DefaultPageImpl<>(results, 0, results.size());
	}
}
