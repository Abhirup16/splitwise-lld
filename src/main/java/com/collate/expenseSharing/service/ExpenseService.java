package com.collate.expenseSharing.service;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.entity.Expense;
import com.collate.expenseSharing.entity.ExpenseSplit;
import com.collate.expenseSharing.entity.Group;
import com.collate.expenseSharing.entity.User;
import com.collate.expenseSharing.repo.ExpenseRepository;
import com.collate.expenseSharing.repo.GroupRepository;
import com.collate.expenseSharing.repo.UserGroupBalanceRepository;
import com.collate.expenseSharing.repo.UserRepository;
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

    public ExpenseService(ExpenseRepository expenseRepository, UserRepository userRepository, 
                          GroupRepository groupRepository, UserGroupBalanceRepository userGroupBalanceRepository) {
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.userGroupBalanceRepository = userGroupBalanceRepository;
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
                .orElseThrow(() -> new RuntimeException("Payer not found"));

        Group group = groupRepository.findById(request.getGroupId())
                .orElseThrow(() -> new RuntimeException("Group not found"));

        Expense expense = new Expense();
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setPayer(payer);
        expense.setGroup(group);
        expense.setIdempotencyKey(request.getIdempotencyKey());

        List<ExpenseSplit> splits = new ArrayList<>();
        BigDecimal totalSplitAmount = BigDecimal.ZERO;
        
        Map<Long, BigDecimal> balanceUpdates = new HashMap<>();

        balanceUpdates.put(payer.getId(), request.getAmount());

        for (AddExpenseRequest.SplitRequest splitRequest : request.getSplits()) {
            User user = userRepository.findById(splitRequest.getUserId())
                    .orElseThrow(() -> new RuntimeException("User in split not found"));

            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setUser(user);
            split.setAmount(splitRequest.getAmount());
            splits.add(split);

            totalSplitAmount = totalSplitAmount.add(splitRequest.getAmount());
            
            balanceUpdates.merge(user.getId(), splitRequest.getAmount().negate(), BigDecimal::add);
        }

        if (totalSplitAmount.compareTo(request.getAmount()) != 0) {
            throw new RuntimeException("Split amounts do not equal the total expense amount");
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
