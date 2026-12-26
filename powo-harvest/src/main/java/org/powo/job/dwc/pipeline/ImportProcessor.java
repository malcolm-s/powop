package org.powo.job.dwc.pipeline;

import org.powo.model.BaseData;
import org.springframework.batch.infrastructure.item.ItemProcessor;

/**
 * Type erased Spring Batch adapter for a {@link RecordProcessor}.
 */
public class ImportProcessor implements ItemProcessor<DarwinCoreRecord, BaseData> {

	private final RecordProcessor<DarwinCoreRecord> processor;

	public ImportProcessor(RecordProcessor<DarwinCoreRecord> processor) {
		this.processor = processor;
	}

	@Override
	public BaseData process(DarwinCoreRecord item) throws Exception {
		return processor.process(item);
	}

}
