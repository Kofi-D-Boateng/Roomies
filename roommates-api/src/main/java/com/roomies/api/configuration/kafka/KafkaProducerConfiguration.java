package com.roomies.api.configuration.kafka;


import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaProducerConfiguration {

    private final KafkaTopicsProperties topics;

    @Value("${spring.kafka.bootstrap.servers}")
    private String servers;

    public KafkaProducerConfiguration(KafkaTopicsProperties topics) {
        this.topics = topics;
    }

    public Map<String,Object> producerConfiguration(){
        Map<String,Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,servers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return props;
    }

    @Bean
    public ProducerFactory<String,String> producerFactory(){
        return new DefaultKafkaProducerFactory<>(producerConfiguration());
    }

    @Bean
    public KafkaTemplate<String,String> kafkaTemplate(ProducerFactory<String,String> producerFactory){
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public NewTopic topic1(){
        return TopicBuilder.name(topics.emailVerification())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topic2(){
        return TopicBuilder.name(topics.roomGeneration())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topic3(){
        return TopicBuilder.name(topics.roomDestruction())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topic4(){
        return TopicBuilder.name(topics.emailMultifactor())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topic5(){
        return TopicBuilder.name(topics.smsMultifactor())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topic6(){
        return TopicBuilder.name(topics.viewership())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic topic7(){
        return TopicBuilder.name(topics.search())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic successfulSignupTopic() {
        return TopicBuilder.name(topics.successfulSignup())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic profileUpdatesTopic() {
        return TopicBuilder.name(topics.profileUpdates())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
