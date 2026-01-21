package com.collate.expenseSharing.service.strategy;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.enums.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ExactSplitStrategy implements ExpenseSplitStrategy {

    @Override
    public SplitType getSplitType() {
        return SplitType.EXACT;
    }

    @Override
    public Map<Long, BigDecimal> calculateSplits(BigDecimal totalAmount, List<AddExpenseRequest.SplitRequest> splits) {
        Map<Long, BigDecimal> result = new HashMap<>();
        BigDecimal sum = BigDecimal.ZERO;

        for (AddExpenseRequest.SplitRequest split : splits) {
            if (split.getAmount() == null) {
                throw new IllegalArgumentException("Amount is required for EXACT split");
            }
            result.put(split.getUserId(), split.getAmount());
            sum = sum.add(split.getAmount());
        }

        if (sum.compareTo(totalAmount) != 0) {
            throw new IllegalArgumentException("Sum of split amounts (" + sum + ") does not equal total amount (" + totalAmount + ")");
        }

        return result;
    }
}

