// SPDX-FileCopyrightText: 2026 Dédale Solutions
// SPDX-License-Identifier: EUPL-1.2

package arckit.arcconsolidator.infrastructure.config;

import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * Configuration de l'infrastructure Kafka pour le producteur ARC.
 * Jackson 3 : dates ISO-8601 et java.time intégrés, OffsetDateTime sérialisé correctement.
 */
@Configuration
public class KafkaProducerConfig {

        // --- Bean générique pour injection dans ArcEventPublisher ---
        @Bean
        public ProducerFactory<String, Object> objectProducerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = kafkaProperties.buildProducerProperties();
        JsonMapper mapper = JsonMapper.builder().build();
        return new DefaultKafkaProducerFactory<>(
            props,
            new StringSerializer(),
            new JacksonJsonSerializer<>(mapper));
        }

        @Bean
        public KafkaTemplate<String, Object> kafkaObjectTemplate(
            ProducerFactory<String, Object> objectProducerFactory) {
        return new KafkaTemplate<>(objectProducerFactory);
        }
}
