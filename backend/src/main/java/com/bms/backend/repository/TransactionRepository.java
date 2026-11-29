package com.bms.backend.repository;

import com.bms.backend.entity.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Integer> {

    @Query("SELECT t FROM Transaction t WHERE t.fromAccount.accountId = :accountId OR t.toAccount.accountId = :accountId ORDER BY t.createdAt DESC")
    List<Transaction> findByAccountIdOrderByCreatedAtDesc(@Param("accountId") Integer accountId, Pageable pageable);

    @Query(value = "SELECT COUNT(*) FROM transactions WHERE from_account_id = :accountId AND type = 'TRANSFER' AND created_at >= NOW() - INTERVAL :minutes MINUTE", nativeQuery = true)
    int countRecentTransfers(@Param("accountId") Integer accountId, @Param("minutes") int minutes);

    @Query(value = "SELECT COALESCE(STDDEV_POP(amount), 0.0) FROM transactions WHERE from_account_id = :accountId AND type = 'TRANSFER' AND status = 'SUCCESS'", nativeQuery = true)
    double getTransferStdDev(@Param("accountId") Integer accountId);

    @Query(value = "SELECT COALESCE(AVG(amount), 0.0) FROM transactions WHERE from_account_id = :accountId AND type = 'TRANSFER' AND status = 'SUCCESS'", nativeQuery = true)
    double getTransferMean(@Param("accountId") Integer accountId);
}
