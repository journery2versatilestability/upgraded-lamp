package com.frauddetection.controller;

import com.frauddetection.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@Controller
public class DashboardController {

    @Autowired
    private TransactionService transactionService;

    @GetMapping("/")
    public String dashboard(Model model) {
        Map<String, Object> stats = transactionService.getDashboardStats();
        model.addAttribute("stats", stats);
        model.addAttribute("recentTxns", transactionService.getAllTransactions());
        model.addAttribute("alerts", transactionService.getUnresolvedAlerts());
        return "dashboard";
    }
}

