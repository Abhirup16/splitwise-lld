package com.collate.expenseSharing.dto;

import java.math.BigDecimal;

public interface UserBalanceDTO {
    Long getUserId();
    String getUserName();
    BigDecimal getBalance();
}

