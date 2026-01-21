package com.collate.expenseSharing.service.strategy;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SplitStrategyTest {

    @Test
    void exactSplit_Valid() {
        ExactSplitStrategy strategy = new ExactSplitStrategy();
        List<AddExpenseRequest.SplitRequest> splits = new ArrayList<>();
        
        AddExpenseRequest.SplitRequest s1 = new AddExpenseRequest.SplitRequest();
        s1.setUserId(1L); s1.setAmount(BigDecimal.valueOf(60));
        splits.add(s1);

        AddExpenseRequest.SplitRequest s2 = new AddExpenseRequest.SplitRequest();
        s2.setUserId(2L); s2.setAmount(BigDecimal.valueOf(40));
        splits.add(s2);

        Map<Long, BigDecimal> result = strategy.calculateSplits(BigDecimal.valueOf(100), splits);

        assertEquals(BigDecimal.valueOf(60), result.get(1L));
        assertEquals(BigDecimal.valueOf(40), result.get(2L));
    }

    @Test
    void exactSplit_InvalidSum_ThrowsException() {
        ExactSplitStrategy strategy = new ExactSplitStrategy();
        List<AddExpenseRequest.SplitRequest> splits = new ArrayList<>();
        
        AddExpenseRequest.SplitRequest s1 = new AddExpenseRequest.SplitRequest();
        s1.setUserId(1L); s1.setAmount(BigDecimal.valueOf(60));
        splits.add(s1);

        assertThrows(IllegalArgumentException.class, () -> 
            strategy.calculateSplits(BigDecimal.valueOf(100), splits)
        );
    }

    @Test
    void equalSplit_EvenDivision() {
        EqualSplitStrategy strategy = new EqualSplitStrategy();
        List<AddExpenseRequest.SplitRequest> splits = new ArrayList<>();
        
        AddExpenseRequest.SplitRequest s1 = new AddExpenseRequest.SplitRequest(); s1.setUserId(1L);
        AddExpenseRequest.SplitRequest s2 = new AddExpenseRequest.SplitRequest(); s2.setUserId(2L);
        splits.add(s1);
        splits.add(s2);

        Map<Long, BigDecimal> result = strategy.calculateSplits(BigDecimal.valueOf(100), splits);

        assertEquals(BigDecimal.valueOf(50.00).setScale(2), result.get(1L));
        assertEquals(BigDecimal.valueOf(50.00).setScale(2), result.get(2L));
    }

    @Test
    void equalSplit_RemainderHandling() {
        EqualSplitStrategy strategy = new EqualSplitStrategy();
        List<AddExpenseRequest.SplitRequest> splits = new ArrayList<>();
        
        splits.add(createSplit(1L));
        splits.add(createSplit(2L));
        splits.add(createSplit(3L));

        Map<Long, BigDecimal> result = strategy.calculateSplits(BigDecimal.valueOf(100), splits);

        assertEquals(BigDecimal.valueOf(33.34), result.get(1L));
        assertEquals(BigDecimal.valueOf(33.33), result.get(2L));
        assertEquals(BigDecimal.valueOf(33.33), result.get(3L));
        
        BigDecimal total = result.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(BigDecimal.valueOf(100.00).setScale(2), total);
    }

    private AddExpenseRequest.SplitRequest createSplit(Long userId) {
        AddExpenseRequest.SplitRequest s = new AddExpenseRequest.SplitRequest();
        s.setUserId(userId);
        return s;
    }
}

