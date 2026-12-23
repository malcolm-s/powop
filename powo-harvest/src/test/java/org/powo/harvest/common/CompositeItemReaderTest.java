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
package org.powo.harvest.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.springframework.core.convert.support.DefaultConversionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.powo.harvest.common.CompositeItemReader;
import org.springframework.batch.infrastructure.item.ItemReader;

/**
 * @author jk00kg
 *
 */
public class CompositeItemReaderTest {

	List<ItemReader<Object>> delegates;

	/**
	 * @throws java.lang.Exception
	 */
	private interface ObjectItemReader extends ItemReader<Object> {
	}

	@BeforeEach
	public void setUp() throws Exception {
		delegates = new ArrayList<>();
		for (var i = 0; i < 2; i++) {
			delegates.add(EasyMock.createMock(ObjectItemReader.class));
		}
	}

	/**
	 * @throws java.lang.Exception
	 */
	@AfterEach
	public void tearDown() throws Exception {
	}

	/**
	 * Test method for {@link org.powo.harvest.common.CompositeItemReader#read()}.
	 */
	@Test
	public void testRead() throws Exception {
		var mock1 = delegates.get(0);
		var mock2 = delegates.get(1);
		EasyMock.expect(mock1.read()).andReturn("from 1st delegate");
		EasyMock.expect(mock1.read()).andReturn("from 1st delegate");
		EasyMock.expect(mock1.read()).andReturn(null);
		EasyMock.expect(mock2.read()).andReturn("from 2nd delegate");
		EasyMock.expect(mock2.read()).andReturn(null);
		EasyMock.replay(mock1,mock2);
		var composite = new CompositeItemReader<Object>(Object.class, new DefaultConversionService());
		composite.setDelegates(delegates);

		for (int i = 1; i <= 2; i++) {
			assertEquals("from 1st delegate", composite.read(), "Read " + (i) + " should have returned an object");
		}
		assertEquals("from 2nd delegate", composite.read(), "Read 3 should have returned an object");
		assertNull(composite.read(), "There should be no more items to read");
	}

	private interface CharSequenceItemReader extends ItemReader<CharSequence> {
	}

	@Test
	public void testReadConvertsItemToTargetType() throws Exception {
		var mock = EasyMock.<CharSequenceItemReader>createMock(CharSequenceItemReader.class);
		EasyMock.expect(mock.read()).andReturn(new StringBuilder("from delegate"));
		EasyMock.expect(mock.read()).andReturn(null);
		EasyMock.replay(mock);
		var composite = new CompositeItemReader<CharSequence>(String.class, new DefaultConversionService());
		composite.setDelegates(new ArrayList<ItemReader<CharSequence>>(List.of(mock)));

		var item = composite.read();
		assertEquals("from delegate", item);
		assertEquals(String.class, item.getClass());
		assertNull(composite.read());
	}

	@Test
	public void testRejectsNullTargetType() {
		assertThrows(NullPointerException.class,
				() -> new CompositeItemReader<Object>(null, new DefaultConversionService()));
	}

	//Test case of a preceding delegate with no records but a later one does

}
