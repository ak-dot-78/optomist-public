package com.optomist.backend_app.controller;

import com.optomist.backend_app.service.InstrumentService;
import com.optomist.backend_app.dto.PriceAndChangeResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/instruments")
@Validated
public class InstrumentController {

    @Autowired
    private InstrumentService instrumentService;

    @GetMapping
    public ResponseEntity<BigDecimal> getLivePrice(@RequestParam String ticker) {
        return ResponseEntity.ok(instrumentService.getLivePrice(ticker));
    }

    @GetMapping("/price-change")
    public ResponseEntity<PriceAndChangeResponse> getLivePriceAndPercentageChange(@RequestParam String ticker) {
        return ResponseEntity.ok(instrumentService.getLivePriceAndPercentageChange(ticker));
    }

    @GetMapping("/week")
    public ResponseEntity<List<BigDecimal>> getPricesOverLastWeek(@RequestParam String ticker) {
        return ResponseEntity.ok(instrumentService.getPricesOverLastWeek(ticker));
    }
}