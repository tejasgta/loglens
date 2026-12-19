package io.github.tejasgta.loglens.processor.kafka;

import io.github.tejasgta.loglens.common.kafka.Json;
import io.github.tejasgta.loglens.common.kafka.Topics;
import io.github.tejasgta.loglens.common.model.LogEvent;
import io.github.tejasgta.loglens.processor.pipeline.ProcessingPipeline;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * logs.raw → ProcessingPipeline → logs.parsed.
 *
 * <p>Failures route to logs.dlq with the original payload plus error metadata, so a
 * poison message never blocks the partition.
 */
@Component
public class RawLogListener {

    private static final Logger log = LoggerFactory.getLogger(RawLogListener.class);

    private final ProcessingPipeline pipeline;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public RawLogListener(ProcessingPipeline pipeline,
                          KafkaTemplate<String, Object> kafkaTemplate) {
        this.pipeline = pipeline;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = Topics.LOGS_RAW, groupId = "log-processor")
    public void onMessage(ConsumerRecord<String, LogEvent> record) {
        try {
            LogEvent parsed = pipeline.process(record.value());
            kafkaTemplate.send(Topics.LOGS_PARSED, parsed.partitionKey(), parsed);
        } catch (Exception e) {
            log.error("Processing failed for key={} offset={}: {}",
                    record.key(), record.offset(), e.getMessage());
            kafkaTemplate.send(Topics.LOGS_DLQ, record.key(), deadLetter(record, e));
        }
    }

    private String deadLetter(ConsumerRecord<String, LogEvent> record, Exception e) {
        String payload;
        try {
            payload = record.value() == null ? "null" : Json.MAPPER.writeValueAsString(record.value());
        } catch (Exception ex) {
            payload = "\"<unserializable>\"";
        }
        return """
                {"topic":"%s","partition":%d,"offset":%d,"key":"%s","error":"%s","payload":%s}"""
                .formatted(record.topic(), record.partition(), record.offset(),
                        record.key(), e.getMessage(), payload);
    }
}
