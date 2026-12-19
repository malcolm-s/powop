package org.powo.harvest.config;

import java.util.LinkedHashSet;

import org.powo.model.convert.DescriptionTypeConverter;
import org.powo.model.convert.DescriptionTypeSetConverter;
import org.powo.model.convert.EstablishmentMeansConverter;
import org.powo.model.convert.FileConverter;
import org.powo.model.convert.IsoDateTimeToStringConverter;
import org.powo.model.convert.LocationToStringConverter;
import org.powo.model.convert.MediaFormatConverter;
import org.powo.model.convert.MultimediaToImageConverter;
import org.powo.model.convert.NomenclaturalCodeConverter;
import org.powo.model.convert.NomenclaturalCodeToStringConverter;
import org.powo.model.convert.NomenclaturalStatusConverter;
import org.powo.model.convert.NomenclaturalStatusToStringConverter;
import org.powo.model.convert.OccurrenceStatusConverter;
import org.powo.model.convert.RankConverter;
import org.powo.model.convert.RankToStringConverter;
import org.powo.model.convert.ReferenceToStringConverter;
import org.powo.model.convert.ReferenceTypeConverter;
import org.powo.model.convert.StringToConceptTermConverter;
import org.powo.model.convert.StringToIsoDateTimeConverter;
import org.powo.model.convert.StringToLocationConverter;
import org.powo.model.convert.StringToMediaTypeConverter;
import org.powo.model.convert.TaxonomicStatusConverter;
import org.powo.model.convert.TaxonomicStatusToStringConverter;
import org.powo.model.convert.TypeStatusConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ConversionServiceFactoryBean;

@Configuration
public class HarvestConversionConfiguration {

	@Bean
	public ConversionServiceFactoryBean conversionService() {
		var converters = new LinkedHashSet<>();
		converters.add(new StringToIsoDateTimeConverter());
		converters.add(new IsoDateTimeToStringConverter());
		converters.add(new RankConverter());
		converters.add(new RankToStringConverter());
		converters.add(new EstablishmentMeansConverter());
		converters.add(new OccurrenceStatusConverter());
		converters.add(new NomenclaturalCodeConverter());
		converters.add(new NomenclaturalCodeToStringConverter());
		converters.add(new NomenclaturalStatusConverter());
		converters.add(new NomenclaturalStatusToStringConverter());
		converters.add(new ReferenceTypeConverter());
		converters.add(new TaxonomicStatusConverter());
		converters.add(new TaxonomicStatusToStringConverter());
		converters.add(new StringToLocationConverter());
		converters.add(new LocationToStringConverter());
		converters.add(new DescriptionTypeConverter());
		converters.add(new DescriptionTypeSetConverter());
		converters.add(new MediaFormatConverter());
		converters.add(new TypeStatusConverter());
		converters.add(new StringToConceptTermConverter());
		converters.add(new ReferenceToStringConverter());
		converters.add(new MultimediaToImageConverter());
		converters.add(new StringToMediaTypeConverter());
		converters.add(new FileConverter());

		var conversionService = new ConversionServiceFactoryBean();
		conversionService.setConverters(converters);
		return conversionService;
	}
}
