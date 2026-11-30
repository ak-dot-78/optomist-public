package com.optomist.backend_app.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.optomist.backend_app.dto.InstrumentRequest;
import com.optomist.backend_app.dto.PriceAndChangeResponse;
import com.optomist.backend_app.dto.market_data.QuoteResponse;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.repository.InstrumentRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.optomist.backend_app.dto.market_data.Candle;
import com.optomist.backend_app.dto.market_data.CandlesResponse;

@Service
public class InstrumentService {

    @Autowired
    private InstrumentRepository instrumentRepository;

    @Autowired
    private MarketDataService marketDataService;

    /**
     * Check if an instrument exists in the database by ticker and type.
     * If it doesn't exist, create a new one with the provided details and a new
     * UUID.
     *
     * @param instrumentRequest the instrument request containing ticker, type, market, and name
     * @return the existing or newly created Instrument
     * @throws RuntimeException if instrumentRequest or required fields are
     *                          null/empty
     */
    public Instrument getOrCreateInstrument(InstrumentRequest instrumentRequest) {
        if (instrumentRequest == null) {
            throw new RuntimeException("Instrument is required");
        }

        String ticker = instrumentRequest.ticker();
        if (ticker == null || ticker.trim().isEmpty()) {
            throw new RuntimeException("Instrument ticker is required");
        }

        if (instrumentRequest.type() == null) {
            throw new RuntimeException("Instrument type is required");
        }

        // Check if instrument already exists in database by ticker AND type
        return instrumentRepository.findByTickerAndType(ticker, instrumentRequest.type())
                .orElseGet(() -> {
                    // Create new instrument if it doesn't exist
                    String name = marketDataService.getSymbol(ticker).data().name();
                    Instrument newInstrument = new Instrument(
                            ticker,
                            instrumentRequest.type(),
                            instrumentRequest.market(),
                            name);
                    return instrumentRepository.save(newInstrument);
                });
    }

    private int priceScale(String ticker) {
        return ticker.startsWith("FX:") ? 8 : 2;
    }

    public BigDecimal getLivePrice(String ticker) {
        QuoteResponse quoteResponse = marketDataService.getQuote(ticker);
        BigDecimal roundedPrice = quoteResponse.data().price().setScale(priceScale(ticker), RoundingMode.HALF_UP);
        return roundedPrice;
    }

    public PriceAndChangeResponse getLivePriceAndPercentageChange(String ticker) {
        QuoteResponse quoteResponse = marketDataService.getQuote(ticker);
        BigDecimal roundedPrice = quoteResponse.data().price().setScale(priceScale(ticker), RoundingMode.HALF_UP);
        BigDecimal changePercent = quoteResponse.data().changePercent() != null
                ? quoteResponse.data().changePercent()
                : BigDecimal.ZERO;
        BigDecimal percentageChange = changePercent.setScale(2, RoundingMode.HALF_UP);
        return new PriceAndChangeResponse(roundedPrice, percentageChange);
    }

    public List<BigDecimal> getPricesOverLastWeek(String ticker) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(14);
        CandlesResponse candlesResponse = marketDataService.getCandles(ticker, from, to);

        boolean tradesWeekends = ticker.startsWith("X:") || ticker.startsWith("FX:");
        List<Candle> marketDays = candlesResponse.data().candles().stream()
                .filter(candle -> tradesWeekends || !isWeekend(candle.date()))
                .toList();
        int start = Math.max(0, marketDays.size() - 7);

        List<BigDecimal> prices = new ArrayList<>();
        for (Candle candle : marketDays.subList(start, marketDays.size())) {
            BigDecimal roundedPrice = candle.close().setScale(priceScale(ticker), RoundingMode.HALF_UP);
            prices.add(roundedPrice);
        }

        return prices;
    }

    private boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

}
