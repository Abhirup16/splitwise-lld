package com.collate.expenseSharing.repo;

import com.collate.expenseSharing.entity.UserGroupBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface UserGroupBalanceRepository extends JpaRepository<UserGroupBalance, Long> {

    List<UserGroupBalance> findByGroupId(Long groupId);

    @Modifying
    @Query(value = """
        INSERT INTO user_group_balances (user_id, group_id, balance)
        VALUES (:userId, :groupId, :amount)
        ON CONFLICT (user_id, group_id)
        DO UPDATE SET balance = user_group_balances.balance + :amount
        """, nativeQuery = true)
    void upsertBalance(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("amount") BigDecimal amount);
}
