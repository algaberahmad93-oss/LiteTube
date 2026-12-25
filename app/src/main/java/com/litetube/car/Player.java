package com.litetube.car;

import android.content.Context;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

class Player extends WebView {
    private static Player instance;
    private boolean pip;

    // Hides sponsored cards and clicks YouTube's own Skip button where available.
    // YouTube may still show video ads; this does not force-seek through ads.
    private static final String AD_CLEANUP =
        "(function(){if(window.__ltAdClean)return;window.__ltAdClean=1;"
        + "var css='ytm-promoted-sparkles-web-renderer,ytm-promoted-video-renderer,ytm-companion-ad-renderer,ytm-ad-slot-renderer,ad-slot-renderer{display:none!important}';"
        + "function add(){if(!document.head)return;var s=document.getElementById('lt-ad-clean');if(!s){s=document.createElement('style');s.id='lt-ad-clean';s.textContent=css;document.head.appendChild(s)}}"
        + "add();new MutationObserver(add).observe(document.documentElement,{childList:true,subtree:true});"
        + "setInterval(function(){var b=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytm-skip-ad-button');if(b&&b.offsetParent)b.click()},900)})();";

    static Player get(Context context) {
        if (instance == null) {
            instance = new Player(context.getApplicationContext());
            instance.loadUrl("https://m.youtube.com/");
        }
        return instance;
    }

    private Player(Context context) {
        super(context);
        WebSettings settings = getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportZoom(false);
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(this, true);
        setBackgroundColor(0xFF000000);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                CookieManager.getInstance().flush();
                view.evaluateJavascript(AD_CLEANUP, null);
                if (pip) videoOnly(true);
            }
        });
    }

    void setPipMode(boolean enabled) {
        pip = enabled;
        videoOnly(enabled);
    }

    private void videoOnly(boolean enabled) {
        String js = enabled
            ? "(function(){var v=document.querySelector('video');if(!v)return;"
              + "var p=v.parentElement;for(var i=0;p&&i<5;i++,p=p.parentElement)p.setAttribute('data-lt-pip','1');"
              + "v.setAttribute('data-lt-video','1');var s=document.getElementById('lt-pip-style')||document.createElement('style');s.id='lt-pip-style';"
              + "s.textContent=\"html,body{overflow:hidden!important;background:#000!important}[data-lt-pip]{overflow:visible!important;max-width:none!important}[data-lt-video]{position:fixed!important;inset:0!important;width:100vw!important;height:100vh!important;object-fit:contain!important;background:#000!important;z-index:2147483647!important}\";"
              + "document.head.appendChild(s)})()"
            : "(function(){var s=document.getElementById('lt-pip-style');if(s)s.remove();document.querySelectorAll('[data-lt-pip],[data-lt-video]').forEach(function(e){e.removeAttribute('data-lt-pip');e.removeAttribute('data-lt-video')})})()";
        evaluateJavascript(js, null);
    }

    void togglePlayback() {
        evaluateJavascript("(function(){var v=document.querySelector('video');if(v){if(v.paused)v.play();else v.pause()}})()", null);
    }
    void play() { evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.play()})()", null); }
    void pause() { evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.pause()})()", null); }
    void seekBy(int seconds) { evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.currentTime=Math.max(0,Math.min(v.duration||1e9,v.currentTime+"+seconds+"))})()", null); }
}