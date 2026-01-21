package com.collate.expenseSharing.service.strategy;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.enums.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class PercentageSplitStrategy implements ExpenseSplitStrategy {

    @Override
    public SplitType getSplitType() {
        return SplitType.PERCENTAGE;
    }

    @Override
    public Map<Long, BigDecimal> calculateSplits(BigDecimal totalAmount, List<AddExpenseRequest.SplitRequest> splits) {
         throw new UnsupportedOperationException("Percentage split not yet implemented");
    }
}

