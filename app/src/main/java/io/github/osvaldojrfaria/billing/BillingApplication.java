package io.github.osvaldojrfaria.billing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.filter.UrlHandlerFilter;

@SpringBootApplication
public class BillingApplication {

    public static void main(String[] args) {
        SpringApplication.run(BillingApplication.class, args);
    }

    /** Spring 6 stopped matching /api/customers/ to /api/customers, and some clients still send the slash. */
    @Bean
    public UrlHandlerFilter trailingSlash() {
        return UrlHandlerFilter.trailingSlashHandler("/api/**").wrapRequest().build();
    }
}
