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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.easymock.EasyMock;
import org.hibernate.proxy.HibernateProxy;
import org.hibernate.proxy.LazyInitializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.model.Annotation;

/**
 *
 * @author ben
 *
 */
public class BaseTest {

	/**
	 *
	 */
	private Annotation b1;

	/**
	 *
	 */
	private Annotation b2;

	/**
	 *
	 */
	private Object b3;

	/**
	 *
	 */
	@BeforeEach
	public final void setUp() {
		b1 = new Annotation();
		b2 = new Annotation();

	}

	/**
	 * Root Cause of http://build.e-monocot.org/bugzilla/show_bug.cgi?id=262
	 * Unexpected Taxon Exception in DwC Harvesting even though the taxon is
	 * expected. If both identifiers are null (and if both primary keys are
	 * null) equals is false.
	 */
	@Test
	public final void testEqualsWithNullIdentifiers() {
		b2.setIdentifier(null);
		b1.setIdentifier(null);
		assertFalse(b1.equals(b2), "Equals should return false");
	}

	/**
	 * Another problem with
	 * http://build.e-monocot.org/bugzilla/show_bug.cgi?id=262 Unexpected Taxon
	 * Exception in DwC Harvesting even though the taxon is expected. Comparing
	 * HibernateProxies with non-proxies means you can't use o1.getClass() ==
	 * o2.getClass().
	 * @throws Exception if there is a problem
	 */
	@Test
	public final void testEqualsWithHibernateProxies() throws Exception {
		b2.setIdentifier("test");
		b2.setId(1L);
		b1.setIdentifier("test");
		b1.setId(1L);

		var implementation = new Annotation();
		implementation.setIdentifier("test");
		implementation.setId(1L);

		LazyInitializer initializer = EasyMock.createMock(LazyInitializer.class);
		EasyMock.expect(initializer.getImplementation())
				.andReturn(implementation);
		EasyMock.replay(initializer);

		ProxyAnnotation proxy = new ProxyAnnotation(initializer);
		proxy.setIdentifier("test");
		proxy.setId(1L);

		assertTrue(b1.equals(proxy), "Equals should return true");
		EasyMock.verify(initializer);
	}

	private static class ProxyAnnotation extends Annotation implements HibernateProxy {

		private static final long serialVersionUID = 1L;

		private final LazyInitializer initializer;

		ProxyAnnotation(LazyInitializer initializer) {
			this.initializer = initializer;
		}

		@Override
		public Object writeReplace() {
			return this;
		}

		@Override
		public LazyInitializer getHibernateLazyInitializer() {
			return initializer;
		}
	}
}
