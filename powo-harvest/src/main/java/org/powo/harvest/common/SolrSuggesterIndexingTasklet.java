package org.powo.harvest.common;

import java.io.IOException;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;

public class SolrSuggesterIndexingTasklet implements Tasklet {

	private final SolrClient solrClient;

	private final String suggester;

	public SolrSuggesterIndexingTasklet(final SolrClient solrClient, final String suggester) {
		this.solrClient = solrClient;
		this.suggester = suggester;
	}

	@Override
	public RepeatStatus execute(StepContribution contribution, ChunkContext context){
		var query = new SolrQuery();
		query.setRequestHandler("/suggest");
		query.setParam("suggest.dictionary", suggester);
		query.setParam("suggest.build", true);
			try {
				solrClient.query(query);
			} catch (Exception e) {
				e.printStackTrace();
			}

		return RepeatStatus.FINISHED;
	}
}
