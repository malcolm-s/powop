package org.powo.job.dwc.identification;

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.stereotype.Component;
import jakarta.validation.Validator;
import org.powo.api.IdentificationService;
import org.powo.api.TaxonService;
import org.powo.api.ResourceService;
import org.powo.api.OrganisationService;
import org.powo.job.dwc.read.OwnedEntityProcessor;
import org.powo.model.Identification;
import org.powo.model.constants.RecordType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component("identificationProcessor")
@StepScope
public class Processor extends OwnedEntityProcessor<Identification, IdentificationService> {

	@SuppressWarnings("unused")
	private Logger logger = LoggerFactory.getLogger(Processor.class);

	public Processor(final OrganisationService organisationService, final Validator validator,
			final TaxonService taxonService, final ResourceService resourceService, final IdentificationService service) {
		super(organisationService, validator, taxonService, resourceService, service);
	}

	@Override
	protected void doValidate(Identification t) throws Exception { }

	@Override
	protected void doCreate(Identification t) { }

	@Override
	protected void doUpdate(Identification persisted, Identification t) {
		persisted.setDateIdentified(t.getDateIdentified());
		persisted.setIdentificationQualifier(t.getIdentificationQualifier());
		persisted.setIdentificationReferences(t.getIdentificationReferences());
		persisted.setIdentificationRemarks(t.getIdentificationRemarks());
		persisted.setIdentificationVerificationStatus(t.getIdentificationVerificationStatus());
		persisted.setIdentifiedBy(t.getIdentifiedBy());
		persisted.setTypeStatus(t.getTypeStatus());
	}

	@Override
	protected RecordType getRecordType() {
		return RecordType.Identification;
	}
}
