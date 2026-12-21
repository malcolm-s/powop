package org.powo.model;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.SequenceGenerator;

import org.hibernate.annotations.Cascade;
import org.hibernate.annotations.CascadeType;
import org.hibernate.annotations.SQLRestriction;
import org.joda.time.DateTime;
import org.powo.model.hibernate.JodaDateTimeConverter;

/**
 * @see http://tdwg.github.io/dwc/terms/index.htm#Identification
 */
@Entity
public class Identification extends OwnedEntity {

	private static final long serialVersionUID = -5101558921584538122L;

	private Set<Annotation> annotations = new HashSet<>();

	private DateTime dateIdentified;

	private Long id;

	private String identificationQualifier;

	private String identificationReferences;

	private String identificationRemarks;

	private String identificationVerificationStatus;

	private String identifiedBy;

	private Taxon taxon;

	private String typeStatus;

	@Override
	@OneToMany(fetch = FetchType.LAZY, orphanRemoval = true)
	@JoinColumn(name = "annotatedObjId")
	@SQLRestriction("annotatedObjType = 'Identification'")
	@Cascade({ CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE })
	public Set<Annotation> getAnnotations() {
		return annotations;
	}

	@Convert(converter = JodaDateTimeConverter.class)
	public DateTime getDateIdentified() {
		return dateIdentified;
	}

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "identificationSequenceGenerator")
	@SequenceGenerator(name = "identificationSequenceGenerator", allocationSize = 1000, sequenceName = "seq_identification")
	public Long getId() {
		return id;
	}

	public String getIdentificationQualifier() {
		return identificationQualifier;
	}

	public String getIdentificationReferences() {
		return identificationReferences;
	}

	public String getIdentificationRemarks() {
		return identificationRemarks;
	}

	public String getIdentificationVerificationStatus() {
		return identificationVerificationStatus;
	}

	public String getIdentifiedBy() {
		return identifiedBy;
	}

	@ManyToOne(fetch = FetchType.LAZY)
	public Taxon getTaxon() {
		return taxon;
	}

	public String getTypeStatus() {
		return typeStatus;
	}

	@Override
	public void setAnnotations(Set<Annotation> annotations) {
		this.annotations = annotations;
	}

	public void setDateIdentified(DateTime dateIdentified) {
		this.dateIdentified = dateIdentified;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public void setIdentificationQualifier(String identificationQualifier) {
		this.identificationQualifier = identificationQualifier;
	}

	public void setIdentificationReferences(String identificationReferences) {
		this.identificationReferences = identificationReferences;
	}

	public void setIdentificationRemarks(String identificationRemarks) {
		this.identificationRemarks = identificationRemarks;
	}

	public void setIdentificationVerificationStatus(String status) {
		this.identificationVerificationStatus = status;
	}

	public void setIdentifiedBy(String identifiedBy) {
		this.identifiedBy = identifiedBy;
	}

	@Override
	public void setTaxon(Taxon taxon) {
		this.taxon = taxon;
	}

	public void setTypeStatus(String typeStatus) {
		this.typeStatus = typeStatus;
	}
}
