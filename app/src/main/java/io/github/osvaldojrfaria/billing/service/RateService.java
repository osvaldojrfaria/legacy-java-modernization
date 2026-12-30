package io.github.osvaldojrfaria.billing.service;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Asks another system for the value of one unit of a currency in US dollars. */
@Service
public class RateService {

    private record Rate(BigDecimal usd) {}

    private final RestClient http;

    public RateService(RestClient.Builder builder, @Value("${rates.url}") String url) {
        http = builder.baseUrl(url).build();
    }

    public BigDecimal toUsd(String currency) {
        if (currency.equals("USD")) return BigDecimal.ONE;
        try {
            var rate = http.get().uri("/rates/{currency}", currency).retrieve().requiredBody(Rate.class);
            return rate.usd();
        } catch (HttpClientErrorException.NotFound _) {
            throw new IllegalArgumentException("Unknown currency: " + currency);
        } catch (RestClientException e) {
            throw new RatesUnavailableException(e);
        }
    }
}
