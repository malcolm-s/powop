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
package org.powo.harvest.common;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.apache.http.Header;
import org.apache.http.HttpEntity;
import org.apache.http.HttpHost;
import org.apache.http.HttpResponse;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.HttpClient;
import org.apache.http.client.HttpResponseException;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.DateUtils;
import org.apache.http.entity.BufferedHttpEntity;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.DefaultProxyRoutePlanner;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryListener;
import org.springframework.retry.backoff.FixedBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;

import com.google.common.base.Strings;

@Component
public class GetResourceClient {

	static final int BUFFER = 2048;

	private Logger logger = LoggerFactory.getLogger(GetResourceClient.class);

	private HttpClient httpClient;

	private String proxyHost;

	private Integer proxyPort;

	private Long backoffPeriod = 3000L;

	private int retryAttempts = 3;

	private RetryListener[] retryListeners = new RetryListener[] {};

	public void setRetryListeners(RetryListener[] retryListeners) {
		this.retryListeners = retryListeners;
	}

	public void setBackoffPeriod(Long backoffPeriod) {
		this.backoffPeriod = backoffPeriod;
	}

	public void setRetryAttempts(int retryAttempts) {
		this.retryAttempts = retryAttempts;
	}

	/**
	 *
	 * @param newProxyHost Set the proxy host
	 */
	public final void setProxyHost(final String newProxyHost) {
		this.proxyHost = newProxyHost;
	}

	/**
	 *
	 * @param newProxyPort Set the proxy port
	 */
	public final void setProxyPort(final String newProxyPort) {
		if (newProxyPort != null && !newProxyPort.isEmpty()) {
			try {
				this.proxyPort = Integer.decode(newProxyPort);
			} catch (NumberFormatException nfe) {
				logger.warn(nfe.getMessage());
			}
		}
	}

	/**
	 *
	 * @param newHttpClient Set the http client instance to use.
	 */
	public final void setHttpClient(final HttpClient newHttpClient) {
		this.httpClient = newHttpClient;
	}

	/**
	 * Executes a HTTP GET request with the If-Modified-Since header set to
	 * dateLastHarvested. If the resource has not been modified then the
	 * Source may respond with the HTTP status 304 NOT MODIFIED, in which
	 * case the method will return an ExitStatus with an exit code 'NOT_MODIFIED'
	 * and the job will terminate.
	 *
	 * If the resource has been modified, the client will save the response in a
	 * document specified in temporaryFileName and will an ExitStatus with an
	 * exit code 'COMPLETE'.
	 * @param resource
	 *            The endpoint (uri) being harvested.
	 * @param temporaryFileName
	 *            The name of the temporary file to store the response in
	 * @param ifModifiedSince
	 *            The dateTime when this Source was last harvested.
	 * @param authorityName
	 *            The name of the Source being harvested.
	 *
	 * @return An exit status indicating that the step was completed, failed, or
	 *         if the Source responded with a 304 NOT MODIFIED response
	 *         indicating that no records have been modified
	 */
	public final ExitStatus getResource(final String resource, final String temporaryFileName,
			final String ifModifiedSince) {
		prepareHttpClient();
		return getWithRetry(new RetryCallback<ExitStatus, Exception>() {

			@Override
			public ExitStatus doWithRetry(RetryContext context) throws Exception {
				return getResourceOnce(resource, temporaryFileName, ifModifiedSince);
			}

		});
	}

