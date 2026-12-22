package org.powo.harvest.service;

import org.powo.api.OrganisationService;
import org.powo.model.ConfigurationExport;
import org.powo.model.registry.Organisation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves an exported configuration to an empty database.
 */
@Service
public class ConfigurationService {

	private final OrganisationService organisationService;

	public ConfigurationService(final OrganisationService organisationService) {
		this.organisationService = organisationService;
	}

	@Transactional
	public void importConfiguration(final ConfigurationExport conf) {
		if (conf == null || conf.getOrganisations() == null) {
			throw new IllegalArgumentException("Configuration has no organisations");
		}
		for (Organisation organisation : conf.getOrganisations()) {
			// jackson doesn't set back references when deserialising so it must be done manually
			if (organisation.getResources() != null) {
				organisation.getResources().forEach(resource -> resource.setOrganisation(organisation));
			}
			organisationService.save(organisation);
		}
	}
}
