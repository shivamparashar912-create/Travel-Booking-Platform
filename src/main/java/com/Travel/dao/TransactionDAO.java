package com.Travel.dao;

import com.Travel.model.Transaction;

import java.util.List;

/**
 * Data Access Object interface for payment {@link Transaction} persistence.
 */
public interface TransactionDAO {

    /**
     * Persists a verified payment transaction record and populates its generated ID.
     *
     * @param transaction transaction entity to save
     * @return saved transaction with generated ID
     */
    Transaction save(Transaction transaction);

    /**
     * Retrieves all transactions belonging to the user with the given email address.
     *
     * @param email user email address
     * @return list of transactions ordered newest first
     */
    List<Transaction> findByUserEmail(String email);
}
