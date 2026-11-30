package com.optomist.backend_app.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration 
public class StockApiConfig {
    @Bean 
    RestClient stockApiRestClient(
        @Value("${MARKET_URL:}") String baseUrl,
        @Value("${MARKET_API_KEY:}") String apiKey
    ){
        return RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader("X-Api-Key", apiKey)
            .build();
    }
}
