package com.optomist.backend_app.service;

import com.optomist.backend_app.service.MarketDataService;
import org.springframework.beans.factory.annotation.Autowired;

import com.optomist.backend_app.dto.AccountHistoryPointResponse;
import com.optomist.backend_app.dto.AccountHistoryResponse;
import com.optomist.backend_app.dto.AccountResponse;
import com.optomist.backend_app.dto.AccountSummaryResponse;
import com.optomist.backend_app.dto.AnnualReturnResponse;
import com.optomist.backend_app.dto.DashboardOverviewResponse;
import com.optomist.backend_app.dto.DashboardOverviewResponse.DashboardHoldingResponse;
import com.optomist.backend_app.dto.HoldingResponse;
import com.optomist.backend_app.dto.InstrumentResponse;
import com.optomist.backend_app.dto.market_data.Candle;
import com.optomist.backend_app.dto.market_data.CandlesResponse;
import com.optomist.backend_app.model.Holding;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.User;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.Currency;
import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.repository.HoldingRepository;
import com.optomist.backend_app.repository.UserRepository;
import com.optomist.backend_app.service.MarketDataService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

    private static final int MONEY_SCALE = 2;
    private static final int FX_PRICE_SCALE = 4;
    private static final RoundingMode MONEY_ROUNDING = RoundingMode.HALF_UP;
    private static final ZoneId MARKET_ZONE = ZoneId.of("America/New_York");

    @Autowired
    private InstrumentService instrumentService;

    private enum MarketSelection {
        ALL("all", "Portfolio Value"),
        US("us", "US Portfolio Value"),
        INDIA("india", "India Portfolio Value"),
        FX("fx", "FX Portfolio Value"),
        CRYPTO("crypto", "Crypto Portfolio Value");

        private final String requestValue;
        private final String seriesLabel;

        MarketSelection(String requestValue, String seriesLabel) {
            this.requestValue = requestValue;
            this.seriesLabel = seriesLabel;
        }

        public String requestValue() {
            return requestValue;
        }

        public String seriesLabel() {
            return seriesLabel;
        }
    }

    private enum TimeRangeSelection {
        ONE_WEEK("1w"),
        ONE_MONTH("1m"),
        SIX_MONTHS("6m"),
        ONE_YEAR("1y"),
        ALL("all");

        private final String requestValue;

        TimeRangeSelection(String requestValue) {
            this.requestValue = requestValue;
        }

        public String requestValue() {
            return requestValue;
        }
    }

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MarketDataService marketDataService;

    public BigDecimal getCash(UUID userId) {
        List<Holding> holdings = holdingRepository.findAllByOrderUserId(userId);
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, MONEY_ROUNDING);
        }

        BigDecimal cash = BigDecimal.ZERO;
        
        // TODO: add currency from the settings preference 
        // Currency default USD for now
        // currency = user.settings.getPreferredCurrency()
        for (Holding holding : holdings) {
            if (holding.getInstrument().getType() == InstrumentType.CASH && 
            holding.getOrder().getCurrency() == Currency.USD) {
                cash = cash.add(
                        holding.getPurchasePrice().multiply(holding.getQuantity()));
            }
        }

        return roundMoney(cash);
    }

    public List<Holding> getHoldingsByTicker(UUID userId, String ticker) {
        List<Holding> result = new ArrayList<>();
        List<Holding> holdings = holdingRepository.findAllByOrderUserId(userId);

        for (Holding holding : holdings) {
            if (holding.getInstrument().getTicker().equals(ticker)) {
                result.add(holding);
            }
        }

        return result;
    }

    public BigDecimal getAccountValue(UUID userId) {
        List<Holding> holdings = holdingRepository.findAllByOrderUserId(userId);
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, MONEY_ROUNDING);
        }

        BigDecimal totalValue = BigDecimal.ZERO;
        for (Holding holding : holdings) {
            if (holding.getInstrument().getType() == InstrumentType.CASH) {
                continue;
            }
            totalValue = totalValue.add(holding.getQuantity().multiply(marketDataService.getLivePrice(holding.getInstrument())));
        }

        return roundMoney(totalValue);
    }

    public BigDecimal getInvestedValue(UUID userId) {
        List<Holding> holdings = holdingRepository.findAllByOrderUserId(userId);
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, MONEY_ROUNDING);
        }

        BigDecimal investedValue = BigDecimal.ZERO;
        for (Holding holding : holdings) {
            if (holding.getInstrument().getType() == InstrumentType.CASH) {
                continue;
            }
            investedValue = investedValue.add(
                    holding.getQuantity().multiply(holding.getPurchasePrice()));
        }

        return roundMoney(investedValue);
    }

    public AccountResponse getCurrentAccount() {
        User currentUser = getCurrentUserOrThrow();
        return getAccountById(currentUser.getId());
    }

    public AccountSummaryResponse getCurrentAccountSummary() {
        AccountResponse account = getCurrentAccount();

        BigDecimal investedValue = account.holdings().stream()
                .filter(holding -> holding.instrument().type() != InstrumentType.CASH)
                .map(HoldingResponse::value)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AccountSummaryResponse(investedValue, account.accountValue());
    }

    public AccountResponse getAccountById(UUID userId) {
        List<Holding> holdings = holdingRepository.findAllByOrderUserId(userId);
        List<HoldingResponse> holdingResponses = holdings.stream()
                .map(this::toHoldingResponse)
                .toList();

        BigDecimal accountValue = holdingResponses.stream()
                .map(HoldingResponse::value)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AccountResponse(holdingResponses, roundMoney(accountValue));
    }

    public DashboardOverviewResponse getCurrentDashboardOverview() {
        User currentUser = getCurrentUserOrThrow();
        List<Holding> holdings = holdingRepository.findAllByOrderUserId(currentUser.getId());
        LocalDate today = LocalDate.now(MARKET_ZONE);
        int currentYear = today.getYear();

        BigDecimal portfolioValue = BigDecimal.ZERO;
        BigDecimal equityValue = BigDecimal.ZERO;
        BigDecimal equityCost = BigDecimal.ZERO;
        BigDecimal previousEquityValue = BigDecimal.ZERO;
        BigDecimal todayChange = BigDecimal.ZERO;
        BigDecimal contributedThisYear = BigDecimal.ZERO;
        List<DashboardHoldingResponse> rows = new ArrayList<>();

        for (Holding holding : holdings) {
            Instrument instrument = holding.getInstrument();
            BigDecimal quantity = holding.getQuantity();
            BigDecimal cost = quantity.multiply(holding.getPurchasePrice());

            if (instrument.getType() == InstrumentType.CASH) {
                portfolioValue = portfolioValue.add(cost);
                rows.add(new DashboardHoldingResponse(
                        instrument.getTicker(), instrument.getName(), instrument.getMarket(), instrument.getType(),
                        quantity, holding.getPurchasePrice(), roundMoney(cost), roundMoney(cost), BigDecimal.ZERO));
                continue;
            }

            BigDecimal livePrice = marketDataService.getLivePrice(instrument);
            BigDecimal previousClose = resolvePreviousClose(instrument, livePrice, today);
            BigDecimal marketValue = quantity.multiply(livePrice);
            BigDecimal previousMarketValue = quantity.multiply(previousClose);
            BigDecimal holdingChangePercent = percentOf(marketValue.subtract(previousMarketValue), previousMarketValue);

            portfolioValue = portfolioValue.add(marketValue);
            equityValue = equityValue.add(marketValue);
            equityCost = equityCost.add(cost);
            previousEquityValue = previousEquityValue.add(previousMarketValue);
            todayChange = todayChange.add(marketValue.subtract(previousMarketValue));

            if (holding.getPurchaseAt() != null && holding.getPurchaseAt().getYear() == currentYear) {
                contributedThisYear = contributedThisYear.add(cost);
            }

            rows.add(new DashboardHoldingResponse(
                    instrument.getTicker(), instrument.getName(), instrument.getMarket(), instrument.getType(),
                    quantity, roundPrice(instrument, livePrice), roundMoney(marketValue), roundMoney(cost), holdingChangePercent));
        }

        BigDecimal gainValue = equityValue.subtract(equityCost);
        BigDecimal gainPercent = percentOf(gainValue, equityCost);
        BigDecimal todayChangePercent = percentOf(todayChange, previousEquityValue);

        List<DashboardHoldingResponse> sortedRows = rows.stream()
                .sorted(Comparator.comparing(DashboardHoldingResponse::marketValue).reversed())
                .toList();

        return new DashboardOverviewResponse(
                currentUser.getName(),
                roundMoney(portfolioValue),
                roundMoney(equityCost),
                roundMoney(gainValue),
                gainPercent,
                roundMoney(todayChange),
                todayChangePercent,
                roundMoney(contributedThisYear),
                sortedRows);
    }

    public AnnualReturnResponse getCurrentAnnualReturn() {
        User currentUser = getCurrentUserOrThrow();
        BigDecimal marketValue = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;

        for (Holding holding : holdingRepository.findAllByOrderUserIdAndPurchaseAtGreaterThanEqual(
                currentUser.getId(), LocalDateTime.now().minusYears(1))) {
            Instrument instrument = holding.getInstrument();
            if (instrument.getType() == InstrumentType.CASH) {
                continue;
            }
            BigDecimal quantity = holding.getQuantity();
            marketValue = marketValue.add(quantity.multiply(marketDataService.getLivePrice(instrument)));
            cost = cost.add(quantity.multiply(holding.getPurchasePrice()));
        }

        BigDecimal gainValue = marketValue.subtract(cost);
        return new AnnualReturnResponse(roundMoney(gainValue), percentOf(gainValue, cost));
    }

    public AccountHistoryResponse getCurrentAccountHistory(String market, String range) {
        User currentUser = getCurrentUserOrThrow();
        return getAccountHistory(currentUser.getId(), market, range);
    }

    public AccountHistoryResponse getAccountHistory(UUID userId, String market, String range) {
        MarketSelection marketSelection = parseMarketSelection(market);
        TimeRangeSelection timeRangeSelection = parseTimeRangeSelection(range);

        List<Holding> holdings = holdingRepository.findAllByOrderUserId(userId).stream()
                .filter(holding -> matchesMarket(holding, marketSelection))
                .sorted(Comparator.comparing(this::resolvePurchaseTime))
                .toList();

        List<String> labels = buildLabels(timeRangeSelection);
        List<LocalDateTime> checkpoints = buildCheckpoints(timeRangeSelection);
        List<AccountHistoryPointResponse> points = new ArrayList<>();

        for (int index = 0; index < checkpoints.size(); index++) {
            LocalDateTime checkpoint = checkpoints.get(index);
            BigDecimal value = holdings.stream()
                    .filter(holding -> !resolvePurchaseTime(holding).isAfter(checkpoint))
                    .map(this::holdingValueForHistory)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            points.add(new AccountHistoryPointResponse(labels.get(index), roundMoney(value)));
        }

        return new AccountHistoryResponse(
                marketSelection.requestValue(),
                timeRangeSelection.requestValue(),
                marketSelection.seriesLabel(),
                points);
    }

    private BigDecimal resolvePreviousClose(Instrument instrument, BigDecimal fallback, LocalDate today) {
        try {
            CandlesResponse response = marketDataService.getCandles(
                    marketDataService.marketSymbol(instrument), today.minusDays(10), today);

            return response.data().candles().stream()
                    .filter(candle -> candle.date().isBefore(today) && candle.close() != null)
                    .max(Comparator.comparing(Candle::date))
                    .map(Candle::close)
                    .filter(close -> close.compareTo(BigDecimal.ZERO) > 0)
                    .orElse(fallback);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private BigDecimal roundPrice(Instrument instrument, BigDecimal price) {
        int scale = instrument.getMarket() == Market.FX ? FX_PRICE_SCALE : MONEY_SCALE;
        return price.setScale(scale, MONEY_ROUNDING);
    }

    private BigDecimal percentOf(BigDecimal part, BigDecimal base) {
        if (base.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, MONEY_ROUNDING);
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(base, MONEY_SCALE, MONEY_ROUNDING);
    }

    private HoldingResponse toHoldingResponse(Holding holding) {
        return new HoldingResponse(
                holding.getId(),
                holding.getQuantity(),
                holding.getPurchasePrice(),
                holding.getPurchaseAt(),
                roundMoney(holding.getQuantity().multiply(holding.getPurchasePrice())),
                new InstrumentResponse(
                        holding.getInstrument().getId(),
                        holding.getInstrument().getTicker(),
                        holding.getInstrument().getName(),
                        holding.getInstrument().getMarket(),
                        holding.getInstrument().getType()));
    }

    private BigDecimal roundMoney(BigDecimal value) {
        return value.setScale(MONEY_SCALE, MONEY_ROUNDING);
    }

    private User getCurrentUserOrThrow() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not authenticated");
        }

        User currentUser = userRepository.findByEmail(authentication.getName());
        if (currentUser == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found");
        }

        return currentUser;
    }

    private boolean matchesMarket(Holding holding, MarketSelection selection) {
        if (selection == MarketSelection.ALL) {
            return true;
        }

        Market market = holding.getInstrument().getMarket();

        return switch (selection) {
            case US -> market == Market.US;
            case INDIA -> market == Market.IN;
            case FX -> market == Market.FX;
            case CRYPTO -> market == Market.CRYPTO;
            case ALL -> true;
        };
    }

    private MarketSelection parseMarketSelection(String market) {
        if (market == null) {
            return MarketSelection.ALL;
        }

        return switch (market.toLowerCase()) {
            case "us" -> MarketSelection.US;
            case "india" -> MarketSelection.INDIA;
            case "fx" -> MarketSelection.FX;
            case "crypto" -> MarketSelection.CRYPTO;
            default -> MarketSelection.ALL;
        };
    }

    private TimeRangeSelection parseTimeRangeSelection(String range) {
        if (range == null) {
            return TimeRangeSelection.ONE_MONTH;
        }

        return switch (range.toLowerCase()) {
            case "1w" -> TimeRangeSelection.ONE_WEEK;
            case "6m" -> TimeRangeSelection.SIX_MONTHS;
            case "1y" -> TimeRangeSelection.ONE_YEAR;
            case "all" -> TimeRangeSelection.ALL;
            default -> TimeRangeSelection.ONE_MONTH;
        };
    }

    private List<String> buildLabels(TimeRangeSelection range) {
        return switch (range) {
            case ONE_WEEK -> {
                LocalDate today = LocalDate.now(MARKET_ZONE);
                DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
                yield IntStream.rangeClosed(0, 6)
                        .mapToObj(offset -> today.minusDays(6 - offset).format(dayFormatter))
                        .toList();
            }
            case ONE_MONTH -> List.of("Week 1", "Week 2", "Week 3", "Week 4");
            case SIX_MONTHS -> List.of("M1", "M2", "M3", "M4", "M5", "M6");
            case ONE_YEAR -> List.of("Jan", "Mar", "May", "Jul", "Sep", "Nov", "Now");
            case ALL -> {
                int currentYear = Year.now().getValue();
                yield List.of(
                        Integer.toString(currentYear - 3),
                        Integer.toString(currentYear - 2),
                        Integer.toString(currentYear - 1),
                        Integer.toString(currentYear),
                        "Now");
            }
        };
    }

    private List<LocalDateTime> buildCheckpoints(TimeRangeSelection range) {
        LocalDateTime now = LocalDateTime.now();

        return switch (range) {
            case ONE_WEEK -> List.of(
                    now.minusDays(6), now.minusDays(5), now.minusDays(4),
                    now.minusDays(3), now.minusDays(2), now.minusDays(1), now);
            case ONE_MONTH -> List.of(
                    now.minusWeeks(3),
                    now.minusWeeks(2),
                    now.minusWeeks(1),
                    now);
            case SIX_MONTHS -> List.of(
                    now.minusMonths(5),
                    now.minusMonths(4),
                    now.minusMonths(3),
                    now.minusMonths(2),
                    now.minusMonths(1),
                    now);
            case ONE_YEAR -> List.of(
                    now.minusMonths(11),
                    now.minusMonths(9),
                    now.minusMonths(7),
                    now.minusMonths(5),
                    now.minusMonths(3),
                    now.minusMonths(1),
                    now);
            case ALL -> {
                int currentYear = Year.now().getValue();
                yield List.of(
                        LocalDateTime.of(currentYear - 3, 1, 1, 0, 0),
                        LocalDateTime.of(currentYear - 2, 1, 1, 0, 0),
                        LocalDateTime.of(currentYear - 1, 1, 1, 0, 0),
                        LocalDateTime.of(currentYear, 1, 1, 0, 0),
                        now);
            }
        };
    }

    private LocalDateTime resolvePurchaseTime(Holding holding) {
        return holding.getPurchaseAt();
    }

    private BigDecimal holdingValueForHistory(Holding holding) {
        return holding.getPurchasePrice().multiply(holding.getQuantity());
    }
}
