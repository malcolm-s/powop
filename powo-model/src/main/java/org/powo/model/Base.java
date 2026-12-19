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
package org.powo.model;

import java.io.Serializable;
import java.util.Objects;

import javax.persistence.MappedSuperclass;

import org.hibernate.proxy.HibernateProxyHelper;

import lombok.Getter;
import lombok.Setter;

import com.fasterxml.jackson.annotation.JsonIgnore;

@MappedSuperclass
@Getter
@Setter
public abstract class Base implements Serializable, Identifiable, SecuredObject {

	private static final long serialVersionUID = 4778611345983453363L;

	protected String identifier;

	@Override
	public boolean equals(Object other) {
		// check for self-comparison
		if (this == other) {
			return true;
		}
		if (other == null) {
			return false;
		}
		// Only works when classes are instantiated
		if (other.getClass().equals(this.getClass())) {
			return equalsByBaseFields((Base) other);
		}
		if (HibernateProxyHelper.getClassWithoutInitializingProxy(other).equals(this.getClass())) {
			// Case to check when proxies are involved
			return equalsByIdentifier((Identifiable) other);
		}
		return false;
	}

	private boolean equalsByBaseFields(Base base) {
		if (this.getIdentifier() == null && base.getIdentifier() == null) {
			return this.getId() != null && base.getId() != null
					&& Objects.equals(this.getId(), base.getId());
		}
		return Objects.equals(this.identifier, base.identifier);
	}

	private boolean equalsByIdentifier(Identifiable base) {
		if (this.getIdentifier() == null && base.getIdentifier() == null) {
			return false;
		}
		return Objects.equals(this.identifier, base.getIdentifier());
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.identifier);
	}

	@JsonIgnore
	public String getIdentifier() {
		return identifier;
	}

}
