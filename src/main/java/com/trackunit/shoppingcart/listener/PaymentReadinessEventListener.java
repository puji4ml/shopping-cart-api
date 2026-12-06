package com.trackunit.shoppingcart.listener;

import com.trackunit.shoppingcart.event.ItemAddedEvent;
import com.trackunit.shoppingcart.event.ItemPriceChangedEvent;
import com.trackunit.shoppingcart.event.ItemQuantityUpdatedEvent;
import com.trackunit.shoppingcart.event.ItemRemovedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

// Stand-in for a payment service. It does not charge anyone: payment happens at checkout.
// It reacts to every event that changes the cart total, since the checkout amount must be recalculated.
@Component
public class PaymentReadinessEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentReadinessEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemAddedEvent e) {
        totalChanged(e.cartId(), e.eventId(), "product %d added".formatted(e.productId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemQuantityUpdatedEvent e) {
        totalChanged(e.cartId(), e.eventId(), "product %d quantity changed".formatted(e.productId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemPriceChangedEvent e) {
        totalChanged(e.cartId(), e.eventId(), "product %d price changed".formatted(e.productId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemRemovedEvent e) {
        totalChanged(e.cartId(), e.eventId(), "product %d removed".formatted(e.productId()));
    }

    // A failure here must not break other listeners or the API response (the data is already committed).
    private void totalChanged(Long cartId, UUID eventId, String reason) {
        try {
            log.info("Payment: cart {} total changed ({}), checkout amount must be recalculated [event {}]",
                    cartId, reason, eventId);
        } catch (RuntimeException ex) {
            log.error("Payment readiness failed to handle event {}", eventId, ex);
        }
    }
}
