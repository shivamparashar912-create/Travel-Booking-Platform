package com.Travel.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a payment transaction associated with a travel booking.
 */
public class Transaction {

    private int id;
    private Integer bookingId;
    private int userId;
    private String userEmail;
    private String itemName;
    private String paymentId;
    private String orderId;
    private BigDecimal amount;
    private String currency;
    private String status;
    private LocalDateTime createdAt;

    /**
     * Creates an empty {@link Transaction} instance.
     */
    public Transaction() {
    }

    /**
     * Creates a {@link Transaction} with payment gateway details.
     *
     * @param bookingId associated booking ID (nullable)
     * @param userEmail payer email address
     * @param itemName  booked item description
     * @param paymentId gateway payment identifier (e.g., Razorpay payment ID)
     * @param orderId   gateway order identifier
     * @param amount    payment amount
     * @param currency  three-letter ISO currency code (e.g., {@code INR})
     * @param status    transaction status (e.g., {@code success}, {@code failed})
     */
    public Transaction(Integer bookingId, String userEmail, String itemName, String paymentId,
                       String orderId, BigDecimal amount, String currency, String status) {
        this.bookingId = bookingId;
        this.userEmail = userEmail;
        this.itemName = itemName;
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
    }

    /**
     * Returns the transaction's database ID.
     *
     * @return transaction ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the transaction's database ID.
     *
     * @param id transaction ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Returns the associated booking ID, if any.
     *
     * @return booking ID or {@code null}
     */
    public Integer getBookingId() {
        return bookingId;
    }

    /**
     * Sets the associated booking ID.
     *
     * @param bookingId booking ID or {@code null}
     */
    public void setBookingId(Integer bookingId) {
        this.bookingId = bookingId;
    }

    /**
     * Returns the database ID of the user who paid.
     *
     * @return user ID
     */
    public int getUserId() {
        return userId;
    }

    /**
     * Sets the database ID of the user who paid.
     *
     * @param userId user ID
     */
    public void setUserId(int userId) {
        this.userId = userId;
    }

    /**
     * Returns the payer's email address.
     *
     * @return user email
     */
    public String getUserEmail() {
        return userEmail;
    }

    /**
     * Sets the payer's email address.
     *
     * @param userEmail user email
     */
    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    /**
     * Returns the booked item description.
     *
     * @return item name
     */
    public String getItemName() {
        return itemName;
    }

    /**
     * Sets the booked item description.
     *
     * @param itemName item name
     */
    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    /**
     * Returns the payment gateway's payment ID.
     *
     * @return payment ID
     */
    public String getPaymentId() {
        return paymentId;
    }

    /**
     * Sets the payment gateway's payment ID.
     *
     * @param paymentId payment ID
     */
    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    /**
     * Returns the payment gateway's order ID.
     *
     * @return order ID
     */
    public String getOrderId() {
        return orderId;
    }

    /**
     * Sets the payment gateway's order ID.
     *
     * @param orderId order ID
     */
    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    /**
     * Returns the transaction amount.
     *
     * @return monetary amount
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Sets the transaction amount.
     *
     * @param amount monetary amount
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    /**
     * Returns the transaction currency code.
     *
     * @return currency code
     */
    public String getCurrency() {
        return currency;
    }

    /**
     * Sets the transaction currency code.
     *
     * @param currency currency code
     */
    public void setCurrency(String currency) {
        this.currency = currency;
    }

    /**
     * Returns the transaction status.
     *
     * @return status string
     */
    public String getStatus() {
        return status;
    }

    /**
     * Sets the transaction status.
     *
     * @param status status string
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * Returns the creation timestamp of this transaction.
     *
     * @return creation timestamp
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets the creation timestamp of this transaction.
     *
     * @param createdAt creation timestamp
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
