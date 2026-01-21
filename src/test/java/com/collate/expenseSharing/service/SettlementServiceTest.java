package com.collate.expenseSharing.service;

import com.collate.expenseSharing.dto.SettlementTransaction;
import com.collate.expenseSharing.entity.Group;
import com.collate.expenseSharing.entity.User;
import com.collate.expenseSharing.entity.UserGroupBalance;
import com.collate.expenseSharing.repo.UserGroupBalanceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettlementServiceTest {

    @Mock
    private UserGroupBalanceRepository userGroupBalanceRepository;

    @InjectMocks
    private SettlementService settlementService;

    @Test
    void calculateSettlements_SimpleScenario() {


        User alice = new User("Alice", "a@test.com"); alice.setId(1L);
        User bob = new User("Bob", "b@test.com"); bob.setId(2L);
        Group group = new Group("Trip"); group.setId(1L);

        UserGroupBalance b1 = new UserGroupBalance(alice, group, BigDecimal.valueOf(100));
        UserGroupBalance b2 = new UserGroupBalance(bob, group, BigDecimal.valueOf(-100));

        when(userGroupBalanceRepository.findByGroupId(1L)).thenReturn(Arrays.asList(b1, b2));

        List<SettlementTransaction> settlements = settlementService.calculateSettlements(1L);

        assertEquals(1, settlements.size());
        SettlementTransaction tx = settlements.get(0);
        assertEquals(bob.getId(), tx.getFromUserId());
        assertEquals(alice.getId(), tx.getToUserId());
        assertEquals(BigDecimal.valueOf(100), tx.getAmount());
    }

    @Test
    void calculateSettlements_MultiUserScenario() {


        User a = new User("A", "a"); a.setId(1L);
        User b = new User("B", "b"); b.setId(2L);
        User c = new User("C", "c"); c.setId(3L);
        Group g = new Group("G"); g.setId(1L);

        UserGroupBalance ba = new UserGroupBalance(a, g, BigDecimal.valueOf(-50));
        UserGroupBalance bb = new UserGroupBalance(b, g, BigDecimal.valueOf(-50));
        UserGroupBalance bc = new UserGroupBalance(c, g, BigDecimal.valueOf(100));

        when(userGroupBalanceRepository.findByGroupId(1L)).thenReturn(Arrays.asList(ba, bb, bc));

        List<SettlementTransaction> settlements = settlementService.calculateSettlements(1L);

        assertEquals(2, settlements.size());
        

        SettlementTransaction tx1 = settlements.stream()
            .filter(t -> t.getFromUserId().equals(a.getId()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Transaction for User A not found"));
        assertEquals(c.getId(), tx1.getToUserId());
        assertEquals(BigDecimal.valueOf(50), tx1.getAmount());


        SettlementTransaction tx2 = settlements.stream()
            .filter(t -> t.getFromUserId().equals(b.getId()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Transaction for User B not found"));
        assertEquals(c.getId(), tx2.getToUserId());
        assertEquals(BigDecimal.valueOf(50), tx2.getAmount());

        BigDecimal totalSettled = settlements.stream()
                .map(SettlementTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(BigDecimal.valueOf(100), totalSettled);
    }
}
