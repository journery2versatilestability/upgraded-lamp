package com.frauddetection.controller;

import com.frauddetection.model.Transaction;
import com.frauddetection.model.enums.TransactionStatus;
import com.frauddetection.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/transactions")
public class TransactionController {

    @Autowired
    private TransactionService transactionService;

    @GetMapping
    public String listAll(Model model) {
        model.addAttribute("transactions", transactionService.getAllTransactions());
        return "transactions";
    }

    @GetMapping("/flagged")
    public String flagged(Model model) {
        model.addAttribute("transactions", transactionService.getFlaggedTransactions());
        model.addAttribute("pageTitle", "Flagged Transactions");
        return "transactions";
    }

    @GetMapping("/fraudulent")
    public String fraudulent(Model model) {
        model.addAttribute("transactions", transactionService.getFraudulentTransactions());
        model.addAttribute("pageTitle", "Confirmed Fraud");
        return "transactions";
    }

    @GetMapping("/new")
    public String newTransactionForm(Model model) {
        model.addAttribute("transaction", new Transaction());
        return "transaction-form";
    }

    @PostMapping("/process")
    public String processTransaction(@ModelAttribute Transaction txn, RedirectAttributes ra) {
        Transaction result = transactionService.processTransaction(txn);
        if (result.getRiskScore() >= 75) {
            ra.addFlashAttribute("danger", "🚨 Transaction BLOCKED! Risk Score: " + result.getRiskScore());
        } else if (result.getRiskScore() >= 50) {
            ra.addFlashAttribute("warning", "⚠️ Transaction FLAGGED for review. Risk Score: " + result.getRiskScore());
        } else {
            ra.addFlashAttribute("success", "✅ Transaction APPROVED. Risk Score: " + result.getRiskScore());
        }
        return "redirect:/transactions/" + result.getId();
    }

    @GetMapping("/{id}")
    public String viewTransaction(@PathVariable Long id, Model model) {
        Transaction txn = transactionService.getById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
        model.addAttribute("txn", txn);
        return "transaction-detail";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam String reviewer,
                               RedirectAttributes ra) {
        transactionService.updateStatus(id, TransactionStatus.valueOf(status), reviewer);
        ra.addFlashAttribute("success", "Transaction status updated to " + status);
        return "redirect:/transactions/" + id;
    }
}

