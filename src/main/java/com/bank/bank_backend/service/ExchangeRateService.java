package com.bank.bank_backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExchangeRateService {

    private static final Logger logger = LoggerFactory.getLogger(ExchangeRateService.class);

    private static final Set<String> CURRENCIES = Set.of("USD", "EUR", "GBP", "JPY", "INR");

    private final RestTemplate restTemplate;
    private final Map<String, BigDecimal> rates = new ConcurrentHashMap<>();

    @Value("${currency.api.key:}")
    private String apiKey;

    public ExchangeRateService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.rates.put("USD", new BigDecimal("1.0000"));
        this.rates.put("EUR", new BigDecimal("0.9200"));
        this.rates.put("GBP", new BigDecimal("0.7900"));
        this.rates.put("JPY", new BigDecimal("155.0000"));
        this.rates.put("INR", new BigDecimal("84.5000"));
    }

    public void refreshExchangeRates() {
        if (apiKey == null || apiKey.isBlank()) {
            return;
        }
        try {
            String url = "https://api.currencyapi.com/v3/latest?apikey=" + apiKey.trim();
            JsonNode body = restTemplate.getForEntity(url, JsonNode.class).getBody();
            JsonNode data = body != null ? body.get("data") : null;
            if (data == null) {
                return;
            }
            for (String code : CURRENCIES) {
                JsonNode currencyNode = data.get(code);
                if (currencyNode != null && currencyNode.has("value")) {
                    rates.put(code, currencyNode.get("value").decimalValue());
                }
            }
            logger.info("Refreshed exchange rates: {}", rates);
        } catch (Exception ex) {
            logger.warn("Using fallback exchange rates; external rate fetch failed: {}", ex.getMessage());
        }
    }

    public Map<String, BigDecimal> getRates() {
        return rates;
    }
}