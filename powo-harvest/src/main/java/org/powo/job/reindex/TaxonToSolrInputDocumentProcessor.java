package org.powo.job.reindex;

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.apache.solr.common.SolrInputDocument;
import org.powo.model.Taxon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

@Component
@StepScope
public class TaxonToSolrInputDocumentProcessor implements ItemProcessor<Taxon, SolrInputDocument> {
  private static final Logger log = LoggerFactory.getLogger(TaxonToSolrInputDocumentProcessor.class);
  
  private final ApplicationContext context;

  public TaxonToSolrInputDocumentProcessor(final ApplicationContext context) {
    this.context = context;
  }

  @Override
  public SolrInputDocument process(Taxon item) throws Exception {
    return item.toSolrInputDocument(context);
  }
}