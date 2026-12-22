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
package org.powo.model.registry;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.validation.constraints.NotNull;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.NaturalId;
import jakarta.validation.constraints.NotEmpty;
import org.hibernate.validator.constraints.URL;
import org.powo.model.Base;
import org.powo.model.constants.ContentType;
import org.powo.model.constants.TaxonMode;
import org.powo.model.marshall.json.OrganisationDeserialiser;
import org.powo.model.marshall.json.OrganisationSerializer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * A harvest unit. A resource belongs to one organisation and defines the
 * archive to harvest and the options for that harvest.
 */
@Entity
@Getter
@Setter
@JsonInclude(Include.NON_NULL)
@JsonPropertyOrder(alphabetic=true)
@ToString(exclude = "organisation")
@Builder
@AllArgsConstructor
public class Resource extends Base {

	private static final long serialVersionUID = 5676965857186600965L;

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "resourceSequenceGenerator")
	@SequenceGenerator(name = "resourceSequenceGenerator", allocationSize = 1000, sequenceName = "seq_resource")
	private Long id;

	@URL
	@NotEmpty
	private String uri;

	@NotNull
	@JsonSerialize(using = OrganisationSerializer.class)
	@JsonDeserialize(using = OrganisationDeserialiser.class)
	@ManyToOne(fetch = FetchType.LAZY)
	private Organisation organisation;

	@NotEmpty
	private String title;

	@NotNull
	@Enumerated(value = EnumType.STRING)
	@Builder.Default
	private TaxonMode taxonMode = TaxonMode.NONE;

	private String imagePrefix;

	@Builder.Default
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "resource_skipped_content_types", joinColumns = @JoinColumn(name = "resource_id"))
	@Column(name = "content_type")
	@Enumerated(value = EnumType.STRING)
	@Fetch(FetchMode.SELECT)
	private Set<ContentType> skippedContentTypes = new HashSet<>();

	public Resource() {
		setIdentifier(UUID.randomUUID().toString());
		setTaxonMode(TaxonMode.NONE);
		setSkippedContentTypes(new HashSet<>());
	}

	@Override
	@NotEmpty
	@NaturalId
	@JsonIgnore(false)
	public String getIdentifier() {
		return identifier;
	}
}
