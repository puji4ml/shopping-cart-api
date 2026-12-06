package com.trackunit.shoppingcart.listener;

import com.trackunit.shoppingcart.event.CartCreatedEvent;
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

// Stand-in for an analytics service: tracks all cart activity. Here it only logs.
@Component
public class AnalyticsEventListener {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(CartCreatedEvent e) {
        handle(e.eventId(), () -> log.info("Analytics: cart {} created [event {}]", e.cartId(), e.eventId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemAddedEvent e) {
        handle(e.eventId(), () -> log.info("Analytics: cart {} added product {} (qty={}, price={}) [event {}]",
                e.cartId(), e.productId(), e.quantity(), e.unitPrice(), e.eventId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemQuantityUpdatedEvent e) {
        handle(e.eventId(), () -> log.info("Analytics: cart {} product {} quantity now {} ({}{}) [event {}]",
                e.cartId(), e.productId(), e.newQuantity(), e.quantityChange() > 0 ? "+" : "", e.quantityChange(),
                e.eventId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemPriceChangedEvent e) {
        handle(e.eventId(), () -> log.info("Analytics: cart {} product {} price {} -> {} [event {}]",
                e.cartId(), e.productId(), e.oldPrice(), e.newPrice(), e.eventId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemRemovedEvent e) {
        handle(e.eventId(), () -> log.info("Analytics: cart {} removed product {} (had qty={}) [event {}]",
                e.cartId(), e.productId(), e.quantity(), e.eventId()));
    }

    // A failure here must not break other listeners or the API response (the data is already committed).
    private void handle(UUID eventId, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException ex) {
            log.error("Analytics failed to handle event {}", eventId, ex);
        }
    }
}
