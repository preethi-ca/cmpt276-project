package com.cmpt276.project.owner.store;

import com.cmpt276.project.owner.model.Salon;
import com.cmpt276.project.owner.store.SalonStore;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Repository
@Profile("!postgres")
public class MemorySalonStore implements SalonStore {
    private final Map<String, Salon> salons = new LinkedHashMap<>();
    private final Map<String, ReentrantLock> bookingLocks = new ConcurrentHashMap<>();

    @Override
    public Salon lockForBooking(String id) {
        ReentrantLock lock = bookingLocks.computeIfAbsent(id, key -> new ReentrantLock());
        lock.lock();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                lock.unlock();
            }
        });
        return findById(id);
    }

    public synchronized Salon findById(String id) {
        return salons.get(id);
    }

    public synchronized Salon findByOwnerId(String ownerId) {
        for (Salon salon : salons.values()) {
            if (salon.getOwnerId().equals(ownerId)) {
                return salon;
            }
        }
        return null;
    }

    public synchronized Salon findBySlug(String slug) {
        for (Salon salon : salons.values()) {
            if (slug.equals(salon.getSlug())) {
                return salon;
            }
        }
        return null;
    }

    public synchronized void save(Salon salon) {
        salons.put(salon.getId(), salon);
    }
}
