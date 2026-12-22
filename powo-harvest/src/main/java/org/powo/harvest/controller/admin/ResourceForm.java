package org.powo.harvest.controller.admin;

import java.util.HashSet;
import java.util.Set;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import org.hibernate.validator.constraints.URL;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.registry.Resource;

import lombok.Getter;
import lombok.Setter;

/**
 * Form data for creating and editing a resource.
 */
@Getter
@Setter
public class ResourceForm {

	private String identifier = "";

	@NotEmpty
	private String title = "";

	@NotEmpty
	@URL
	private String uri = "";

	@NotNull
	private String organisation;

	@NotNull
	private TaxonMode taxonMode = TaxonMode.NONE;

	private String imagePrefix = "";

	private Set<ContentType> skippedContentTypes = new HashSet<>();

	public static ResourceForm from(final Resource resource) {
		var form = new ResourceForm();
		form.setIdentifier(resource.getIdentifier() == null ? "" : resource.getIdentifier());
		form.setTitle(resource.getTitle() == null ? "" : resource.getTitle());
		form.setUri(resource.getUri() == null ? "" : resource.getUri());
		form.setOrganisation(resource.getOrganisation() == null
				? null : resource.getOrganisation().getIdentifier());
		form.setTaxonMode(resource.getTaxonMode() == null ? TaxonMode.NONE : resource.getTaxonMode());
		form.setImagePrefix(resource.getImagePrefix() == null ? "" : resource.getImagePrefix());
		if (resource.getSkippedContentTypes() != null) {
			form.setSkippedContentTypes(new HashSet<>(resource.getSkippedContentTypes()));
		}
		return form;
	}

	public Set<ContentType> copySkippedContentTypes() {
		return skippedContentTypes == null ? new HashSet<>() : new HashSet<>(skippedContentTypes);
	}
}
