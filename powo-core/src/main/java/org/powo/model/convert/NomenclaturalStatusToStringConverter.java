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

import org.gbif.ecat.voc.NomenclaturalStatus;
import org.springframework.core.convert.converter.Converter;

public class NomenclaturalStatusToStringConverter implements
Converter<NomenclaturalStatus, String> {

	private static final Map<NomenclaturalStatus, String> LABELS_BY_STATUS = createLabelMap();

	private static Map<NomenclaturalStatus, String> createLabelMap() {
		Map<NomenclaturalStatus, String> labelsByStatus = new HashMap<>();
		labelsByStatus.put(NomenclaturalStatus.Nomen_Abortivum, "abortivum");
		labelsByStatus.put(NomenclaturalStatus.Alternative, "alternativum");
		labelsByStatus.put(NomenclaturalStatus.Ambiguous, "ambigua");
		labelsByStatus.put(NomenclaturalStatus.Available, "available");
		labelsByStatus.put(NomenclaturalStatus.New_Combination, "combinatio");
		labelsByStatus.put(NomenclaturalStatus.Confused, "confusum");
		labelsByStatus.put(NomenclaturalStatus.Conserved, "conservandum");
		labelsByStatus.put(NomenclaturalStatus.Conserved_Proposed, "conservandumProp");
		labelsByStatus.put(NomenclaturalStatus.Doubtful, "dubimum");
		labelsByStatus.put(NomenclaturalStatus.Illegitimate, "illegitimum");
		labelsByStatus.put(NomenclaturalStatus.Invalid, "invalidum");
		labelsByStatus.put(NomenclaturalStatus.Legitimate, "legitimate");
		labelsByStatus.put(NomenclaturalStatus.Denied, "negatum");
		labelsByStatus.put(NomenclaturalStatus.Novum, "novum");
		labelsByStatus.put(NomenclaturalStatus.Nudum, "nudum");
		labelsByStatus.put(NomenclaturalStatus.Forgotten, "oblitum");
		labelsByStatus.put(NomenclaturalStatus.Opus_Utique_Oppressa, "oppressa");
		labelsByStatus.put(NomenclaturalStatus.Orthographic_Variant, "orthographia");
		labelsByStatus.put(NomenclaturalStatus.Protected, "protectum");
		labelsByStatus.put(NomenclaturalStatus.Provisional, "provisorium");
		labelsByStatus.put(NomenclaturalStatus.Rejected, "rejiciendum");
		labelsByStatus.put(NomenclaturalStatus.Rejected_Proposed, "rejiciendumProp");
		labelsByStatus.put(NomenclaturalStatus.Utique_Rejected, "rejiciendumUtique");
		labelsByStatus.put(NomenclaturalStatus.Utique_Rejected_Proposed, "rejiciendumUtiqueProp");
		labelsByStatus.put(NomenclaturalStatus.Subnudum, "subnudum");
		labelsByStatus.put(NomenclaturalStatus.Superfluous, "superfluum");
		labelsByStatus.put(NomenclaturalStatus.Valid, "valid");
		return Collections.unmodifiableMap(labelsByStatus);
	}

	@Override
	public String convert(NomenclaturalStatus value) {
		if (value == null) {
			return null;
		}
		if (LABELS_BY_STATUS.containsKey(value)) {
			return LABELS_BY_STATUS.get(value);
		}
		return value.toString();
	}
}