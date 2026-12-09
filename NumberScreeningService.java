package lt.aleksej.callrecorder;

import android.telecom.Call;
import android.telecom.CallScreeningService;

public class NumberScreeningService extends CallScreeningService {
    static volatile String lastIncomingNumber;
    @Override public void onScreenCall(Call.Details details) {
        if(details.getHandle()!=null) lastIncomingNumber=details.getHandle().getSchemeSpecificPart();
        respondToCall(details,new CallResponse.Builder().setDisallowCall(false).setRejectCall(false).setSilenceCall(false).build());
    }
}
