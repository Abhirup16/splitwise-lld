package com.collate.expenseSharing;

import com.collate.expenseSharing.dto.AddExpenseRequest;
import com.collate.expenseSharing.dto.SettlementTransaction;
import com.collate.expenseSharing.entity.Group;
import com.collate.expenseSharing.entity.User;
import com.collate.expenseSharing.repo.ExpenseRepository;
import com.collate.expenseSharing.repo.GroupRepository;
import com.collate.expenseSharing.repo.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseSharingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
        groupRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void testDebtSimplificationFlow() throws Exception {
        User userA = userRepository.save(new User("User A", "a@test.com"));
        User userB = userRepository.save(new User("User B", "b@test.com"));
        User userC = userRepository.save(new User("User C", "c@test.com"));

        Group group = new Group("Trip to Bangkok");
        group = groupRepository.save(group);

        addExpense(userA, group, List.of(userB), BigDecimal.valueOf(40));

        addExpense(userB, group, List.of(userC), BigDecimal.valueOf(40));

        addExpense(userC, group, List.of(userA), BigDecimal.valueOf(10));

        MvcResult result = mockMvc.perform(get("/api/groups/" + group.getId() + "/settlements"))
                .andExpect(status().isOk())
                .andReturn();

        String content = result.getResponse().getContentAsString();
        SettlementTransaction[] transactions = objectMapper.readValue(content, SettlementTransaction[].class);

        assertEquals(1, transactions.length);
        SettlementTransaction txn = transactions[0];
        
        assertEquals(userC.getId(), txn.getFromUserId());
        assertEquals(userA.getId(), txn.getToUserId());
        assertEquals(0, BigDecimal.valueOf(30.0).compareTo(txn.getAmount())); // Use float comparison carefully or compare strings/bigdecimals
    }

    private void addExpense(User payer, Group group, List<User> splitUsers, BigDecimal amount) throws Exception {
        AddExpenseRequest request = new AddExpenseRequest();
        request.setDescription("Expense by " + payer.getName());
        request.setAmount(amount);
        request.setPayerId(payer.getId());
        request.setGroupId(group.getId());
        
        List<AddExpenseRequest.SplitRequest> splits = new ArrayList<>();

        for (User user : splitUsers) {
            AddExpenseRequest.SplitRequest split = new AddExpenseRequest.SplitRequest();
            split.setUserId(user.getId());
            split.setAmount(amount.divide(BigDecimal.valueOf(splitUsers.size())));
            splits.add(split);
        }
        request.setSplits(splits);

        mockMvc.perform(post("/api/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}

