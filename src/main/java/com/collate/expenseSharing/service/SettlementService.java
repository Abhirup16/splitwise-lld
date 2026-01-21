package com.collate.expenseSharing.service;

import com.collate.expenseSharing.dto.SettlementTransaction;
import com.collate.expenseSharing.entity.UserGroupBalance;
import com.collate.expenseSharing.repo.UserGroupBalanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class SettlementService {

    private final UserGroupBalanceRepository userGroupBalanceRepository;

    public SettlementService(UserGroupBalanceRepository userGroupBalanceRepository) {
        this.userGroupBalanceRepository = userGroupBalanceRepository;
    }

    @Transactional(readOnly = true)
    public List<SettlementTransaction> calculateSettlements(Long groupId) {
        List<UserGroupBalance> userBalances = userGroupBalanceRepository.findByGroupId(groupId);
        
        Map<Long, BigDecimal> balances = new HashMap<>();
        Map<Long, String> userNames = new HashMap<>();

        for (UserGroupBalance balanceEntity : userBalances) {
            balances.put(balanceEntity.getUser().getId(), balanceEntity.getBalance());
            userNames.put(balanceEntity.getUser().getId(), balanceEntity.getUser().getName());
        }

        List<Long> debtors = new ArrayList<>();
        List<Long> creditors = new ArrayList<>();

        for (Map.Entry<Long, BigDecimal> entry : balances.entrySet()) {
            if (entry.getValue().compareTo(BigDecimal.ZERO) < 0) {
                debtors.add(entry.getKey());
            } else if (entry.getValue().compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(entry.getKey());
            }
        }

        debtors.sort((id1, id2) -> balances.get(id1).compareTo(balances.get(id2))); 
        creditors.sort((id1, id2) -> balances.get(id2).compareTo(balances.get(id1))); 

        List<SettlementTransaction> settlements = new ArrayList<>();
        int debtorIndex = 0;
        int creditorIndex = 0;

        while (debtorIndex < debtors.size() && creditorIndex < creditors.size()) {
            Long debtorId = debtors.get(debtorIndex);
            Long creditorId = creditors.get(creditorIndex);

            BigDecimal debtorBalance = balances.get(debtorId);
            BigDecimal creditorBalance = balances.get(creditorId);

            BigDecimal amountToSettle = debtorBalance.abs().min(creditorBalance);

            settlements.add(new SettlementTransaction(
                debtorId, 
                userNames.get(debtorId),
                creditorId, 
                userNames.get(creditorId),
                amountToSettle
            ));

            BigDecimal newDebtorBalance = debtorBalance.add(amountToSettle);
            BigDecimal newCreditorBalance = creditorBalance.subtract(amountToSettle);

            balances.put(debtorId, newDebtorBalance);
            balances.put(creditorId, newCreditorBalance);

            if (newDebtorBalance.abs().compareTo(new BigDecimal("0.01")) < 0) {
                debtorIndex++;
            }
            if (newCreditorBalance.abs().compareTo(new BigDecimal("0.01")) < 0) {
                creditorIndex++;
            }
        }

        return settlements;
    }
}
