package io.github.osvaldojrfaria.billing.service;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/** Asks another system for the value of one unit of a currency in US dollars. */
@Service
public class RateService {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${rates.url}")
    private String url;

    public double toUsd(String currency) {
        if (currency.equals("USD")) {
            return 1;
        }
        Map body = restTemplate.getForObject(url + "/rates/" + currency, Map.class);
        return ((Number) body.get("usd")).doubleValue();
    }
}
