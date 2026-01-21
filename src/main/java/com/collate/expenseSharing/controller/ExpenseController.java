package com.collate.expenseSharing.controller;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.dto.ApiResponse;
import com.collate.expenseSharing.dto.SettlementTransaction;
import com.collate.expenseSharing.entity.Expense;
import com.collate.expenseSharing.service.ExpenseService;
import com.collate.expenseSharing.service.SettlementService;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<ApiResponse<String>> addExpense(@RequestBody AddExpenseRequest request) {
        Expense expense = expenseService.addExpense(request);
        return ResponseEntity.ok(ApiResponse.success("Expense added successfully", "Expense ID: " + expense.getId()));
    }

    @GetMapping("/groups/{groupId}/settlements")
    public ResponseEntity<ApiResponse<List<SettlementTransaction>>> getSettlements(@PathVariable("groupId") Long groupId) {
        List<SettlementTransaction> settlements = settlementService.calculateSettlements(groupId);
        return ResponseEntity.ok(ApiResponse.success("Settlements calculated successfully", settlements));
    }
}
