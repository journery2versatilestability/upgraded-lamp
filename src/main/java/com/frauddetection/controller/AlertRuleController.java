package com.frauddetection.controller;

import com.frauddetection.model.FraudAlert;
import com.frauddetection.model.FraudRule;
import com.frauddetection.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AlertRuleController {

    @Autowired
    private TransactionService transactionService;

    // ===== Alerts =====
    @GetMapping("/alerts")
    public String alerts(Model model) {
        model.addAttribute("alerts", transactionService.getAllAlerts());
        model.addAttribute("unresolvedCount", transactionService.getUnresolvedAlerts().size());
        return "alerts";
    }

    @PostMapping("/alerts/{id}/resolve")
    public String resolveAlert(@PathVariable Long id,
                               @RequestParam String resolvedBy,
                               @RequestParam String resolution,
                               RedirectAttributes ra) {
        transactionService.resolveAlert(id, resolvedBy, resolution);
        ra.addFlashAttribute("success", "Alert resolved successfully!");
        return "redirect:/alerts";
    }

    // ===== Rules =====
    @GetMapping("/rules")
    public String rules(Model model) {
        model.addAttribute("rules", transactionService.getAllRules());
        return "rules";
    }

    @GetMapping("/rules/new")
    public String newRuleForm(Model model) {
        model.addAttribute("rule", new FraudRule());
        return "rule-form";
    }

    @PostMapping("/rules/save")
    public String saveRule(@ModelAttribute FraudRule rule, RedirectAttributes ra) {
        transactionService.saveRule(rule);
        ra.addFlashAttribute("success", "Rule saved successfully!");
        return "redirect:/rules";
    }

    @GetMapping("/rules/{id}/toggle")
    public String toggleRule(@PathVariable Long id, RedirectAttributes ra) {
        FraudRule rule = transactionService.toggleRule(id);
        ra.addFlashAttribute("success", "Rule " + (rule.isEnabled() ? "enabled" : "disabled"));
        return "redirect:/rules";
    }

    @GetMapping("/rules/{id}/delete")
    public String deleteRule(@PathVariable Long id, RedirectAttributes ra) {
        transactionService.deleteRule(id);
        ra.addFlashAttribute("success", "Rule deleted!");
        return "redirect:/rules";
    }
}

