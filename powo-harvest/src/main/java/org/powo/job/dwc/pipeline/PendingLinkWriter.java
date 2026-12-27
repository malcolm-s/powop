package org.powo.job.dwc.pipeline;

import org.powo.model.BaseData;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

/**
 * Writes entities, then writes the link rows collected while processing the
 * chunk. The entity write flushes first, so new references have an id for the
 * link insert.
 */
public final class PendingLinkWriter implements ItemWriter<BaseData> {

	private final ItemWriter<BaseData> delegate;

	private final ImportSession session;

	public PendingLinkWriter(ItemWriter<BaseData> delegate, ImportSession session) {
		this.delegate = delegate;
		this.session = session;
	}

	@Override
	public void write(Chunk<? extends BaseData> chunk) throws Exception {
		delegate.write(chunk);
		for (var link : session.takeReferenceLinks()) {
			session.linkReference(link);
		}
	}

}
