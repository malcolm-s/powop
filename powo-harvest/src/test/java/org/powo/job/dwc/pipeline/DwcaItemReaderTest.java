package org.powo.job.dwc.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.gbif.dwc.terms.DcTerm;
import org.gbif.dwc.terms.DwcTerm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.powo.job.dwc.description.DescriptionMapper;
import org.powo.job.dwc.description.DescriptionRecord;
import org.powo.model.constants.ContentType;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.file.DefaultBufferedReaderFactory;
import org.springframework.core.convert.support.DefaultConversionService;

public class DwcaItemReaderTest {

	private ImportDefinition<DescriptionRecord> definition() {
		return ImportDefinition.extension(ContentType.Description, "description", "processDescriptionFile", 1, 100,
				(conversionService, imagePrefix) -> new DescriptionMapper(conversionService),
				session -> record -> null);
	}

	private JobExecution jobExecution(String... parameters) {
		var builder = new JobParametersBuilder();
		for (var i = 0; i + 1 < parameters.length; i += 2) {
			builder.addString(parameters[i], parameters[i + 1]);
		}
		return new JobExecution(1L, new JobInstance(1L, "job"), builder.toJobParameters());
	}

	private void putMetadata(JobExecution execution, String prefix, String file) {
		var context = execution.getExecutionContext();
		context.put("dwca." + prefix + ".file", file);
		context.put("dwca." + prefix + ".fieldNames", new String[] {
				DwcTerm.taxonID.qualifiedName(),
				DcTerm.description.qualifiedName(),
				DcTerm.identifier.qualifiedName() });
		context.put("dwca." + prefix + ".defaultValues", new java.util.HashMap<String, String>());
		context.put("dwca." + prefix + ".encoding", "UTF-8");
		context.put("dwca." + prefix + ".ignoreHeaderLines", 0);
		context.put("dwca." + prefix + ".fieldsTerminatedBy", "\t");
		context.put("dwca." + prefix + ".fieldsEnclosedBy", '\u0000');
	}

