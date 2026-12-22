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
package org.powo.job.common;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import org.joda.time.DateTime;
import org.joda.time.base.BaseDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.Test;
import org.powo.harvest.common.GetResourceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryListener;
import org.xml.sax.SAXException;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;

public class GetResourceClientIntegrationTest {

	private static final BaseDateTime PAST_DATETIME = new DateTime(2010, 11, 1, 9, 0, 0, 0);

	private static final int mockHttpPort = 8088;
	private final String mockHttpUrl = "http://localhost:" + mockHttpPort;

	@RegisterExtension
	static WireMockExtension wireMock = WireMockExtension.newInstance()
			.options(wireMockConfig().port(mockHttpPort))
			.configureStaticDsl(true)
			.build();

	private Logger logger = LoggerFactory.getLogger(GetResourceClientIntegrationTest.class);

	private GetResourceClient getResourceClient;

	@BeforeEach
	public final void setUp() throws IOException {
		getResourceClient = new GetResourceClient();
		stubFor(get(urlEqualTo("/dwc.zip"))
				.willReturn(aResponse()
						.withStatus(200)
						.withBodyFile("dwc.zip")));
	}

	/**
	 *
	 * @throws IOException
	 *             if a temporary file cannot be created or if there is a http
	 *             protocol error.
	 * @throws SAXException
	 *             if the content retrieved is not valid xml.
	 */
	@Test
	public final void testGetResourceSuccessfully() throws IOException,
	SAXException {
		File tempFile = File.createTempFile("test", "zip");
		tempFile.deleteOnExit();

		ExitStatus exitStatus = getResourceClient.getResource(mockHttpUrl + "/dwc.zip",
				tempFile.getAbsolutePath(),
				Long.toString(PAST_DATETIME.getMillis()));

		assertNotNull(exitStatus, "ExitStatus should not be null");
		assertEquals(ExitStatus.COMPLETED, exitStatus, "ExitStatus should be COMPLETED");
	}

	/**
	 * @throws IOException
	 *             if a temporary file cannot be created or if there is a http
	 *             protocol error.
	 */
	@Test
	public final void testGetResourceNotModified() throws IOException {
		stubFor(get(urlEqualTo("/dwc.zip"))
				.withHeader("If-Modified-Since", matching(".*"))
				.willReturn(aResponse().withStatus(304)));
		File tempFile = File.createTempFile("test", "zip");
		tempFile.deleteOnExit();

		ExitStatus exitStatus = getResourceClient.getResource(mockHttpUrl + "/dwc.zip",
				tempFile.getAbsolutePath(),
				Long.toString(new Date().getTime() - 60000L));

		assertNotNull(exitStatus, "ExitStatus should not be null");
		assertEquals("NOT_MODIFIED", exitStatus.getExitCode(), "ExitStatus should be NOT_MODIFIED");
	}

	/**
	 *
     @throws IOException
	 *             if a temporary file cannot be created or if there is a http
	 *             protocol error.
	 */
	@Test
	public final void testGetDocumentAnyOtherStatus() throws IOException {
		stubFor(get(urlEqualTo("/test.zip"))
				.willReturn(aResponse().withStatus(400)));
		AttemptCountingRetryListener retryListener = new AttemptCountingRetryListener();
		File tempFile = File.createTempFile("test", "zip");
		tempFile.deleteOnExit();
		getResourceClient.setRetryListeners(new RetryListener[] { retryListener });
		getResourceClient.setBackoffPeriod(10L);

		var exitStatus = getResourceClient.getResource(mockHttpUrl + "/test.zip",
						tempFile.getAbsolutePath(),
						Long.toString(new Date().getTime()));

		assertNotNull(exitStatus, "ExitStatus should not be null.");
		assertEquals(ExitStatus.FAILED, exitStatus, "ExitStatus should be FAILED.");
		assertEquals(3, retryListener.getErrors(), "There should be three retry attempts.");
	}

	class AttemptCountingRetryListener implements RetryListener {
		private int errors = 0;

		public int getErrors() {
			return errors;
		}

		@Override
		public <T, E extends Throwable> boolean open(RetryContext context, RetryCallback<T, E> callback) {
			return true;
		}

		@Override
		public <T, E extends Throwable> void close(RetryContext context, RetryCallback<T, E> callback, Throwable throwable) { }

		@Override
		public <T, E extends Throwable> void onError(RetryContext context, RetryCallback<T, E> callback, Throwable throwable) {
			logger.info("Got error number " + ++errors, throwable);
		}
	}
}
