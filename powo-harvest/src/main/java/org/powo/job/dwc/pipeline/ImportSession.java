package org.powo.job.dwc.pipeline;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import jakarta.validation.Validator;

import org.powo.job.dwc.exception.InvalidValuesException;
import org.powo.job.dwc.exception.WrongAuthorityException;
import org.powo.model.Base;
import org.powo.model.BaseData;
import org.powo.model.Image;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.constants.RecordType;
import org.powo.model.exception.NotFoundException;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.powo.persistence.repository.ImageRepository;
import org.powo.persistence.repository.OrganisationRepository;
import org.powo.persistence.repository.ReferenceRepository;
import org.powo.persistence.repository.ResourceRepository;
import org.powo.persistence.repository.TaxonRepository;
import org.springframework.batch.core.listener.ChunkListener;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepExecution;

/**
 * Per-step state shared by processors: source, resource, line number and
 * per-chunk caches.
 */
public class ImportSession implements ChunkListener {

	private final StepExecution stepExecution;

	private final OrganisationRepository organisationRepository;

	private final ResourceRepository resourceRepository;

	private final TaxonRepository taxonRepository;

	private final ReferenceRepository referenceRepository;

	private final ImageRepository imageRepository;

	private final Validator validator;

	private final boolean skipUnmodified;

	private final Map<Class<?>, Map<String, Object>> chunkCache = new HashMap<>();

	private Organisation source;

	private Resource resource;

	private boolean resourceLoaded;

	private long lineNumber;

	public ImportSession(StepExecution stepExecution, OrganisationRepository organisationRepository,
			ResourceRepository resourceRepository, TaxonRepository taxonRepository,
			ReferenceRepository referenceRepository, ImageRepository imageRepository, Validator validator) {
		this.stepExecution = stepExecution;
		this.organisationRepository = organisationRepository;
		this.resourceRepository = resourceRepository;
		this.taxonRepository = taxonRepository;
		this.referenceRepository = referenceRepository;
		this.imageRepository = imageRepository;
		this.validator = validator;
		var value = jobParameter("skip.unmodified");
		this.skipUnmodified = value == null || Boolean.parseBoolean(value);
	}

	@Override
	public void beforeChunk(ChunkContext context) {
		lineNumber = stepExecution.getReadCount() + stepExecution.getReadSkipCount();
		chunkCache.clear();
	}

	public long nextLineNumber() {
		lineNumber++;
		return lineNumber;
	}

	public long lineNumber() {
		return lineNumber;
	}

	public long readCount() {
		return stepExecution.getReadCount();
	}

	public Organisation source() {
		if (source == null) {
			var sourceName = jobParameter("authority.name");
			source = organisationRepository.findByIdentifier(sourceName)
					.orElseThrow(() -> new NotFoundException(Organisation.class, sourceName));
		}
		return source;
	}

	public Resource resource() {
		if (!resourceLoaded) {
			var identifier = jobParameter("resource.identifier");
			resource = identifier == null ? null : resourceRepository.findByIdentifier(identifier).orElse(null);
			resourceLoaded = true;
		}
		return resource;
	}

	public Taxon taxon(String identifier) {
		if (identifier == null) {
			return null;
		}
		return taxonRepository.findByIdentifier(identifier).orElse(null);
	}

	public Taxon taxonNoFlush(String identifier) {
		if (identifier == null) {
			return null;
		}
		return taxonRepository.findByIdentifierNoFlush(identifier).orElse(null);
	}

	public void checkAuthority(RecordType recordType, Base record, Organisation authority) {
		if (!source().getIdentifier().equals(authority.getIdentifier())) {
			throw new WrongAuthorityException(
					"Expected content at line " + lineNumber() + " to belong to " + source().getIdentifier()
							+ " but found content belonging to " + authority.getIdentifier(),
					recordType, lineNumber());
		}
	}

	public boolean isUnmodified(BaseData persisted, BaseData incoming) {
		return skipUnmodified && persisted.getModified() != null && incoming.getModified() != null
				&& !persisted.getModified().isBefore(incoming.getModified());
	}

	public void copyCommonFields(BaseData persisted, BaseData incoming) {
		persisted.setAccessRights(incoming.getAccessRights());
		persisted.setCreated(incoming.getCreated());
		persisted.setLicense(incoming.getLicense());
		persisted.setModified(incoming.getModified());
		persisted.setRights(incoming.getRights());
		persisted.setRightsHolder(incoming.getRightsHolder());
	}

	public void validate(BaseData record) {
		var violations = validator.validate(record);
		if (violations.isEmpty()) {
			return;
		}
		var message = new StringBuilder(record.getClass() + " has " + violations.size() + " constraint violations:");
		for (var violation : violations) {
			message.append(violation.getPropertyPath()).append(" ").append(violation.getMessage());
		}
		throw new InvalidValuesException(message.toString(), RecordType.forClass(record.getClass()), readCount());
	}

	public Object lookup(Class<?> type, String key) {
		var objects = chunkCache.get(type);
		return objects == null ? null : objects.get(key);
	}

	public void store(Class<?> type, String key, Object value) {
		chunkCache.computeIfAbsent(type, ignored -> new HashMap<>()).put(key, value);
	}

	public Reference resolveReference(String identifier) {
		if (identifier == null || identifier.trim().isEmpty()) {
			return null;
		}
		var cached = (Reference) lookup(Reference.class, identifier);
		if (cached != null) {
			return cached;
		}
		var reference = referenceRepository.findByIdentifier(identifier).orElse(null);
		if (reference == null) {
			reference = new Reference();
			reference.setIdentifier(identifier);
			reference.setAuthority(source());
		}
		store(Reference.class, identifier, reference);
		return reference;
	}

	public Image resolveImage(String identifier) {
		if (identifier == null || identifier.trim().isEmpty()) {
			return null;
		}
		var cached = (Image) lookup(Image.class, identifier);
		if (cached != null) {
			return cached;
		}
		var image = imageRepository.findByIdentifier(identifier).orElse(null);
		if (image == null) {
			image = new Image();
			image.setIdentifier(identifier);
			image.setAuthority(source());
		}
		store(Image.class, identifier, image);
		return image;
	}

	public void replaceReferences(Set<Reference> target, Collection<Reference> incoming) {
		var values = new ArrayList<>(incoming);
		target.clear();
		for (var value : values) {
			var reference = resolveReference(value.getIdentifier());
			if (reference != null) {
				target.add(reference);
			}
		}
	}

	private String jobParameter(String key) {
		var execution = stepExecution.getJobExecution();
		if (execution == null || execution.getJobParameters() == null) {
			return null;
		}
		return execution.getJobParameters().getString(key);
	}

}
