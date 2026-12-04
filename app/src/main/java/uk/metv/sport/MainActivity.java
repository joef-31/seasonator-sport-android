package uk.metv.sport;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.*;

public final class MainActivity extends Activity {
    private WebView web;
    private android.content.SharedPreferences pushPrefs(){return getSharedPreferences(SportMessaging.PREFS,0);}
    private void subscribe(){if(pushPrefs().getBoolean("enabled",false)&& (android.os.Build.VERSION.SDK_INT<33||checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED))com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic(SportMessaging.TOPIC).addOnCompleteListener(t->{pushPrefs().edit().putBoolean("ready",t.isSuccessful()).apply();runOnUiThread(()->web.evaluateJavascript("window.metvPushChanged && window.metvPushChanged()",null));});}
    public final class PushBridge {
        @JavascriptInterface public void sync(String favourites,String types){if(favourites.length()>100000||types.length()>200)return;pushPrefs().edit().putString("favourites",favourites).putString("types",types).apply();}
        @JavascriptInterface public void syncRules(String rules){if(rules.length()>100000)return;try{new org.json.JSONObject(rules);pushPrefs().edit().putString("rules",rules).apply();}catch(Exception ignored){}}
        @JavascriptInterface public String status(){if(!pushPrefs().getBoolean("enabled",false))return "off";if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return "permission";return pushPrefs().getBoolean("ready",false)?"ready":"connecting";}
        @JavascriptInterface public void enable(boolean enabled){runOnUiThread(()->{pushPrefs().edit().putBoolean("enabled",enabled).putBoolean("ready",false).apply();if(!enabled){com.google.firebase.messaging.FirebaseMessaging.getInstance().unsubscribeFromTopic(SportMessaging.TOPIC);return;}if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},42);else subscribe();});}
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42){subscribe();web.evaluateJavascript("window.metvPushChanged && window.metvPushChanged()",null);}}
    private void openPush(Intent i){String p=i.getStringExtra("sport_path");if(p!=null&&appUrl(Uri.parse(BuildConfig.METV_ORIGIN+p)))web.loadUrl(BuildConfig.METV_ORIGIN+p);}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);openPush(i);}

    private FrameLayout root;
    private LinearLayout error;
    private final Uri origin = Uri.parse(BuildConfig.METV_ORIGIN);
    private String lastPage = BuildConfig.METV_ORIGIN + "/app/";
    private boolean appUrl(Uri u) {
        return "https".equals(u.getScheme()) && origin.getHost().equalsIgnoreCase(u.getHost() == null ? "" : u.getHost()) && origin.getPort() == u.getPort() && ("/app".equals(u.getPath()) || (u.getPath()!=null && u.getPath().startsWith("/app/")));
    }
    private void external(Uri u) {
        if (!"https".equals(u.getScheme())) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW,u)); }
        catch (Exception e) { Toast.makeText(this,"No browser available",Toast.LENGTH_LONG).show(); }
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root=new FrameLayout(this); root.setBackgroundColor(Color.rgb(9,14,27));
        web=new WebView(this); web.setBackgroundColor(Color.rgb(9,14,27));
        root.addView(web,new FrameLayout.LayoutParams(-1,-1)); setContentView(root);
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((v,insets)->{ android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()); android.graphics.Insets ime=insets.getInsets(WindowInsets.Type.ime()); v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,ime.bottom)); return WindowInsets.CONSUMED; }); root.requestApplyInsets();
        }
        WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setUserAgentString(s.getUserAgentString()+" MeTVSportAndroid/"+BuildConfig.VERSION_NAME+" ("+BuildConfig.VERSION_CODE+")");
        SportMessaging.channel(this); web.addJavascriptInterface(new PushBridge(),"MeTVPush");
        web.setWebViewClient(new WebViewClient(){
            private boolean route(Uri uri){ if(appUrl(uri) && !uri.getPath().endsWith(".apk")) return false; external(uri); return true; }
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){ return r.isForMainFrame() && route(r.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v,String url){ return route(Uri.parse(url)); }
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap b){ if(appUrl(Uri.parse(url)))lastPage=url; }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){ if(r.isForMainFrame())showError(); }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){ if(r.isForMainFrame() && e.getStatusCode()>=400)showError(); }
        });
        web.setDownloadListener((url,ua,disposition,mime,length)->external(Uri.parse(url)));
        if(state==null || web.restoreState(state)==null)web.loadUrl(lastPage);openPush(getIntent());subscribe();
    }
    private void showError(){ if(error!=null)return; error=new LinearLayout(this);error.setOrientation(LinearLayout.VERTICAL);error.setGravity(android.view.Gravity.CENTER);error.setPadding(32,32,32,32);error.setBackgroundColor(Color.rgb(9,14,27)); TextView msg=new TextView(this);msg.setText("MeTV Sport could not connect. Check your internet connection and try again.");msg.setTextColor(Color.WHITE);msg.setGravity(android.view.Gravity.CENTER);error.addView(msg);Button retry=new Button(this);retry.setText("Retry");error.addView(retry);retry.setOnClickListener(v->{root.removeView(error);error=null;web.loadUrl(lastPage);});root.addView(error,new FrameLayout.LayoutParams(-1,-1)); }
    @Override public void onBackPressed(){ if(error!=null){root.removeView(error);error=null;}if(web.canGoBack())web.goBack();else super.onBackPressed(); }
    @Override protected void onSaveInstanceState(Bundle out){web.saveState(out);super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
