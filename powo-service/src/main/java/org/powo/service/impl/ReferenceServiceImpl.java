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

import org.powo.api.ReferenceService;
import org.powo.model.Reference;
import org.powo.persistence.repository.ReferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferenceServiceImpl extends ServiceImpl<Reference, ReferenceRepository>
		implements ReferenceService {

	public ReferenceServiceImpl(ReferenceRepository repository) {
		super(repository, Reference.class);
	}

	@Override
	@Transactional(readOnly = true)
	public Reference findByBibliographicCitation(final String bibliographicCitation) {
		return repository.findByBibliographicCitation(bibliographicCitation).orElse(null);
	}
}
