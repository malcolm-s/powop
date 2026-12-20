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
package org.powo.harvest.service;

import org.powo.api.job.JobExecutionException;
import org.powo.api.job.JobLaunchRequest;
import org.powo.api.job.JobLauncher;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.configuration.JobLocator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class JobLauncherImpl implements JobLauncher {

	private final org.springframework.batch.core.launch.JobLauncher jobLauncher;

	private final JobLocator jobLocator;

	public JobLauncherImpl(
			@Qualifier("asynchronousJobLauncher") final org.springframework.batch.core.launch.JobLauncher jobLauncher,
			final JobLocator jobLocator) {
		this.jobLauncher = jobLauncher;
		this.jobLocator = jobLocator;
	}

	@Override
	public void launch(JobLaunchRequest request) throws JobExecutionException {
		try {
			Job job = jobLocator.getJob(request.getJob());
			var jobParameters = new JobParametersBuilder();
			for (var entry : request.getParameters().entrySet()) {
				jobParameters.addString(entry.getKey(), entry.getValue());
			}

			jobLauncher.run(job, jobParameters.toJobParameters());
		} catch (Exception exception) {
			throw new JobExecutionException("Could not launch " + request.getJob() + ": "
					+ exception.getLocalizedMessage());
		}
	}
}
