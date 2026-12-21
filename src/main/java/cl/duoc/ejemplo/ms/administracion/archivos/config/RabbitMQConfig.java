
package cl.duoc.ejemplo.ms.administracion.archivos.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "tickets.exchange";
    public static final String QUEUE = "tickets.queue";
    public static final String ERROR_QUEUE = "tickets.error.queue";

    public static final String ROUTING_KEY = "tickets";
    public static final String ERROR_ROUTING_KEY = "tickets.error";

    @Bean
    public DirectExchange ticketsExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    public Queue ticketsQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public Queue ticketsErrorQueue() {
        return QueueBuilder.durable(ERROR_QUEUE).build();
    }

    @Bean
    public Binding ticketsBinding() {
        return BindingBuilder.bind(ticketsQueue())
                .to(ticketsExchange())
                .with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public Binding ticketsErrorBinding() {
        return BindingBuilder.bind(ticketsErrorQueue())
                .to(ticketsExchange())
                .with(ERROR_ROUTING_KEY);
    }
}