	private ExitStatus getResourceOnce(final String resource, final String temporaryFileName,
			final String ifModifiedSince) throws Exception {
		InputStreamReader inputStreamReader = null;
		OutputStreamWriter outputStreamWriter = null;

		var httpGet = new HttpGet(resource);
		setIfModifiedSince(httpGet, ifModifiedSince);

		try {
			HttpResponse httpResponse = httpClient.execute(httpGet);

			switch (httpResponse.getStatusLine().getStatusCode()) {
			case HttpURLConnection.HTTP_NOT_MODIFIED:
				return new ExitStatus("NOT_MODIFIED");
			case HttpURLConnection.HTTP_OK:
				HttpEntity entity = httpResponse.getEntity();
				if (entity != null) {
					inputStreamReader = new InputStreamReader(
							new BufferedInputStream(entity.getContent()), "UTF-8");
					outputStreamWriter = new OutputStreamWriter(
							new BufferedOutputStream(new FileOutputStream(new File(temporaryFileName))),
							"UTF-8");
					copyChars(inputStreamReader, outputStreamWriter);
					outputStreamWriter.flush();
					outputStreamWriter.close();
					inputStreamReader.close();
				} else {
					throw nullEntity(httpResponse);
				}
				return ExitStatus.COMPLETED;
			default:
				logUnexpectedStatus(httpResponse, resource);
				EntityUtils.consumeQuietly(httpResponse.getEntity());
				throw unexpectedStatus(httpResponse, resource);
			}

		} catch (ClientProtocolException cpe) {
			logClientProtocolException(resource, cpe);
			throw cpe;
		} catch (IOException ioe) {
			logger.error("Input Output Exception getting document "
					+ resource + " " + ioe.getLocalizedMessage(), ioe);
			throw ioe;
		} finally {
			httpGet.releaseConnection();
			closeCharStreams(inputStreamReader, outputStreamWriter, resource);
		}
	}

	/**
	 * Executes a HTTP GET request with the If-Modified-Since header set to
	 * dateLastHarvested. If the resource has not been modified then the
	 * Source may respond with the HTTP status 304 NOT MODIFIED, in which
	 * case the method will return an ExitStatus with an exit code 'NOT
	 * MODIFIED' and the job will terminate.
	 *
	 * If the resource has been modified, the client will save the response in a
	 * document specified in temporaryFileName and will an ExitStatus with an
	 * exit code 'COMPLETE'.
	 *
	 * @param resource
	 *            The endpoint (uri) being harvested.
	 * @param temporaryFileName
	 *            The name of the temporary file to store the response in
	 * @param ifModifiedSince
	 *            The dateTime when this Source was last harvested.
	 * @return An exit status indicating that the step was completed, failed, or
	 *         if the Source responded with a 304 NOT MODIFIED response
	 *         indicating that no records have been modified
	 */
	public final ExitStatus getBinaryResource(final String resource, final String temporaryFileName,
			final String ifModifiedSince) {
		prepareHttpClient();
		return getWithRetry(new RetryCallback<ExitStatus, Exception>() {

			@Override
			public ExitStatus doWithRetry(RetryContext context) throws Exception {
				return getBinaryResourceOnce(resource, temporaryFileName, ifModifiedSince);
			}
		});
	}

	private ExitStatus getBinaryResourceOnce(final String resource, final String temporaryFileName,
			final String ifModifiedSince) throws Exception {
		BufferedInputStream bufferedInputStream = null;
		BufferedOutputStream bufferedOutputStream = null;

		var httpGet = new HttpGet(resource.replace(" ", "%20"));
		setIfModifiedSince(httpGet, ifModifiedSince);

		try {
			HttpResponse httpResponse = httpClient.execute(httpGet);

			switch (httpResponse.getStatusLine().getStatusCode()) {
			case HttpURLConnection.HTTP_NOT_MODIFIED:
				return new ExitStatus("NOT_MODIFIED");
			case HttpURLConnection.HTTP_OK:
				HttpEntity entity = httpResponse.getEntity();
				if (entity != null) {
					bufferedInputStream = new BufferedInputStream(entity.getContent());
					bufferedOutputStream = new BufferedOutputStream(
							new FileOutputStream(new File(temporaryFileName)));
					copyBytes(bufferedInputStream, bufferedOutputStream);
					bufferedOutputStream.flush();
					bufferedOutputStream.close();
					bufferedInputStream.close();
				} else {
					throw nullEntity(httpResponse);
				}
				return ExitStatus.COMPLETED;
			default:
				logUnexpectedStatus(httpResponse, resource);
				logResponseBody(httpResponse);
				httpGet.abort();
				throw unexpectedStatus(httpResponse, resource);
			}

		} catch (ClientProtocolException cpe) {
			logClientProtocolException(resource, cpe);
			throw cpe;
		} catch (IOException ioe) {
			logger.error("Input Output Exception getting document "
					+ resource + " " + ioe.getLocalizedMessage());
			throw ioe;
		} finally {
			httpGet.releaseConnection();
			closeBinaryStreams(bufferedInputStream, bufferedOutputStream, resource);
		}
	}

