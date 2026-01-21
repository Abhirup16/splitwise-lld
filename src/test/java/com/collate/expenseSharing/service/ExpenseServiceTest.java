package com.collate.expenseSharing.service;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.entity.Expense;
import com.collate.expenseSharing.entity.Group;
import com.collate.expenseSharing.entity.User;
import com.collate.expenseSharing.enums.ExpenseType;
import com.collate.expenseSharing.enums.SplitType;
import com.collate.expenseSharing.exception.ResourceNotFoundException;
import com.collate.expenseSharing.repo.ExpenseRepository;
import com.collate.expenseSharing.repo.GroupRepository;
import com.collate.expenseSharing.repo.UserGroupBalanceRepository;
import com.collate.expenseSharing.repo.UserRepository;
import com.collate.expenseSharing.service.strategy.ExpenseSplitStrategy;
import com.collate.expenseSharing.service.strategy.ExpenseSplitStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private GroupRepository groupRepository;
    @Mock
    private UserGroupBalanceRepository userGroupBalanceRepository;
    @Mock
    private ExpenseSplitStrategyFactory strategyFactory;
    @Mock
    private ExpenseSplitStrategy strategy;

    @InjectMocks
    private ExpenseService expenseService;

    private User payer;
    private User user1;
    private User user2;
    private Group group;

    @BeforeEach
    void setUp() {
        payer = new User("Payer", "payer@test.com");
        payer.setId(1L);

        user1 = new User("User1", "user1@test.com");
        user1.setId(2L);

        user2 = new User("User2", "user2@test.com");
        user2.setId(3L);

        group = new Group("Test Group");
        group.setId(1L);
    }

    @Test
    void addExpense_HappyPath_ExactSplit() {
        AddExpenseRequest request = new AddExpenseRequest();
        request.setAmount(BigDecimal.valueOf(100));
        request.setDescription("Dinner");
        request.setPayerId(payer.getId());
        request.setGroupId(group.getId());
        request.setSplitType(SplitType.EXACT);
        request.setType(ExpenseType.EXPENSE);
        
        List<AddExpenseRequest.SplitRequest> splits = new ArrayList<>();
        AddExpenseRequest.SplitRequest split1 = new AddExpenseRequest.SplitRequest();
        split1.setUserId(user1.getId());
        split1.setAmount(BigDecimal.valueOf(50));
        splits.add(split1);
        
        AddExpenseRequest.SplitRequest split2 = new AddExpenseRequest.SplitRequest();
        split2.setUserId(user2.getId());
        split2.setAmount(BigDecimal.valueOf(50));
        splits.add(split2);
        
        request.setSplits(splits);

        Map<Long, BigDecimal> calculatedSplits = new HashMap<>();
        calculatedSplits.put(user1.getId(), BigDecimal.valueOf(50));
        calculatedSplits.put(user2.getId(), BigDecimal.valueOf(50));

        when(userRepository.findById(payer.getId())).thenReturn(Optional.of(payer));
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        when(strategyFactory.getStrategy(SplitType.EXACT)).thenReturn(strategy);
        when(strategy.calculateSplits(any(), any())).thenReturn(calculatedSplits);
        when(userRepository.findById(user1.getId())).thenReturn(Optional.of(user1));
        when(userRepository.findById(user2.getId())).thenReturn(Optional.of(user2));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> {
            Expense e = invocation.getArgument(0);
            e.setId(100L);
            return e;
        });

        Expense result = expenseService.addExpense(request);

        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals(BigDecimal.valueOf(100), result.getAmount());
        assertEquals(2, result.getSplits().size());
        
        verify(userGroupBalanceRepository).upsertBalance(payer.getId(), group.getId(), BigDecimal.valueOf(100));
        verify(userGroupBalanceRepository).upsertBalance(user1.getId(), group.getId(), BigDecimal.valueOf(-50));
        verify(userGroupBalanceRepository).upsertBalance(user2.getId(), group.getId(), BigDecimal.valueOf(-50));
    }

    @Test
    void addExpense_IdempotencyKey_ReturnsExisting() {
        String idempotencyKey = "unique-key-123";
        AddExpenseRequest request = new AddExpenseRequest();
        request.setIdempotencyKey(idempotencyKey);
        
        Expense existingExpense = new Expense();
        existingExpense.setId(55L);
        existingExpense.setIdempotencyKey(idempotencyKey);

        when(expenseRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.of(existingExpense));

        Expense result = expenseService.addExpense(request);

        assertEquals(55L, result.getId());
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void addExpense_UserNotFound_ThrowsException() {
        AddExpenseRequest request = new AddExpenseRequest();
        request.setIdempotencyKey("key1");
        request.setPayerId(999L); 

        when(expenseRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> expenseService.addExpense(request));
    }

    @Test
    void addExpense_GroupNotFound_ThrowsException() {
        AddExpenseRequest request = new AddExpenseRequest();
        request.setPayerId(payer.getId());
        request.setGroupId(999L);
        request.setIdempotencyKey("key2");

        when(expenseRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(userRepository.findById(payer.getId())).thenReturn(Optional.of(payer));
        when(groupRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> expenseService.addExpense(request));
    }

    @Test
    void addExpense_DuplicateKeyConcurrent_HandlesException() {
        AddExpenseRequest request = new AddExpenseRequest();
        request.setIdempotencyKey("race-condition-key");
        request.setAmount(BigDecimal.TEN);
        request.setPayerId(payer.getId());
        request.setGroupId(group.getId());
        request.setSplits(Collections.emptyList());

        Expense savedByOtherThread = new Expense();
        savedByOtherThread.setId(77L);

        when(expenseRepository.findByIdempotencyKey(any()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(savedByOtherThread));

        when(userRepository.findById(payer.getId())).thenReturn(Optional.of(payer));
        when(groupRepository.findById(group.getId())).thenReturn(Optional.of(group));
        when(strategyFactory.getStrategy(any())).thenReturn(strategy);
        when(strategy.calculateSplits(any(), any())).thenReturn(Collections.emptyMap());
        
        when(expenseRepository.save(any())).thenThrow(new DataIntegrityViolationException("Constraint violation"));

        Expense result = expenseService.addExpense(request);

        assertEquals(77L, result.getId());
    }
}
