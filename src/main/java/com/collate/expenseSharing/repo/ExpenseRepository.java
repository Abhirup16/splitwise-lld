package com.collate.expenseSharing.repo;

import com.collate.expenseSharing.dto.UserBalanceDTO;
import com.collate.expenseSharing.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByGroupId(Long groupId);

    Optional<Expense> findByIdempotencyKey(String idempotencyKey);

    @Query(value = """
        SELECT 
            u.id as userId, 
            u.name as userName, 
            (COALESCE(paid.total, 0) - COALESCE(owed.total, 0)) as balance
        FROM users u
        LEFT JOIN (
            SELECT payer_id, SUM(amount) as total 
            FROM expenses 
            WHERE group_id = :groupId 
            GROUP BY payer_id
        ) paid ON u.id = paid.payer_id
        LEFT JOIN (
            SELECT es.user_id, SUM(es.amount) as total 
            FROM expense_splits es 
            JOIN expenses e ON es.expense_id = e.id 
            WHERE e.group_id = :groupId 
            GROUP BY es.user_id
        ) owed ON u.id = owed.user_id
        WHERE (paid.total IS NOT NULL OR owed.total IS NOT NULL)
        AND (COALESCE(paid.total, 0) - COALESCE(owed.total, 0)) != 0
        """, nativeQuery = true)
    List<UserBalanceDTO> findUserBalancesByGroupId(@Param("groupId") Long groupId);
}
