package com.trackunit.shoppingcart.listener;

import com.trackunit.shoppingcart.event.ItemAddedEvent;
import com.trackunit.shoppingcart.event.ItemQuantityUpdatedEvent;
import com.trackunit.shoppingcart.event.ItemRemovedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

// Stand-in for an inventory service: watches product demand. Price and cart creation don't matter to it.
@Component
public class InventoryEventListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemAddedEvent e) {
        handle(e.eventId(), () -> log.info("Inventory: demand for product {} +{} [event {}]",
                e.productId(), e.quantity(), e.eventId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemQuantityUpdatedEvent e) {
        handle(e.eventId(), () -> log.info("Inventory: demand for product {} {}{} [event {}]",
                e.productId(), e.quantityChange() > 0 ? "+" : "", e.quantityChange(), e.eventId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemRemovedEvent e) {
        handle(e.eventId(), () -> log.info("Inventory: demand for product {} -{} [event {}]",
                e.productId(), e.quantity(), e.eventId()));
    }

    // A failure here must not break other listeners or the API response (the data is already committed).
    private void handle(UUID eventId, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException ex) {
            log.error("Inventory failed to handle event {}", eventId, ex);
        }
    }
}
