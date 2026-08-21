package py.com.sipap.config;

import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.connection.CachingConnectionFactory;
import py.com.sipap.mock.BancoMockStubs;
import py.com.sipap.processor.*;

import jakarta.jms.ConnectionFactory;

/**
 * Configuración de Spring: beans para JMS/Artemis y procesadores reutilizables.
 */
@Configuration
public class SipapConfig {

    private static final Logger LOG = LoggerFactory.getLogger(SipapConfig.class);

    @Value("${spring.artemis.broker-url:tcp://localhost:61616}")
    private String brokerUrl;

    @Value("${spring.artemis.user:admin}")
    private String brokerUser;

    @Value("${spring.artemis.password:admin}")
    private String brokerPassword;

    @Bean
    @ConditionalOnProperty(name = "sipap.broker.habilitado", havingValue = "true", matchIfMissing = true)
    public ConnectionFactory connectionFactory() {
        LOG.info("Configurando ConnectionFactory JMS hacia {}", brokerUrl);
        ActiveMQConnectionFactory cf = new ActiveMQConnectionFactory(brokerUrl, brokerUser, brokerPassword);
        CachingConnectionFactory cachingConnectionFactory = new CachingConnectionFactory(cf);
        cachingConnectionFactory.setSessionCacheSize(10);
        return cachingConnectionFactory;
    }

    @Bean
    public ValidarRequestProcessor validarRequestProcessor() {
        return new ValidarRequestProcessor();
    }

    @Bean
    public BancoMockResponseProcessor bancoMockResponseProcessor() {
        return new BancoMockResponseProcessor();
    }

    @Bean
    public ControlMontoProcessor controlMontoProcessor() {
        return new ControlMontoProcessor();
    }

    @Bean
    public ValidacionFechaProcessor validacionFechaProcessor() {
        return new ValidacionFechaProcessor();
    }

    @Bean
    @ConditionalOnProperty(name = "sipap.mock.habilitado", havingValue = "true", matchIfMissing = true)
    public BancoMockStubs bancoMockStubs() {
        BancoMockStubs.iniciar(9999);
        return new BancoMockStubs();
    }
}
