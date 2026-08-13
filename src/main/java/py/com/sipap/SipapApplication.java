package py.com.sipap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del mediador SIPAP basado en Apache Camel (Spring Boot).
 */
@SpringBootApplication
public class SipapApplication {

    public static void main(String[] args) {
        SpringApplication.run(SipapApplication.class, args);
    }
}
