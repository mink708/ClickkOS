package com.clickkos.launcher;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class ClickkNotifService extends NotificationListenerService {
    public static String lastApp = "No new alerts";
    public static String lastText = "Waiting for phone...";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        Bundle extras = sbn.getNotification().extras;
        String title = extras.getString(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);

        if (title != null && text != null) {
            lastApp = title;
            lastText = text.toString();
        }
    }
}
