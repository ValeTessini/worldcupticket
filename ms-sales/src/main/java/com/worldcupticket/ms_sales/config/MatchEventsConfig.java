package com.worldcupticket.ms_sales.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MatchEventsConfig {

    public static final String MATCH_UPDATED_QUEUE = "match.updated.queue";
    public static final String MATCH_UPDATED_EXCHANGE = "match.updated.exchange";
    public static final String MATCH_UPDATED_ROUTING_KEY = "match.updated";
    public static final String ORDER_CHANGED_EXCHANGE = "order.changed.exchange";
    public static final String ORDER_CHANGED_ROUTING_KEY = "order.changed";

    @Bean
    public Queue matchUpdatedQueue() {
        return new Queue(MATCH_UPDATED_QUEUE, true);
    }

    @Bean
    public TopicExchange matchUpdatedExchange() {
        return new TopicExchange(MATCH_UPDATED_EXCHANGE, true, false);
    }

    @Bean
    public Binding matchUpdatedBinding(Queue matchUpdatedQueue, TopicExchange matchUpdatedExchange) {
        return BindingBuilder.bind(matchUpdatedQueue)
            .to(matchUpdatedExchange)
            .with(MATCH_UPDATED_ROUTING_KEY);
    }

    @Bean
    public TopicExchange orderChangedExchange() {
        return new TopicExchange(ORDER_CHANGED_EXCHANGE, true, false);
    }
}