	public ExitStatus postBody(final String authorityURI, final Map<String, String> params,
			final StringBuffer response, final Map<String, String> responseHeaders) {
		prepareHttpClient();
		return getWithRetry(new RetryCallback<ExitStatus, Exception>() {

			@Override
			public ExitStatus doWithRetry(RetryContext context) throws Exception {
				return postBodyOnce(authorityURI, response, responseHeaders);
			}
		});
	}

	private ExitStatus postBodyOnce(final String authorityURI, final StringBuffer response,
			final Map<String, String> responseHeaders) throws Exception {
		InputStreamReader reader = null;

		var httpPost = new HttpPost(authorityURI.replace(" ", "%20"));

		try {
			HttpResponse httpResponse = httpClient.execute(httpPost);

			switch (httpResponse.getStatusLine().getStatusCode()) {
			case HttpURLConnection.HTTP_CREATED:
			case HttpURLConnection.HTTP_OK:
				for (Header header : httpResponse.getAllHeaders()) {
					responseHeaders.put(header.getName(), header.getValue());
				}
				HttpEntity entity = httpResponse.getEntity();
				if (entity != null) {
					var bufferedEntity = new BufferedHttpEntity(httpResponse.getEntity());
					reader = new InputStreamReader(bufferedEntity.getContent(), StandardCharsets.UTF_8);
					readChars(reader, response);
				} else {
					throw nullEntity(httpResponse);
				}
				return ExitStatus.COMPLETED;
			default:
				logUnexpectedStatus(httpResponse, authorityURI);
				logResponseBody(httpResponse);
				httpPost.abort();
				throw unexpectedStatus(httpResponse, authorityURI);
			}
		} catch (ClientProtocolException cpe) {
			logClientProtocolException(authorityURI, cpe);
			throw cpe;
		} catch (IOException ioe) {
			logger.error("Input Output Exception getting document "
					+ authorityURI + " " + ioe.getLocalizedMessage(), ioe);
			throw ioe;
		} finally {
			httpPost.releaseConnection();
			closeReader(reader, authorityURI);
		}
	}

	private void setIfModifiedSince(HttpGet httpGet, String ifModifiedSince) {
		if (!Strings.isNullOrEmpty(ifModifiedSince)) {
			httpGet.setHeader("If-Modified-Since",
					DateUtils.formatDate(new Date(Long.parseLong(ifModifiedSince))));
		}
	}

	private void copyChars(InputStreamReader reader, OutputStreamWriter writer) throws IOException {
		int count;
		char[] data = new char[BUFFER];
		while ((count = reader.read(data, 0, BUFFER)) != -1) {
			writer.write(data, 0, count);
		}
	}

	private void readChars(InputStreamReader reader, StringBuffer buffer) throws IOException {
		int count;
		char[] content = new char[BUFFER];
		while ((count = reader.read(content, 0, BUFFER)) != -1) {
			buffer.append(content);
		}
	}

	private void copyBytes(BufferedInputStream inputStream, BufferedOutputStream outputStream)
			throws IOException {
		int count;
		byte[] data = new byte[BUFFER];
		while ((count = inputStream.read(data, 0, BUFFER)) != -1) {
			outputStream.write(data, 0, count);
		}
	}

	private void closeCharStreams(InputStreamReader inputStreamReader,
			OutputStreamWriter outputStreamWriter, String resource) {
		if (inputStreamReader != null) {
			try {
				inputStreamReader.close();
			} catch (IOException ioe) {
				logger.error("Input Output Exception closing inputStream for "
						+ resource + " " + ioe.getLocalizedMessage(), ioe);
			}
		}
		if (outputStreamWriter != null) {
			try {
				outputStreamWriter.close();
			} catch (IOException ioe) {
				logger.error("Input Output Exception closing outputStream for "
						+ resource + " " + ioe.getLocalizedMessage(), ioe);
			}
		}
	}

