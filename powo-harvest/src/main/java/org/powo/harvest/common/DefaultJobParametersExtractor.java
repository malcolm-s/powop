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

import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.step.job.JobParametersExtractor;
import org.springframework.batch.infrastructure.item.ExecutionContext;

public class DefaultJobParametersExtractor implements JobParametersExtractor {

	private Set<String> keys = new HashSet<String>();

	private boolean useAllParentParameters = true;

	/**
	 * The key names to pull out of the execution context or job parameters, if
	 * they exist. If a key doesn't exist in the execution context then the job
	 * parameters from the enclosing job execution are tried, and if there is
	 * nothing there either then no parameter is extracted. Key names ending
	 * with <code>(long)</code>, <code>(int)</code>, <code>(double)</code>,
	 * <code>(date)</code> or <code>(string)</code> will be assumed to refer to
	 * values of the respective type and assigned to job parameters accordingly
	 * (there will be an error if they are not of the right type). Without a
	 * special suffix in that form a parameter is assumed to be of type String.
	 *
	 * @param keys the keys to set
	 */
	public void setKeys(String[] keys) {
		this.keys = new HashSet<String>(Arrays.asList(keys));
	}


	@Override
	public JobParameters getJobParameters(Job job, StepExecution stepExecution) {
		JobParametersBuilder builder = new JobParametersBuilder();
		var jobParameters = stepExecution.getJobExecution().getJobParameters();
		ExecutionContext stepExecutionContext = stepExecution.getExecutionContext();
		ExecutionContext jobExecutionContext = stepExecution.getJobExecution().getExecutionContext();
		if (useAllParentParameters) {
			for (var parameter : jobParameters) {
				builder.addJobParameter(parameter);
			}
		}
		for (String key : keys) {
			addParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		}
		return builder.toJobParameters();
	}

	private void addParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		if (key.endsWith("(long)")) {
			addLongParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		} else if (key.endsWith("(int)")) {
			addIntParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		} else if (key.endsWith("(double)")) {
			addDoubleParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		} else if (key.endsWith("(string)")) {
			addStringParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		} else if (key.endsWith("(date)")) {
			addDateParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		} else if (key.endsWith("(array)")) {
			addArrayParameter(builder, key, jobExecutionContext, stepExecutionContext);
		} else {
			addDefaultParameter(builder, key, jobParameters, jobExecutionContext, stepExecutionContext);
		}
	}

	private void addLongParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		key = key.replace("(long)", "");
		if (jobExecutionContext.containsKey(key)) {
			builder.addLong(key, jobExecutionContext.getLong(key));
		}
		if (stepExecutionContext.containsKey(key)) {
			builder.addLong(key, stepExecutionContext.getLong(key));
		} else {
			var parameter = jobParameters.getParameter(key);
			if (parameter != null) {
				builder.addLong(key, (Long) parameter.value());
			}
		}
	}

	private void addIntParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		key = key.replace("(int)", "");
		if (jobExecutionContext.containsKey(key)) {
			builder.addLong(key, (long) jobExecutionContext.getInt(key));
		}
		if (stepExecutionContext.containsKey(key)) {
			builder.addLong(key, (long) stepExecutionContext.getInt(key));
		} else {
			var parameter = jobParameters.getParameter(key);
			if (parameter != null) {
				builder.addLong(key, (Long) parameter.value());
			}
		}
	}

	private void addDoubleParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		key = key.replace("(double)", "");
		if (jobExecutionContext.containsKey(key)) {
			builder.addDouble(key, jobExecutionContext.getDouble(key));
		}
		if (stepExecutionContext.containsKey(key)) {
			builder.addDouble(key, stepExecutionContext.getDouble(key));
		} else {
			var parameter = jobParameters.getParameter(key);
			if (parameter != null) {
				builder.addDouble(key, (Double) parameter.value());
			}
		}
	}

	private void addStringParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		key = key.replace("(string)", "");
		if (jobExecutionContext.containsKey(key)) {
			builder.addString(key, jobExecutionContext.getString(key));
		}
		if (stepExecutionContext.containsKey(key)) {
			builder.addString(key, stepExecutionContext.getString(key));
		} else {
			var parameter = jobParameters.getParameter(key);
			if (parameter != null) {
				builder.addString(key, (String) parameter.value());
			}
		}
	}

	private void addDateParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		key = key.replace("(date)", "");
		if (jobExecutionContext.containsKey(key)) {
			Date value = (Date) jobExecutionContext.get(key);
			if (value != null) {
				builder.addDate(key, value);
			}
		}
		if (stepExecutionContext.containsKey(key)) {
			Date value = (Date) stepExecutionContext.get(key);
			if (value != null) {
				builder.addDate(key, value);
			}
		} else {
			var parameter = jobParameters.getParameter(key);
			if (parameter != null) {
				builder.addDate(key, (Date) parameter.value());
			}
		}
	}

	private void addArrayParameter(JobParametersBuilder builder, String key,
			ExecutionContext jobExecutionContext, ExecutionContext stepExecutionContext) {
		key = key.replace("(array)", "");
		if (jobExecutionContext.containsKey(key)) {
			builder.addString(key, Arrays.toString((String[]) jobExecutionContext.get(key)));
		}
		if (stepExecutionContext.containsKey(key)) {
			builder.addString(key, Arrays.toString((String[]) stepExecutionContext.get(key)));
		}
	}

	private void addDefaultParameter(JobParametersBuilder builder, String key,
			JobParameters jobParameters, ExecutionContext jobExecutionContext,
			ExecutionContext stepExecutionContext) {
		if (jobExecutionContext.containsKey(key)) {
			Object value = jobExecutionContext.get(key);
			if (value != null) {
				builder.addString(key, value.toString());
			}
		}
		if (stepExecutionContext.containsKey(key)) {
			Object value = stepExecutionContext.get(key);
			if (value != null) {
				builder.addString(key, value.toString());
			}
		} else {
			var parameter = jobParameters.getParameter(key);
			if (parameter != null && parameter.value() != null) {
				builder.addString(key, parameter.value().toString());
			}
		}
	}

}
