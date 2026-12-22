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
package org.powo.api.job;

import java.io.Serializable;
import java.time.Duration;
import java.time.ZoneId;

import org.joda.time.DateTime;
import org.powo.model.marshall.json.DateTimeSerializer;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.step.StepExecution;

import tools.jackson.databind.annotation.JsonSerialize;

import lombok.Data;

/**
 * Summary of a Spring Batch job execution for the API.
 */
@Data
public class JobExecutionInfo implements Serializable {

	private static final long serialVersionUID = 7716817740821985536L;

	private String job;

	private String resource;

	private Long id;

	private BatchStatus status;

	@JsonSerialize(using = DateTimeSerializer.class)
	private DateTime startTime;

	@JsonSerialize(using = DateTimeSerializer.class)
	private DateTime duration;

	private String exitCode;

	private String exitDescription;

	private Long recordsRead = 0L;

	private Long readSkip = 0L;

	private Long processSkip = 0L;

	private Long writeSkip = 0L;

	private Long written = 0L;

	public JobExecutionInfo() { }

	public JobExecutionInfo(JobExecution jobExecution) {
		this.id = jobExecution.getId();
		this.status = jobExecution.getStatus();
		this.exitCode = jobExecution.getExitStatus().getExitCode();
		this.exitDescription = jobExecution.getExitStatus().getExitDescription();
		if (jobExecution.getJobInstance() != null) {
			this.job = jobExecution.getJobInstance().getJobName();
		}
		if (jobExecution.getJobParameters() != null) {
			this.resource = jobExecution.getJobParameters().getString("resource.identifier");
		}
		var startTime = jobExecution.getStartTime();
		if (startTime != null) {
			this.startTime = new DateTime(startTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
			var endTime = jobExecution.getEndTime();
			if (endTime != null) {
				this.duration = new DateTime(Duration.between(startTime, endTime).toMillis());
			}
		}
		for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
			recordsRead += stepExecution.getReadCount();
			readSkip += stepExecution.getReadSkipCount();
			processSkip += stepExecution.getProcessSkipCount();
			written += stepExecution.getWriteCount();
			writeSkip += stepExecution.getWriteSkipCount();
		}
	}
}