	private void closeBinaryStreams(BufferedInputStream inputStream, BufferedOutputStream outputStream,
			String resource) {
		if (inputStream != null) {
			try {
				inputStream.close();
			} catch (IOException ioe) {
				logger.error("Input Output Exception closing inputStream for "
						+ resource + " " + ioe.getLocalizedMessage());
			}
		}
		if (outputStream != null) {
			try {
				outputStream.close();
			} catch (IOException ioe) {
				logger.error("Input Output Exception closing outputStream for "
						+ resource + " " + ioe.getLocalizedMessage());
			}
		}
	}

	private void closeReader(InputStreamReader reader, String authorityURI) {
		if (reader != null) {
			try {
				reader.close();
			} catch (IOException ioe) {
				logger.error("Input Output Exception closing inputStream for "
						+ authorityURI + " " + ioe.getLocalizedMessage(), ioe);
			}
		}
	}

	private IOException nullEntity(HttpResponse httpResponse) {
		String message = "Server returned " + httpResponse.getStatusLine() + " but HttpEntity is null";
		logger.warn(message);
		return new IOException(message);
	}

	private void logUnexpectedStatus(HttpResponse httpResponse, String resource) {
		logger.warn("Server returned unexpected status code "
				+ httpResponse.getStatusLine() + " for document " + resource);
		// This is not an error in this application but a server side error
	}

	private IOException unexpectedStatus(HttpResponse httpResponse, String resource) {
		return new IOException("Server returned unexpected status code "
				+ httpResponse.getStatusLine() + " for document " + resource);
	}

	private void logResponseBody(HttpResponse httpResponse) throws IOException {
		var bufferedEntity = new BufferedHttpEntity(httpResponse.getEntity());
		var stringBuffer = new StringBuffer();
		try (var reader = new InputStreamReader(bufferedEntity.getContent(), StandardCharsets.UTF_8)) {
			readChars(reader, stringBuffer);
		}
		logger.warn("Server Response was: " + stringBuffer.toString());
	}

	private void logClientProtocolException(String resource, ClientProtocolException cpe) {
		if (cpe instanceof HttpResponseException) {
			HttpResponseException hre = (HttpResponseException) cpe;
			logger.error("HttpResponse Exception getting document "
					+ resource + " " + hre.getMessage()
					+ " with status code " + hre.getStatusCode());
		} else {
			logger.error("Client Protocol Exception getting document "
					+ resource + " " + cpe.getMessage());
		}
	}

	public void prepareHttpClient() {
		HttpClientBuilder builder = HttpClients.custom();
		if (proxyHost != null && proxyPort != null) {
			var proxy = new HttpHost(proxyHost, proxyPort);
			builder.setRoutePlanner(new DefaultProxyRoutePlanner(proxy));
		}

		builder.setUserAgent("org.powo.ws.GetResourceClient");
		httpClient = builder.build();
	}

	public ExitStatus getWithRetry(RetryCallback<ExitStatus, Exception> callback) {
		var retryTemplate = new RetryTemplate();
		var backOffPolicy = new FixedBackOffPolicy();
		var retryableExceptions = new HashMap<Class<? extends Throwable>, Boolean>();
		retryableExceptions.put(ClientProtocolException.class, Boolean.TRUE);
		retryableExceptions.put(IOException.class, Boolean.TRUE);

		var retryPolicy = new SimpleRetryPolicy(retryAttempts, retryableExceptions);
		backOffPolicy.setBackOffPeriod(backoffPeriod);

		retryTemplate.setListeners(retryListeners);
		retryTemplate.setBackOffPolicy(backOffPolicy);
		retryTemplate.setRetryPolicy(retryPolicy);

		try {
			return retryTemplate.execute(callback);
		} catch (Exception e) {
			logger.error("Retry processing failed " + e.getMessage());
			return ExitStatus.FAILED;
		}
	}
}
