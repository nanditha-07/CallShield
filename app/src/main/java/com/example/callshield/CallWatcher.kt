package com.example.callshield

import android.telecom.Call
import android.telecom.CallScreeningService

class CallWatcher : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        respondToCall(details, CallResponse.Builder().build())
        if (android.os.Build.VERSION.SDK_INT >= 29 &&
            details.callDirection != Call.Details.DIRECTION_INCOMING) return

        val number = details.handle?.schemeSpecificPart
            ?.takeIf { it.isNotBlank() }
        ScoreStore.setLastCaller(this, number)
        if (number != null) {
            val score = ScoreStore.score(this, number)
            if (score <= 90) ShieldService.instance?.showWarning(number, score)
        }
    }
}