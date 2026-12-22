package org.powo.harvest.controller;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

import org.powo.api.OrganisationService;
import org.powo.harvest.export.mixins.OrganisationExportMixin;
import org.powo.harvest.export.mixins.ResourceExportMixin;
import org.powo.harvest.service.ConfigurationService;
import org.powo.model.ConfigurationExport;
import org.powo.model.registry.Organisation;
import org.powo.model.registry.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.core.JacksonException;
import tools.jackson.core.PrettyPrinter;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping(path = "/api/1/data")
public class DataReloadController {

	private final PrettyPrinter printer = new DefaultPrettyPrinter(
			Separators.createDefaultInstance()
					.withObjectNameValueSpacing(Separators.Spacing.NONE)
					.withObjectEntrySpacing(Separators.Spacing.NONE))
			.withArrayIndenter(DefaultIndenter.SYSTEM_LINEFEED_INSTANCE);

	private final ObjectMapper mapper = JsonMapper.builder()
			.addMixIn(Organisation.class, OrganisationExportMixin.class)
			.addMixIn(Resource.class, ResourceExportMixin.class)
			.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
			.build();

	private final OrganisationService organisationService;

	private final ConfigurationService configurationService;

	public DataReloadController(
			final OrganisationService organisationService,
			final ConfigurationService configurationService) {
		this.organisationService = organisationService;
		this.configurationService = configurationService;
	}

	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public void exportConfiguration(HttpServletResponse response) throws IOException {
		ConfigurationExport export = ConfigurationExport.builder()
				.organisations(organisationService.list())
				.build();

		var conf = mapper.writer().with(printer).writeValueAsString(export);
		response.setContentType("application/json;charset=utf-8");
		response.setHeader("Content-Disposition", "attachment; filename=\"powo-configuration.json\"");
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentLength(conf.length());

		response.getWriter().print(conf);
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> importConfiguration(@RequestBody ConfigurationExport conf, BindingResult result)
			throws JacksonException {
		try {
			configurationService.importConfiguration(conf);
			return new ResponseEntity<>(mapper.writeValueAsString(conf), HttpStatus.CREATED);
		} catch (DataIntegrityViolationException e) {
			String response = "{\"error\":\"Configuration already loaded into database. "
					+ "This is designed to load an empty database\"}";
			return new ResponseEntity<>(response, HttpStatus.OK);
		}
	}
}
