package ua.cv.westward.blocker.di;

import dagger.hilt.EntryPoint;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;

/**
 * Hilt entry point used by BroadcastReceivers and non-Hilt Services
 * (CallScreeningService) to obtain injected dependencies.
 * <p>
 * Usage:
 *   ReceiverEntryPoint ep = EntryPointAccessors
 *       .fromApplication(context.getApplicationContext(), ReceiverEntryPoint.class);
 *   SmsRepository smsRepo = ep.getSmsRepository();
 */
@EntryPoint
@InstallIn(SingletonComponent.class)
public interface ReceiverEntryPoint {
    SmsRepository getSmsRepository();
    CallLogRepository getCallLogRepository();
    BlacklistRepository getBlacklistRepository();
}
