package ua.cv.westward.smscallblocker.service;

import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.util.Log;

import dagger.hilt.android.EntryPointAccessors;
import ua.cv.westward.smscallblocker.di.ReceiverEntryPoint;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.repository.BlockerRepository;

public class BlockerCallScreeningService extends CallScreeningService {

    private static final String TAG = "CallScreeningService";

    @Override
    public void onScreenCall(Call.Details callDetails) {
        String number = "";
        if (callDetails.getHandle() != null) {
            number = callDetails.getHandle().getSchemeSpecificPart();
        }
        final String finalNumber = number;

        // CallScreeningService is not a Hilt component — use EntryPoint accessor
        BlockerRepository repository = EntryPointAccessors
                .fromApplication(getApplicationContext(), ReceiverEntryPoint.class)
                .getBlockerRepository();

        repository.isNumberBlocked(finalNumber, entry -> {
            CallResponse.Builder response = new CallResponse.Builder();

            if (entry != null && entry.isBlockCalls()) {
                Log.d(TAG, "Blocking call from: " + finalNumber);
                response.setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipNotification(true)
                        .setSkipCallLog(false);

                // Record blocked call in our own log
                repository.insertCall(new CallLogEntry(
                        finalNumber,
                        System.currentTimeMillis(),
                        CallLogEntry.TYPE_BLOCKED,
                        true,
                        0));
            } else {
                response.setDisallowCall(false);
            }

            respondToCall(callDetails, response.build());
        });
    }
}
