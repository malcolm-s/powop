package org.powo.portal.json.v2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.powo.portal.view.Distributions;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.google.common.base.Joiner;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryCollection;
import org.locationtech.jts.geom.GeometryFactory;

import lombok.Getter;

import org.powo.model.Taxon;
import org.powo.model.constants.TaxonField;
import static org.powo.model.constants.TaxonField.descriptions;
import static org.powo.model.constants.TaxonField.distribution;

public final class TaxonResponse {

	private Taxon taxon;
	private List<TaxonField> outputFields;
	private ObjectMapper mapper = new ObjectMapper();

	@Getter
	private Map<String, Object> output;

	public TaxonResponse(Taxon taxon, List<TaxonField> outputFields) {
		this.taxon = taxon;
		this.outputFields = outputFields != null ? outputFields : new ArrayList<>(0);
		buildOutput();
	}

	public TaxonResponse(Taxon taxon) {
		this(taxon, new ArrayList<>(0));
	}

	private void buildOutput() {
		output = mapper.convertValue(taxon, new TypeReference<Map<String, Object>>(){});
		for(var field : outputFields) {
			prepareField(field);
		}
	}

	private void prepareField(TaxonField field) {
		switch(field) {
		case descriptions:
			var desc = new Descriptions(taxon);
			if (!desc.isEmpty()) {
				output.put(descriptions.toString(), desc);
			}
			break;
		case distribution:
			if (!taxon.getDistribution().isEmpty()) {
				output.put(distribution.toString(), new Distributions(taxon));
				output.put("distributionEnvelope", getDistributionEnvelope());
			}
			break;
		default:
			break;
		}
	}

	public Coordinate[] getDistributionEnvelope() {
		if (taxon == null) {
			return null;
		}

		var list = new ArrayList<Geometry>(taxon.getDistribution().size());
		for (var d : taxon.getDistribution()) {
			list.add(d.getLocation().getEnvelope());
		}

		var geometryCollection = new GeometryCollection(
				list.toArray(new Geometry[list.size()]), new GeometryFactory());
		return geometryCollection.getEnvelope().getCoordinates();
	}


	public String toString() {
		return Joiner.on("\r").withKeyValueSeparator("=").join(output);
	}
}
