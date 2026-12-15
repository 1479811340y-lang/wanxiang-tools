package cn.lianshui.survey;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.DownloadListener;
import android.content.Intent;
import android.net.Uri;

public class MainActivity extends Activity {
 @Override public void onCreate(Bundle state) { super.onCreate(state); WebView w=new WebView(this); setContentView(w); WebSettings s=w.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true); s.setDatabaseEnabled(true); w.setWebViewClient(new WebViewClient()); w.setWebChromeClient(new WebChromeClient()); w.setDownloadListener((url,ua,cd,m,len)->{ try { Intent i=new Intent(Intent.ACTION_VIEW, Uri.parse(url)); startActivity(i); } catch(Exception e) {} }); w.loadUrl("file:///android_asset/index.html"); }
 @Override public void onBackPressed(){ setResult(RESULT_CANCELED); super.onBackPressed(); }
}
