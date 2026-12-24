package org.powo.job.dwc.pipeline;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.powo.model.BaseData;

/**
 * Registry of all files imported by the harvest job.
 */
public final class ImportDefinitions {

	private final Map<String, ImportDefinition<?>> byStep;

	private final List<ImportDefinition<?>> all;

	private final List<ImportDefinition<?>> extensions;

	public ImportDefinitions(List<ImportDefinition<?>> definitions) {
		var stepMap = new LinkedHashMap<String, ImportDefinition<?>>();
		var extensionList = new ArrayList<ImportDefinition<?>>();
		for (var definition : definitions) {
			if (stepMap.put(definition.stepName(), definition) != null) {
				throw new IllegalArgumentException("Duplicate step definition: " + definition.stepName());
			}
			if (definition.isExtension()) {
				extensionList.add(definition);
			}
		}
		extensionList.sort(Comparator.comparingInt(ImportDefinition::order));
		this.byStep = stepMap;
		this.all = List.copyOf(definitions);
		this.extensions = List.copyOf(extensionList);
	}

	public ImportDefinition<?> forStep(String stepName) {
		var definition = byStep.get(stepName);
		if (definition == null) {
			throw new IllegalArgumentException("No import definition for step: " + stepName);
		}
		return definition;
	}

	public List<ImportDefinition<?>> all() {
		return all;
	}

	public List<ImportDefinition<?>> extensions() {
		return extensions;
	}

	@SuppressWarnings("unchecked")
	public ImportProcessor processorFor(String stepName, ImportSession session) {
		var definition = (ImportDefinition<BaseData>) forStep(stepName);
		return new ImportProcessor(definition.processor(session));
	}

}
