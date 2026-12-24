package org.powo.job.dwc.pipeline;

import org.powo.model.BaseData;
import org.springframework.batch.infrastructure.item.ItemProcessor;

/**
 * Type erased Spring Batch adapter for a {@link RecordProcessor}.
 */
public class ImportProcessor implements ItemProcessor<BaseData, BaseData> {

	private final RecordProcessor<BaseData> processor;

	public ImportProcessor(RecordProcessor<BaseData> processor) {
		this.processor = processor;
	}

	@Override
	public BaseData process(BaseData item) throws Exception {
		return processor.process(item);
	}

}
