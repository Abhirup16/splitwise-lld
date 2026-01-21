package com.collate.expenseSharing.dto;

import com.collate.expenseSharing.enums.ExpenseType;
import com.collate.expenseSharing.enums.SplitType;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class AddExpenseRequest {
    private String description;
    private BigDecimal amount;
    private Long payerId;
    private Long groupId;
    private String idempotencyKey;
    private ExpenseType type; 
    private SplitType splitType;
    private List<SplitRequest> splits;

    @Data
    public static class SplitRequest {
        private Long userId;
        private BigDecimal amount;
        private BigDecimal percentage; 
    }
}
