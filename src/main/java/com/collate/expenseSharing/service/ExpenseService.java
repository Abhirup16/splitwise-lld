package com.collate.expenseSharing.service;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.entity.Expense;
import com.collate.expenseSharing.entity.ExpenseSplit;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final GroupRepository groupRepository;
    private final UserGroupBalanceRepository userGroupBalanceRepository;
    private final ExpenseSplitStrategyFactory strategyFactory;

    public ExpenseService(ExpenseRepository expenseRepository, UserRepository userRepository, 
                          GroupRepository groupRepository, UserGroupBalanceRepository userGroupBalanceRepository,
                          ExpenseSplitStrategyFactory strategyFactory) {
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.userGroupBalanceRepository = userGroupBalanceRepository;
        this.strategyFactory = strategyFactory;
    }

    @Transactional
    public Expense addExpense(AddExpenseRequest request) {
        if (request.getIdempotencyKey() != null) {
            Optional<Expense> existingExpense = expenseRepository.findByIdempotencyKey(request.getIdempotencyKey());
            if (existingExpense.isPresent()) {
                return existingExpense.get();
            }
        }

        User payer = userRepository.findById(request.getPayerId())
                .orElseThrow(() -> new ResourceNotFoundException("Payer not found with ID: " + request.getPayerId()));

        Group group = groupRepository.findById(request.getGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with ID: " + request.getGroupId()));

        Expense expense = new Expense();
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setPayer(payer);
        expense.setGroup(group);
        expense.setIdempotencyKey(request.getIdempotencyKey());
        expense.setType(request.getType() != null ? request.getType() : ExpenseType.EXPENSE);

        SplitType splitType = request.getSplitType() != null ? request.getSplitType() : SplitType.EXACT;
        ExpenseSplitStrategy strategy = strategyFactory.getStrategy(splitType);
        
        Map<Long, BigDecimal> splitAmounts = strategy.calculateSplits(request.getAmount(), request.getSplits());

        List<ExpenseSplit> splits = new ArrayList<>();
        Map<Long, BigDecimal> balanceUpdates = new HashMap<>();

        balanceUpdates.put(payer.getId(), request.getAmount());

        for (Map.Entry<Long, BigDecimal> entry : splitAmounts.entrySet()) {
            Long userId = entry.getKey();
            BigDecimal amount = entry.getValue();

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User in split not found with ID: " + userId));

            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setUser(user);
            split.setAmount(amount);
            splits.add(split);

            balanceUpdates.merge(userId, amount.negate(), BigDecimal::add);
        }

        balanceUpdates.keySet().stream()
                .sorted()
                .forEach(userId -> {
                    BigDecimal changeAmount = balanceUpdates.get(userId);                    
                    userGroupBalanceRepository.upsertBalance(userId, group.getId(), changeAmount);
                });

        expense.setSplits(splits);
        
        try {
            return expenseRepository.save(expense);
        } catch (DataIntegrityViolationException e) {
            if (request.getIdempotencyKey() != null) {
                return expenseRepository.findByIdempotencyKey(request.getIdempotencyKey())
                        .orElseThrow(() -> new RuntimeException("Duplicate expense failed but could not retrieve original"));
            }
            throw e;
        }
    }
}
