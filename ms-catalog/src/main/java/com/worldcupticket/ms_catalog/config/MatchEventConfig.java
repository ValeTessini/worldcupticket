package com.worldcupticket.ms_catalog.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MatchEventConfig {

    public static final String MATCH_UPDATED_EXCHANGE = "match.updated.exchange";

    @Bean
    public TopicExchange matchUpdatedExchange() {
        return new TopicExchange(MATCH_UPDATED_EXCHANGE, true, false);
    }
}
