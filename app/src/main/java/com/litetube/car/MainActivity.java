package com.litetube.car;

import android.app.Activity;
import android.app.PendingIntent;
import android.app.RemoteAction;
import android.app.PictureInPictureParams;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.drawable.Icon;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static MainActivity current;
    static final String ACTION_PLAY = "com.litetube.car.PIP_PLAY";
    static final String ACTION_PAUSE = "com.litetube.car.PIP_PAUSE";
    private FrameLayout root;
    private LinearLayout controls;
    private Player player;
    private View fullView;
    private WebChromeClient.CustomViewCallback fullCallback;
    private MediaSession mediaSession;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        current = this;
        root = new FrameLayout(this);
        player = Player.get(this);
        if (player.getParent() != null) ((ViewGroup) player.getParent()).removeView(player);
        root.addView(player, new FrameLayout.LayoutParams(-1, -1));

        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(5, 4, 5, 4);
        controls.setBackgroundColor(0xCC111111);
        addButton("الرئيسية", v -> player.loadUrl("https://m.youtube.com/"));
        addButton("تسجيل الدخول", v -> player.loadUrl("https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fm.youtube.com%2F"));
        addButton("▶ / ⏸", v -> { player.togglePlayback(); updateMediaState(); });
        addButton("نافذة عائمة", v -> enterPip());
        root.addView(controls, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        setContentView(root);
        controls.getChildAt(2).requestFocus();

        player.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                fullView = view; fullCallback = callback;
                root.addView(view, new FrameLayout.LayoutParams(-1, -1));
            }
            @Override public void onHideCustomView() { exitFull(); }
        });
        setupMediaSession();
    }

    private void addButton(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label); b.setTextSize(12); b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(0xFF333333); b.setOnClickListener(click);
        b.setFocusable(true); b.setFocusableInTouchMode(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(3, 3, 3, 3); controls.addView(b, lp);
    }

    private void setupMediaSession() {
        mediaSession = new MediaSession(this, "LiteTube");
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { player.play(); updateMediaState(); }
            @Override public void onPause() { player.pause(); updateMediaState(); }
            @Override public void onSkipToNext() { player.seekBy(30); }
            @Override public void onSkipToPrevious() { player.seekBy(-10); }
            @Override public void onSeekTo(long pos) {
                player.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.currentTime=" + (pos / 1000.0) + "})()", null);
            }
        });
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setActive(true);
        updateMediaState();
    }

    private void updateMediaState() {
        if (mediaSession == null) return;
        mediaSession.setPlaybackState(new PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE |
                PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build());
    }

    Player playerForReceiver() { return player; }

    private void enterPip() {
        if (Build.VERSION.SDK_INT < 26) {
            Toast.makeText(this, "النافذة العائمة تحتاج Android 8 أو أحدث", Toast.LENGTH_LONG).show();
            return;
        }
        if (fullView != null) exitFull();
        try { enterPictureInPictureMode(buildPipParams()); }
        catch (Exception e) { Toast.makeText(this, "تعذر تشغيل النافذة العائمة على هذا الجهاز", Toast.LENGTH_LONG).show(); }
    }

    private PictureInPictureParams buildPipParams() {
        PictureInPictureParams.Builder b = new PictureInPictureParams.Builder().setAspectRatio(new Rational(16, 9));
        ArrayList<RemoteAction> actions = new ArrayList<>();
        actions.add(action("تشغيل", ACTION_PLAY, 11));
        actions.add(action("إيقاف مؤقت", ACTION_PAUSE, 12));
        b.setActions(actions);
        return b.build();
    }

    private RemoteAction action(String title, String action, int request) {
        Intent i = new Intent(this, PipActionReceiver.class).setAction(action);
        PendingIntent pi = PendingIntent.getBroadcast(this, request, i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new RemoteAction(Icon.createWithResource(this, R.drawable.icon), title, title, pi);
    }

    @Override public void onPictureInPictureModeChanged(boolean inPip, Configuration config) {
        super.onPictureInPictureModeChanged(inPip, config);
        player.setPipMode(inPip);
        controls.setVisibility(inPip ? View.GONE : View.VISIBLE);
        if (!inPip) player.requestFocus();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int k = event.getKeyCode();
            if (k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) { player.togglePlayback(); updateMediaState(); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_PLAY) { player.play(); updateMediaState(); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_PAUSE || k == KeyEvent.KEYCODE_MEDIA_STOP) { player.pause(); updateMediaState(); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) { player.seekBy(30); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_REWIND) { player.seekBy(-10); return true; }
        }
        return super.dispatchKeyEvent(event);
    }

    private void exitFull() {
        if (fullView == null) return;
        root.removeView(fullView); fullView = null;
        if (fullCallback != null) fullCallback.onCustomViewHidden();
        fullCallback = null;
    }

    @Override public void onBackPressed() {
        if (fullView != null) exitFull();
        else if (player.canGoBack()) player.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (mediaSession != null) { mediaSession.setActive(false); mediaSession.release(); mediaSession = null; }
        if (current == this) current = null;
        super.onDestroy();
    }
}