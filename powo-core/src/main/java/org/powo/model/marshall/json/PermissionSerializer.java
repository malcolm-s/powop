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
package org.powo.model.marshall.json;

import org.powo.model.convert.PermissionToStringConverter;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.acls.model.Permission;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.SerializationContext;

/**
 *
 * @author ben
 *
 */
public class PermissionSerializer extends ValueSerializer<Permission> {

	/**
	 *
	 */
	private Converter<Permission,String> converter = new PermissionToStringConverter();

	@Override
	public final void serialize(final Permission permission,
			final JsonGenerator jsonGenerator,
			final SerializationContext serializerProvider) {
		try {
			jsonGenerator.writeString(converter.convert(permission));
		} catch (IllegalArgumentException iae) {
			throw DatabindException.from(jsonGenerator, iae.getMessage(), iae);
		}
	}

}
