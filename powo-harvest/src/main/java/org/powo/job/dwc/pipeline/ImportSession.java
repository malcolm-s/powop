package org.powo.job.dwc.pipeline;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.validation.Validator;

import org.powo.job.dwc.exception.DarwinCoreProcessingException;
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

	private final List<ReferenceLink> pendingReferenceLinks = new ArrayList<>();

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
		pendingReferenceLinks.clear();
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

	public boolean taxonExists(String identifier) {
		if (identifier == null) {
			return false;
		}
		return taxonRepository.findIdByIdentifier(identifier).isPresent();
	}

	public void addReferenceLink(String referenceIdentifier, String taxonIdentifier) {
		if (referenceIdentifier != null && taxonIdentifier != null) {
			pendingReferenceLinks.add(new ReferenceLink(referenceIdentifier, taxonIdentifier));
		}
	}

	public List<ReferenceLink> takeReferenceLinks() {
		var links = List.copyOf(pendingReferenceLinks);
		pendingReferenceLinks.clear();
		return links;
	}

	public void linkReference(ReferenceLink link) {
		referenceRepository.linkTaxon(link.referenceIdentifier(), link.taxonIdentifier());
	}

	public boolean hasImportedRows() {
		var execution = stepExecution.getJobExecution();
		if (execution == null) {
			return false;
		}
		return execution.getStepExecutions().stream()
				.filter(step -> !stepExecution.getStepName().equals(step.getStepName()))
				.anyMatch(step -> step.getReadCount() > 0);
	}

	public void checkAuthority(RecordType recordType, Organisation authority) {
		if (!source().getIdentifier().equals(authority.getIdentifier())) {
			throw DarwinCoreProcessingException.wrongAuthority(
					"Expected content at line " + lineNumber() + " to belong to " + source().getIdentifier()
							+ " but found content belonging to " + authority.getIdentifier(),
					recordType, lineNumber());
		}
	}

	public boolean isUnmodified(BaseData persisted, CommonFields incoming) {
		return skipUnmodified && persisted.getModified() != null && incoming.getModified() != null
				&& !persisted.getModified().isBefore(incoming.getModified());
	}

	public void copyCommonFields(BaseData persisted, CommonFields incoming) {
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
		throw DarwinCoreProcessingException.invalidValues(message.toString(),
				RecordType.forClass(record.getClass()), readCount());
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

	public void replaceReferences(Set<Reference> target, Collection<String> identifiers) {
		var values = new ArrayList<>(identifiers);
		target.clear();
		for (var identifier : values) {
			var reference = resolveReference(identifier);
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
