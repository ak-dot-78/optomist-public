package com.optomist.backend_app.controller;
import java.util.UUID;
import com.optomist.backend_app.dto.AccountSummaryResponse;
import com.optomist.backend_app.dto.AnnualReturnResponse;
import com.optomist.backend_app.dto.DashboardOverviewResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;    
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.optomist.backend_app.dto.AccountHistoryResponse;
import com.optomist.backend_app.dto.AccountResponse;
import com.optomist.backend_app.service.AccountService;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    @Autowired
    private AccountService accountService;

    @GetMapping("/summary")
    public ResponseEntity<AccountSummaryResponse> getAccountSummary() {
        return ResponseEntity.ok(accountService.getCurrentAccountSummary());
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardOverviewResponse> getDashboardOverview() {
        return ResponseEntity.ok(accountService.getCurrentDashboardOverview());
    }

    @GetMapping("/annual-return")
    public ResponseEntity<AnnualReturnResponse> getAnnualReturn() {
        return ResponseEntity.ok(accountService.getCurrentAnnualReturn());
    }

    @GetMapping("/current")
    public ResponseEntity<AccountResponse> getCurrentAccount() {
        return ResponseEntity.ok(accountService.getCurrentAccount());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(@PathVariable UUID id) { 
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @GetMapping("/current/history")
    public ResponseEntity<AccountHistoryResponse> getCurrentAccountHistory(
        @RequestParam(defaultValue = "all") String market,
        @RequestParam(defaultValue = "1m") String range
    ) {
        return ResponseEntity.ok(accountService.getCurrentAccountHistory(market, range));
    }
}
