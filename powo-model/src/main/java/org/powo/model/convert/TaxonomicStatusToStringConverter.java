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
package org.powo.model.convert;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.powo.model.constants.TaxonomicStatus;
import org.springframework.core.convert.converter.Converter;

public class TaxonomicStatusToStringConverter implements Converter<TaxonomicStatus, String> {

	private static final Map<TaxonomicStatus, String> LABELS_BY_STATUS = createLabelMap();

	private static Map<TaxonomicStatus, String> createLabelMap() {
		Map<TaxonomicStatus, String> labelsByStatus = new HashMap<>();
		labelsByStatus.put(TaxonomicStatus.Accepted, "accepted");
		labelsByStatus.put(TaxonomicStatus.PartiallyAccepted, "partiallyAccepted");
		labelsByStatus.put(TaxonomicStatus.DeterminationSynonym, "determinationSynonym");
		labelsByStatus.put(TaxonomicStatus.Doubtful, "doubtful");
		labelsByStatus.put(TaxonomicStatus.Heterotypic_Synonym, "heterotypicSynonym");
		labelsByStatus.put(TaxonomicStatus.Homotypic_Synonym, "homotypicSynonym");
		labelsByStatus.put(TaxonomicStatus.IntermediateRankSynonym, "intermediateRankSynonym");
		labelsByStatus.put(TaxonomicStatus.Misapplied, "misapplied");
		labelsByStatus.put(TaxonomicStatus.Proparte_Synonym, "proParteSynonym");
		return Collections.unmodifiableMap(labelsByStatus);
	}

	@Override
	public String convert(TaxonomicStatus value) {
		if(value == null) {
			return null;
		}
		return LABELS_BY_STATUS.getOrDefault(value, "synonym");
	}

}
