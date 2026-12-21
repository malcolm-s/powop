package org.powo.job.reindex;

import org.springframework.batch.core.configuration.annotation.StepScope;
import java.io.IOException;
import java.util.ArrayList;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.common.SolrInputDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

@Component
@StepScope
public class SolrDocumentWriter implements ItemWriter<SolrInputDocument> {
  private static final Logger log = LoggerFactory.getLogger(SolrDocumentWriter.class);

  private final SolrClient solrClient;

  public SolrDocumentWriter(final SolrClient solrClient) {
    this.solrClient = solrClient;
  }

  @Override
  public void write(Chunk<? extends SolrInputDocument> chunk) throws Exception {
    try {
      var updateResponse = solrClient.add(new ArrayList<SolrInputDocument>(chunk.getItems()));
      	      if (updateResponse.getStatus() != 0) {
	        log.error("Exception adding solr documents " + updateResponse.toString());
	        solrClient.rollback();
	      } else {
	        solrClient.commit(true, true);
	      }
    } catch (SolrServerException | IOException ex) {
      log.error(ex.getLocalizedMessage());
      for (var ste : ex.getStackTrace()) {
        log.error(ste.toString());
      }
    }
  }
}
