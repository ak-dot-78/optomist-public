package com.optomist.backend_app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;



@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.properties.security.protocol:}")
    private String securityProtocol;

    @Value("${spring.kafka.properties.sasl.mechanism:}")
    private String saslMechanism;

    @Value("${spring.kafka.properties.sasl.jaas.config:}")
    private String saslJaasConfig;

    private void addSecurityProperties(Map<String, Object> props) {
        if (!securityProtocol.isBlank()) {
            props.put("security.protocol", securityProtocol);
        }
        if (!saslMechanism.isBlank()) {
            props.put("sasl.mechanism", saslMechanism);
        }
        if (!saslJaasConfig.isBlank()) {
            props.put("sasl.jaas.config", saslJaasConfig);
        }
    }

    @Bean
    public ProducerFactory<String, String> stringProducerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        addSecurityProperties(props);
        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        return new KafkaTemplate<>(stringProducerFactory());
    }

    @Bean
    public ConsumerFactory<String, String> stringConsumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        addSecurityProperties(props);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = 
            new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(stringConsumerFactory());
        return factory;
    }

    public static final String ORDER_INCOMING_TOPIC = "optomist-order-incoming";
    public static final String ORDER_VALIDATION_TOPIC = "optomist-order-validation";
    public static final String ORDER_EXECUTION_TOPIC = "optomist-order-execution";
    public static final String ORDER_VALIDATION_DLT = "optomist-order-validation-dlt";
    public static final String ORDER_EXECUTION_DLT = "optomist-order-execution-dlt";
    public static final String ORDER_INCOMING_DLT = "optomist-order-incoming-dlt";
    public static final String INCOMING_CONSUMER_GROUP = "optomist-order-incoming-consumer";
    public static final String VALIDATION_CONSUMER_GROUP = "optomist-order-validation-consumer";
    public static final String EXECUTION_CONSUMER_GROUP = "optomist-order-execution-consumer";

    @Bean
    public NewTopic orderIncomingTopic() {
        return TopicBuilder.name(ORDER_INCOMING_TOPIC)
            .partitions(3)
            .replicas(1)
            .build();
    }

    @Bean
    public NewTopic orderValidationTopic() {
        return TopicBuilder.name(ORDER_VALIDATION_TOPIC)
            .partitions(3)
            .replicas(1)
            .build();
    }

    @Bean
    public NewTopic orderExecutionTopic() {
        return TopicBuilder.name(ORDER_EXECUTION_TOPIC)
            .partitions(3)
            .replicas(1)
            .build();
    }

    @Bean
    public NewTopic orderValidationDltTopic() {
        return TopicBuilder.name(ORDER_VALIDATION_DLT)
            .partitions(1)
            .replicas(1)
            .build();
    }

    @Bean
    public NewTopic orderExecutionDltTopic() {
        return TopicBuilder.name(ORDER_EXECUTION_DLT)
            .partitions(1)
            .replicas(1)
            .build();
    }

    @Bean
    public NewTopic orderIncomingDltTopic() {
        return TopicBuilder.name(ORDER_INCOMING_DLT)
            .partitions(1)
            .replicas(1)
            .build();
    }

    

  
}