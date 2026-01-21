package com.collate.expenseSharing.service.strategy;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.enums.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class EqualSplitStrategy implements ExpenseSplitStrategy {

    @Override
    public SplitType getSplitType() {
        return SplitType.EQUAL;
    }

    @Override
    public Map<Long, BigDecimal> calculateSplits(BigDecimal totalAmount, List<AddExpenseRequest.SplitRequest> splits) {
        Map<Long, BigDecimal> result = new HashMap<>();
        int count = splits.size();
        if (count == 0) return result;

        BigDecimal splitAmount = totalAmount.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
        BigDecimal remainder = totalAmount.subtract(splitAmount.multiply(BigDecimal.valueOf(count)));

        for (int i = 0; i < count; i++) {
            BigDecimal amount = splitAmount;
            if (i == 0) {
                // Give remainder to the first person (or handle differently)
                amount = amount.add(remainder);
            }
            result.put(splits.get(i).getUserId(), amount);
        }

        return result;
    }
}

