package com.collate.expenseSharing.service.strategy;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.enums.SplitType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface ExpenseSplitStrategy {
    SplitType getSplitType();
    
    Map<Long, BigDecimal> calculateSplits(BigDecimal totalAmount, List<AddExpenseRequest.SplitRequest> splits);
}
