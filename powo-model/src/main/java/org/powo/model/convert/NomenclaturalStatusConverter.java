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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.converter.Converter;

public class NomenclaturalStatusConverter implements Converter<String, NomenclaturalStatus> {

	Logger logger = LoggerFactory.getLogger(NomenclaturalStatusConverter.class);

	private static final Map<String, NomenclaturalStatus> STATUS_BY_KEY = createStatusMap();

	private static Map<String, NomenclaturalStatus> createStatusMap() {
		Map<String, NomenclaturalStatus> statusByKey = new HashMap<>();
		statusByKey.put("abortivum", NomenclaturalStatus.Nomen_Abortivum);
		statusByKey.put("alternativum", NomenclaturalStatus.Alternative);
		statusByKey.put("ambigua", NomenclaturalStatus.Ambiguous);
		statusByKey.put("available", NomenclaturalStatus.Available);
		statusByKey.put("combinatio", NomenclaturalStatus.New_Combination);
		statusByKey.put("confusum", NomenclaturalStatus.Confused);
		statusByKey.put("conservandum", NomenclaturalStatus.Conserved);
		statusByKey.put("conservandumProp", NomenclaturalStatus.Conserved_Proposed);
		statusByKey.put("correctum", null);
		statusByKey.put("dubimum", NomenclaturalStatus.Doubtful);
		statusByKey.put("illegitimum", NomenclaturalStatus.Illegitimate);
		statusByKey.put("invalidum", NomenclaturalStatus.Invalid);
		statusByKey.put("legitimate", NomenclaturalStatus.Legitimate);
		statusByKey.put("negatum", NomenclaturalStatus.Denied);
		statusByKey.put("novum", NomenclaturalStatus.Novum);
		statusByKey.put("nudum", NomenclaturalStatus.Nudum);
		statusByKey.put("nullum", null);
		statusByKey.put("oblitum", NomenclaturalStatus.Forgotten);
		statusByKey.put("oppressa", NomenclaturalStatus.Opus_Utique_Oppressa);
		statusByKey.put("orthographia", NomenclaturalStatus.Orthographic_Variant);
		statusByKey.put("protectum", NomenclaturalStatus.Protected);
		statusByKey.put("provisorium", NomenclaturalStatus.Provisional);
		statusByKey.put("rejiciendum", NomenclaturalStatus.Rejected);
		statusByKey.put("rejiciendumProp", NomenclaturalStatus.Rejected_Proposed);
		statusByKey.put("rejiciendumUtique", NomenclaturalStatus.Utique_Rejected);
		statusByKey.put("rejiciendumUtiqueProp", NomenclaturalStatus.Utique_Rejected_Proposed);
		statusByKey.put("subnudum", NomenclaturalStatus.Subnudum);
		statusByKey.put("superfluum", NomenclaturalStatus.Superfluous);
		statusByKey.put("valid", NomenclaturalStatus.Valid);
		return Collections.unmodifiableMap(statusByKey);
	}

	@Override
	public NomenclaturalStatus convert(String source) {
		logger.debug("Converting " + source);
		if(source == null || source.trim().isEmpty()) {
			logger.debug("Returning null");
			return null;
		}
		String key = source.toLowerCase();
		if(STATUS_BY_KEY.containsKey(key)) {
			return STATUS_BY_KEY.get(key);
		}
		return NomenclaturalStatus.valueOf(source);
	}

}
