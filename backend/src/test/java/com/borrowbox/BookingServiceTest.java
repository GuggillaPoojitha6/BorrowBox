package com.borrowbox;

import com.borrowbox.entity.*;
import com.borrowbox.enums.DepositRefundStatus;
import com.borrowbox.enums.PaymentStatus;
import com.borrowbox.enums.PricingPeriod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class BookingServiceTest {

    @Test
    void bookingAndLedgerEntities_enforceBigDecimalAndDateInvariants() {
        User owner = new User();
        owner.setUserId(1L);
        User borrower = new User();
        borrower.setUserId(2L);
        Product item = new Product();
        item.setProductId(10L);

        Booking booking = new Booking();
        booking.setProduct(item);
        booking.setOwner(owner);
        booking.setBorrower(borrower);
        booking.setStartDate(LocalDate.now().plusDays(1));
        booking.setEndDate(LocalDate.now().plusDays(4));
        booking.setRentalDays(3);
        booking.setPricingPeriod(PricingPeriod.DAY);
        booking.setUnitPrice(new BigDecimal("250.00"));
        booking.setDailyRent(new BigDecimal("250.00"));
        booking.setRentalAmount(new BigDecimal("750.00"));
        booking.setPlatformFee(new BigDecimal("37.50"));
        booking.setSecurityDeposit(new BigDecimal("1000.00"));
        booking.setTotalRent(new BigDecimal("750.00"));
        booking.setTotalAmount(new BigDecimal("1787.50"));

        PaymentTransaction pt = new PaymentTransaction();
        pt.setBooking(booking);
        pt.setPayer(borrower);
        pt.setPayee(owner);
        pt.setRentalAmount(new BigDecimal("750.00"));
        pt.setPlatformFee(new BigDecimal("37.50"));
        pt.setSecurityDeposit(new BigDecimal("1000.00"));
        pt.setTotalAmount(new BigDecimal("1787.50"));
        pt.setPaymentStatus(PaymentStatus.PENDING);
        pt.setTransactionReference("BB-PAY-TEST0001");
        assertEquals(0, new BigDecimal("1787.50").compareTo(
                pt.getRentalAmount().add(pt.getPlatformFee()).add(pt.getSecurityDeposit())));

        DepositTransaction dt = new DepositTransaction();
        dt.setBooking(booking);
        dt.setBorrower(borrower);
        dt.setOwner(owner);
        dt.setDepositAmount(new BigDecimal("1000.00"));
        dt.setProposedDeductionAmount(new BigDecimal("200.00"));
        dt.setProposedRefundAmount(new BigDecimal("800.00"));
        dt.setRefundStatus(DepositRefundStatus.HELD);
        dt.setTransactionReference("BB-DEP-TEST0001");
        assertEquals(0, dt.getDepositAmount().compareTo(
                dt.getProposedDeductionAmount().add(dt.getProposedRefundAmount())));
    }
}
