package ua.cv.westward.smscallblocker.di;

import dagger.hilt.EntryPoint;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;

/**
 * Hilt entry point used by BroadcastReceivers and non-Hilt Services
 * (CallScreeningService) to obtain injected dependencies.
 * <p
 * Usage:
 *   BlockerRepository repo = EntryPointAccessors
 *       .fromApplication(context.getApplicationContext(), ReceiverEntryPoint.class)
 *       .getBlockerRepository();
 */
@EntryPoint
@InstallIn(SingletonComponent.class)
public interface ReceiverEntryPoint {
    BlockerRepository getBlockerRepository();
}
