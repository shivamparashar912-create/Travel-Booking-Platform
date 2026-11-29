package com.Travel.service;

import com.Travel.config.AppConfig;
import com.Travel.dao.BookingDAO;
import com.Travel.dao.TransactionDAO;
import com.Travel.exception.AuthenticationException;
import com.Travel.model.Booking;
import com.Travel.model.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Razorpay HMAC-SHA256 signature verification in {@link RazorpayService}.
 */
@ExtendWith(MockitoExtension.class)
class RazorpayServiceTest {

    private static final String TEST_SECRET = "unit_test_razorpay_secret";

    @Mock
    private HttpClient httpClient;

    @Mock
    private TransactionDAO transactionDAO;

    @Mock
    private BookingDAO bookingDAO;

    @BeforeEach
    void setUpConfig() throws IOException {
        String config = "RAZORPAY_KEY_ID=rzp_test_unit_key\nRAZORPAY_KEY_SECRET=" + TEST_SECRET + "\n";
        AppConfig.loadFromStream(new ByteArrayInputStream(config.getBytes(StandardCharsets.UTF_8)));
    }

    @AfterEach
    void resetConfig() {
        AppConfig.reload();
    }

    /**
     * Verifies that a valid Razorpay HMAC-SHA256 signature passes verification and saves a transaction.
     */
    @Test
    void shouldVerifyValidSignatureAndSaveTransaction() throws Exception {
        RazorpayService service = new RazorpayService(httpClient, transactionDAO, bookingDAO);
        String orderId = "order_test_123";
        String paymentId = "pay_test_456";
        String validSignature = hmacSha256Hex(orderId + "|" + paymentId, TEST_SECRET);

        when(bookingDAO.createBooking(any(Booking.class))).thenReturn(true);
        when(transactionDAO.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId(99);
            return tx;
        });

        assertTrue(service.verifyPaymentSignature(orderId, paymentId, validSignature));

        Transaction saved = service.verifyAndSaveTransaction(
                "traveler@example.com", "Vistara Airlines", 5400, orderId, paymentId, validSignature);

        assertEquals(99, saved.getId());
        assertEquals("success", saved.getStatus());
        assertEquals(paymentId, saved.getPaymentId());
        verify(transactionDAO).save(any(Transaction.class));
    }

    /**
     * Verifies that a tampered signature fails verification and never saves a transaction.
     */
    @Test
    void shouldRejectTamperedSignatureWithoutSavingTransaction() throws Exception {
        RazorpayService service = new RazorpayService(httpClient, transactionDAO, bookingDAO);
        String orderId = "order_test_123";
        String paymentId = "pay_test_456";
        String validSignature = hmacSha256Hex(orderId + "|" + paymentId, TEST_SECRET);
        String tamperedSignature = validSignature.replace('a', 'b');
        if (tamperedSignature.equals(validSignature)) {
            tamperedSignature = "0".repeat(64);
        }

        assertFalse(service.verifyPaymentSignature(orderId, paymentId, tamperedSignature));

        final String badSig = tamperedSignature;
        assertThrows(AuthenticationException.class, () -> service.verifyAndSaveTransaction(
                "traveler@example.com", "Vistara Airlines", 5400, orderId, paymentId, badSig));

        verify(transactionDAO, never()).save(any(Transaction.class));
    }

    private String hmacSha256Hex(String payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(raw.length * 2);
        for (byte b : raw) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
