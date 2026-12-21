package org.powo.job.delete;

import org.hibernate.SessionFactory;
import org.powo.model.Concept;
import org.powo.model.Description;
import org.powo.model.Distribution;
import org.powo.model.Identifier;
import org.powo.model.Image;
import org.powo.model.MeasurementOrFact;
import org.powo.model.Reference;
import org.powo.model.Taxon;
import org.powo.model.TypeAndSpecimen;
import org.powo.model.VernacularName;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.apache.solr.client.solrj.SolrClient;

public class HibernateDeletingTasklet implements Tasklet{

	private final SessionFactory sessionFactory;

	private final SolrClient solrClient;

	public HibernateDeletingTasklet(final SessionFactory sessionFactory, final SolrClient solrClient) {
		this.sessionFactory = sessionFactory;
		this.solrClient = solrClient;
	}

	private GenericHibernateDeleter<Taxon> taxonDeleter = new GenericHibernateDeleter<Taxon>();

	private GenericHibernateDeleter<Description> descriptionDeleter = new GenericHibernateDeleter<Description>();

	private GenericHibernateDeleter<Concept> conceptDeleter = new GenericHibernateDeleter<Concept>();

	private GenericHibernateDeleter<Distribution> distributionDeleter = new GenericHibernateDeleter<Distribution>();

	private GenericHibernateDeleter<Identifier> identifierDeleter = new GenericHibernateDeleter<Identifier>();

	private GenericHibernateDeleter<Image> imageDeleter = new GenericHibernateDeleter<Image>();

	private GenericHibernateDeleter<MeasurementOrFact> measurementorFactDeleter = new GenericHibernateDeleter<MeasurementOrFact>();

	private GenericHibernateDeleter<Reference> referenceDeleter = new GenericHibernateDeleter<Reference>();

	private GenericHibernateDeleter<TypeAndSpecimen> typeandspecimenDeleter = new GenericHibernateDeleter<TypeAndSpecimen>();

	private GenericHibernateDeleter<VernacularName> vernacularnameDeleter = new GenericHibernateDeleter<VernacularName>();

	@Override
	public RepeatStatus execute(StepContribution arg0, ChunkContext chunkcontext) throws Exception {

		String resource_id = (String) chunkcontext.getStepContext().getStepExecution()
				.getJobExecution().getJobParameters().getString("resource_id");

		taxonDeleter.delete(sessionFactory, Taxon.class, resource_id, "Taxon", solrClient);
		descriptionDeleter.delete(sessionFactory, Description.class, resource_id, "Description", solrClient);
		conceptDeleter.delete(sessionFactory, Concept.class, resource_id, "Concept", solrClient);
		distributionDeleter.delete(sessionFactory, Distribution.class, resource_id, "Distribution", solrClient);
		identifierDeleter.delete(sessionFactory, Identifier.class, resource_id, "Identifier", solrClient);
		imageDeleter.delete(sessionFactory, Image.class, resource_id, "Image", solrClient);
		measurementorFactDeleter.delete(sessionFactory, MeasurementOrFact.class, resource_id, "MeasurementOrFact", solrClient);
		referenceDeleter.delete(sessionFactory, Reference.class, resource_id, "Reference", solrClient);
		typeandspecimenDeleter.delete(sessionFactory, TypeAndSpecimen.class, resource_id, "TypeAndSpecimen", solrClient);
		vernacularnameDeleter.delete(sessionFactory, VernacularName.class, resource_id, "VernacularName", solrClient);

		return null;
	}
}
