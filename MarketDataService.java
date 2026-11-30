package com.optomist.backend_app.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.optomist.backend_app.dto.market_data.BatchQuotesResponse;
import com.optomist.backend_app.dto.market_data.CandlesResponse;
import com.optomist.backend_app.dto.market_data.QuoteResponse;
import com.optomist.backend_app.dto.market_data.SymbolResponse;
import com.optomist.backend_app.exceptions.MarketDataException;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.enums.Market;

@Service 
public class MarketDataService {
    @Autowired 
    private RestClient client;

    public QuoteResponse getQuote(String symbol) {
        return client.get()
            .uri("/quotes/{symbol}", symbol)
            .retrieve()
            .onStatus(HttpStatusCode::isError, (req, res) -> {
                throw new MarketDataException(
                    res.getStatusCode().value(),
                    res.getHeaders().getFirst("Retry-After"));
                }).body(QuoteResponse.class);
    }

    public BatchQuotesResponse getQuotes(List<String> symbols) {
        return client.get()
                .uri(uri -> uri.path("/quotes")
                        .queryParam("symbols", String.join(",", symbols))
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new MarketDataException(
                            res.getStatusCode().value(),
                            res.getHeaders().getFirst("Retry-After"));
                })
                .body(BatchQuotesResponse.class);
    }

    public CandlesResponse getCandles(String symbol, LocalDate from, LocalDate to) {
        try {
            return client.get()
                    .uri("/candles/{symbol}?from={from}&to={to}", symbol, from, to)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new MarketDataException(
                                res.getStatusCode().value(),
                                res.getHeaders().getFirst("Retry-After"));
                    })
                    .body(CandlesResponse.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not read candles: " + e.getMostSpecificCause().getMessage(), e);
        }
    }

    public SymbolResponse getSymbol(String symbol) {
        try {
            return client.get()
                .uri("/symbols/{symbol}", symbol)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new MarketDataException(res.getStatusCode().value(),
                     res.getHeaders().getFirst("Retry-After"));
                })
                .body(SymbolResponse.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not read symbol: " + e.getMostSpecificCause().getMessage(), e);
        }
    }

    public String marketSymbol(Instrument instrument) {
        String symbol = instrument.getTicker();
        if (instrument.getMarket() == Market.IN && !symbol.endsWith(".NS")) {
            symbol += ".NS";
        }
        return symbol;
    }

    public BigDecimal getLivePrice(Instrument instrument) {
        String symbol = marketSymbol(instrument);

        QuoteResponse response = getQuote(symbol);

        if (response == null
                || response.data() == null
                || response.data().price() == null
                || response.data().price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No valid market price returned for " + symbol);
        }

        return response.data().price();
    }
}
