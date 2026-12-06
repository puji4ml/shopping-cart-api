package com.trackunit.shoppingcart.listener;

import com.trackunit.shoppingcart.event.ItemPriceChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Stand-in for a notification service: tells the customer when a price in their cart changes.
@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ItemPriceChangedEvent e) {
        // A failure here must not break other listeners or the API response (the data is already committed).
        try {
            log.info("Notification: would tell owner of cart {} that product {} changed price {} -> {} [event {}]",
                    e.cartId(), e.productId(), e.oldPrice(), e.newPrice(), e.eventId());
        } catch (RuntimeException ex) {
            log.error("Notification failed to handle event {}", e.eventId(), ex);
        }
    }
}
