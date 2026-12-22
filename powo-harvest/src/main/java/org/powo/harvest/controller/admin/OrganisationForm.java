package org.powo.harvest.controller.admin;

import jakarta.validation.constraints.NotEmpty;

import org.powo.model.registry.Organisation;

import lombok.Getter;
import lombok.Setter;

/**
 * Form data for creating and editing an organisation.
 */
@Getter
@Setter
public class OrganisationForm {

	private String identifier = "";

	@NotEmpty
	private String title = "";

	@NotEmpty
	private String abbreviation = "";

	private String description = "";

	private String bibliographicCitation = "";

	private String subject = "";

	public static OrganisationForm from(final Organisation organisation) {
		var form = new OrganisationForm();
		form.setIdentifier(organisation.getIdentifier() == null ? "" : organisation.getIdentifier());
		form.setTitle(nullToEmpty(organisation.getTitle()));
		form.setAbbreviation(nullToEmpty(organisation.getAbbreviation()));
		form.setDescription(nullToEmpty(organisation.getDescription()));
		form.setBibliographicCitation(nullToEmpty(organisation.getBibliographicCitation()));
		form.setSubject(nullToEmpty(organisation.getSubject()));
		return form;
	}

	private static String nullToEmpty(final String value) {
		return value == null ? "" : value;
	}
}