	@Test
	public void testReadsRowsFromFile(@TempDir java.nio.file.Path directory) throws Exception {
		var file = directory.resolve("description.txt");
		Files.writeString(file, "urn:test:taxon:1\tFirst description\tdesc:1\n"
				+ "urn:test:taxon:2\tSecond description\tdesc:2\n", StandardCharsets.UTF_8);
		var execution = jobExecution();
		putMetadata(execution, "description", file.toString());
		var reader = DwcaItemReader.create(definition(), execution, new DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		reader.open(new ExecutionContext());
		var first = (DescriptionRecord) reader.read();
		assertEquals("urn:test:taxon:1", first.getTaxonIdentifier());
		assertEquals("First description", first.getDescription());
		assertEquals("desc:1", first.getIdentifier());
		var second = (DescriptionRecord) reader.read();
		assertEquals("desc:2", second.getIdentifier());
		assertNull(reader.read());
		reader.close();
	}

	@Test
	public void testMissingFileMetadataReturnsNoRecords(@TempDir java.nio.file.Path directory) throws Exception {
		var execution = jobExecution();
		var reader = DwcaItemReader.create(definition(), execution, new DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		reader.open(new ExecutionContext());
		assertNull(reader.read());
		reader.close();
	}

	@Test
	public void testSkippedModeReturnsNoRecords(@TempDir java.nio.file.Path directory) throws Exception {
		var file = directory.resolve("description.txt");
		Files.writeString(file, "urn:test:taxon:1\tIgnored\tdesc:1\n", StandardCharsets.UTF_8);
		var execution = jobExecution("description.processing.mode", "SKIP_DESCRIPTIONS");
		putMetadata(execution, "description", file.toString());
		var reader = DwcaItemReader.create(definition(), execution, new DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		reader.open(new ExecutionContext());
		assertNull(reader.read());
		reader.close();
	}

	@Test
	public void testMetadataErrorModeReturnsNoRecords(@TempDir java.nio.file.Path directory) throws Exception {
		var file = directory.resolve("description.txt");
		Files.writeString(file, "urn:test:taxon:1\tIgnored\tdesc:1\n", StandardCharsets.UTF_8);
		var execution = jobExecution("description.processing.mode", "IMPORT_DESCRIPTIONS");
		putMetadata(execution, "description", file.toString());
		execution.getExecutionContext().putString("description.processing.mode", "SKIP_WITH_ERROR");
		var reader = DwcaItemReader.create(definition(), execution, new DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		reader.open(new ExecutionContext());
		assertNull(reader.read());
		reader.close();
	}

	@Test
	public void testInlineDefaultValueUsedForEmptyField(@TempDir java.nio.file.Path directory) throws Exception {
		var file = directory.resolve("description.txt");
		Files.writeString(file, "urn:test:taxon:1\t\n", StandardCharsets.UTF_8);
		var execution = jobExecution();
		var context = execution.getExecutionContext();
		context.put("dwca.description.file", file.toString());
		context.put("dwca.description.fieldNames", new String[] {
				DwcTerm.taxonID.qualifiedName(),
				DcTerm.identifier.qualifiedName() + " default-identifier" });
		context.put("dwca.description.defaultValues", new java.util.HashMap<String, String>());
		context.put("dwca.description.encoding", "UTF-8");
		context.put("dwca.description.ignoreHeaderLines", 0);
		context.put("dwca.description.fieldsTerminatedBy", "\t");
		context.put("dwca.description.fieldsEnclosedBy", '\u0000');
		var reader = DwcaItemReader.create(definition(), execution, new DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		reader.open(new ExecutionContext());
		var description = (DescriptionRecord) reader.read();
		assertEquals("default-identifier", description.getIdentifier());
		assertTrue(description.getTaxonIdentifier().startsWith("urn:"));
		reader.close();
	}

	@Test
	public void testHeaderLinesAreSkipped(@TempDir java.nio.file.Path directory) throws Exception {
		var file = directory.resolve("description.txt");
		Files.writeString(file, "taxonID\tdescription\tidentifier\n"
				+ "urn:test:taxon:1\tFirst description\tdesc:1\n", StandardCharsets.UTF_8);
		var execution = jobExecution();
		putMetadata(execution, "description", file.toString());
		execution.getExecutionContext().put("dwca.description.ignoreHeaderLines", 1);
		var reader = DwcaItemReader.create(definition(), execution, new DefaultBufferedReaderFactory(),
				new DefaultConversionService());
		reader.open(new ExecutionContext());
		var description = (DescriptionRecord) reader.read();
		assertEquals("urn:test:taxon:1", description.getTaxonIdentifier());
		assertEquals("First description", description.getDescription());
		assertNull(reader.read());
		reader.close();
	}

	@Test
	public void testEveryExtensionIsDisabledByItsSkipMode(@TempDir java.nio.file.Path directory) throws Exception {
		var definitions = ImportDefinitionsTest.configuredDefinitions();
		for (var definition : definitions.extensions()) {
			var contentType = contentType(definition.jobParameter());
			assertNotNull(contentType, definition.jobParameter());
			var file = directory.resolve(definition.prefix() + ".txt");
			Files.writeString(file, "urn:test:taxon:1\tvalue\tid:1\n", StandardCharsets.UTF_8);
			var execution = jobExecution(contentType.getJobParameter(), contentType.getSkipMode());
			putMetadata(execution, definition.prefix(), file.toString());
			var reader = DwcaItemReader.create(definition, execution, new DefaultBufferedReaderFactory(),
					new DefaultConversionService());
			reader.open(new ExecutionContext());
			assertNull(reader.read(), definition.prefix() + " must be skipped");
			reader.close();
		}
	}

	private ContentType contentType(String jobParameter) {
		for (var contentType : ContentType.values()) {
			if (contentType.getJobParameter().equals(jobParameter)) {
				return contentType;
			}
		}
		return null;
	}

}
