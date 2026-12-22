package org.powo.model.helpers;

import org.geotools.geometry.jts.JTSFactoryFinder;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.io.WKTWriter;

public final class GeometryHelper {

	private GeometryHelper() {
	}

	public static Point createPoint(Double longitude, Double latitude) {
		return JTSFactoryFinder.getGeometryFactory(null)
				.createPoint(new Coordinate(longitude, latitude));
	}

	public static String toWkt(Point point) {
		return new WKTWriter().write(point);
	}
}
