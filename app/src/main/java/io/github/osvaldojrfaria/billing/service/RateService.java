package io.github.osvaldojrfaria.billing.service;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/** Asks another system for the value of one unit of a currency in US dollars. */
@Service
public class RateService {

    private final RestTemplate http;
    private final String url;

    public RateService(RestTemplate http, @Value("${rates.url}") String url) {
        this.http = http;
        this.url = url;
    }

    public double toUsd(String currency) {
        if (currency.equals("USD")) return 1;
        Map<?, ?> body = http.getForObject(url + "/rates/" + currency, Map.class);
        return ((Number) body.get("usd")).doubleValue();
    }
}
