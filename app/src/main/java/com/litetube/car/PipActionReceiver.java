package com.litetube.car;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class PipActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        MainActivity a = MainActivity.current;
        if (a == null || a.playerForReceiver() == null) return;
        if (MainActivity.ACTION_PLAY.equals(intent.getAction())) a.playerForReceiver().play();
        else if (MainActivity.ACTION_PAUSE.equals(intent.getAction())) a.playerForReceiver().pause();
    }
}