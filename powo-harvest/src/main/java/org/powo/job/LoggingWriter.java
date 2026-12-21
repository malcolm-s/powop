package org.powo.job;

import org.springframework.batch.core.configuration.annotation.StepScope;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

/**
 * ItemWriter for use during development and debugging which logs information about items to be written
 */
@Component
@StepScope
public class LoggingWriter implements ItemWriter<Object> {
  private static final Logger log = LoggerFactory.getLogger(LoggingWriter.class);

  @Override
  public void write(Chunk<? extends Object> chunk) throws Exception {
    var items = chunk.getItems();
    log.info("writing {} items", items.size());
    if (items.size() > 0) {
      log.info("first item in chunk {}", items.get(0));
    }
  }
}