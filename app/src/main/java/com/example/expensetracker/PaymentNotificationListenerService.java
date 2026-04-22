package com.example.expensetracker;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class PaymentNotificationListenerService extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || getPackageName().equals(sbn.getPackageName())) {
            return;
        }

        DetectedPayment detectedPayment = PaymentNotificationParser.parse(this, sbn);
        if (detectedPayment != null) {
            PaymentDetectionStore.enqueueDetectedPayment(this, detectedPayment);
        }
    }
}
