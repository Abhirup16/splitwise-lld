package com.collate.expenseSharing.controller;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.dto.SettlementTransaction;
import com.collate.expenseSharing.entity.Expense;
import com.collate.expenseSharing.service.ExpenseService;
import com.collate.expenseSharing.service.SettlementService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("v1/api")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final SettlementService settlementService;

    public ExpenseController(ExpenseService expenseService, SettlementService settlementService) {
        this.expenseService = expenseService;
        this.settlementService = settlementService;
    }

    @PostMapping("/expenses")
    public Expense addExpense(@RequestBody AddExpenseRequest request) {
        return expenseService.addExpense(request);
    }

    @GetMapping("/groups/{groupId}/settlements")
    public List<SettlementTransaction> getSettlements(@PathVariable Long groupId) {
        return settlementService.calculateSettlements(groupId);
    }
}

