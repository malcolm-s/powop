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
package org.powo.model.geography;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

import org.locationtech.spatial4j.context.jts.JtsSpatialContext;
import org.locationtech.spatial4j.context.jts.JtsSpatialContextFactory;
import org.locationtech.spatial4j.shape.Shape;
import org.locationtech.spatial4j.shape.jts.JtsGeometry;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.WKTReader;

public class JtsGeometryTest {

	private static Logger logger = LoggerFactory.getLogger(JtsGeometryTest.class);

	private ClassPathResource countriesResource = new ClassPathResource("org/emonocot/model/level3_simplified.txt");

	private ClassPathResource regionsResource = new ClassPathResource("org/emonocot/model/level2_simplified.txt");

	/**
	 * Simplfied AND, KRA, NFL, NOR and SCI using
	 * TopologyPreservingSimplifier.simplify(geom, 0.01)
	 *
	 * Skipped NGA
	 * @throws Exception
	 */
	@Test
	public void testCountries() throws Exception {
		JtsSpatialContextFactory factory = new JtsSpatialContextFactory();
		factory.geo = false;
		JtsSpatialContext ctx = new JtsSpatialContext(factory);
		SampleDataReader sampleDataReader = new SampleDataReader(countriesResource.getInputStream());
		WKTReader wktreader = new WKTReader();

		while(sampleDataReader.hasNext()) {
			SampleData sampleData = sampleDataReader.next();

			Geometry geom = wktreader.read(sampleData.shape);
			if(!geom.isValid()) {
				logger.warn(sampleData.name + " is not valid");
			}


			Shape shape = new JtsGeometry(geom, ctx, true, false);
		}
	}

	/**
	 * Simplfied 22, 30, 61 and 73 using
	 * TopologyPreservingSimplifier.simplify(geom, 0.01)
	 *
	 * Skipped 10, 41 and 72
	 * @throws Exception
	 */
	@Test
	public void testRegions() throws Exception {
		JtsSpatialContextFactory factory = new JtsSpatialContextFactory();
		factory.geo = false;
		JtsSpatialContext ctx = new JtsSpatialContext(factory);
		SampleDataReader sampleDataReader = new SampleDataReader(regionsResource.getInputStream());
		WKTReader wktreader = new WKTReader();

		while(sampleDataReader.hasNext()) {
			SampleData sampleData = sampleDataReader.next();

			Geometry geom = wktreader.read(sampleData.shape);
			if(!geom.isValid()) {
				logger.warn(sampleData.name + " is not valid");
			}

			Shape shape = new JtsGeometry(geom, ctx, true, false);
		}
	}

}
