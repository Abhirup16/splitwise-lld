package com.collate.expenseSharing.service.strategy;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.enums.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class ExpenseSplitStrategyFactory {

    private final Map<SplitType, ExpenseSplitStrategy> strategies;

    public ExpenseSplitStrategyFactory(List<ExpenseSplitStrategy> strategyList) {
        this.strategies = new java.util.EnumMap<>(SplitType.class);
        for (ExpenseSplitStrategy strategy : strategyList) {
            this.strategies.put(strategy.getSplitType(), strategy);
        }
    }

    public ExpenseSplitStrategy getStrategy(SplitType splitType) {
        ExpenseSplitStrategy strategy = strategies.get(splitType);
        if (strategy == null) {
            throw new IllegalArgumentException("No strategy found for split type: " + splitType);
        }
        return strategy;
    }
}

