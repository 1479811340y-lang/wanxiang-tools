package cn.lianshui.survey;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.os.Environment;
import android.widget.Toast;
import android.util.Base64;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
import java.io.File;
import java.io.FileOutputStream;

public class MainActivity extends Activity {
  private class AndroidBridge {
    @JavascriptInterface
    public void saveDocx(String base64, String fileName) {
      try {
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
          runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 8));
          runOnUiThread(() -> Toast.makeText(MainActivity.this, "请允许文件存储权限，然后再次点击导出", Toast.LENGTH_LONG).show());
          return;
        }
        byte[] data = Base64.decode(base64, Base64.DEFAULT);
        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!dir.exists()) dir.mkdirs();
        String safeName = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
        File out = new File(dir, safeName);
        FileOutputStream stream = new FileOutputStream(out);
        stream.write(data);
        stream.close();
        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Word已保存到手机 Download 文件夹", Toast.LENGTH_LONG).show());
      } catch (Exception e) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show());
      }
    }
  }

  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    WebView w = new WebView(this);
    setContentView(w);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true);
    s.setDatabaseEnabled(true);
    w.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
    w.setWebViewClient(new WebViewClient());
    w.setWebChromeClient(new WebChromeClient());
    w.loadUrl("file:///android_asset/index.html");
  }

  @Override public void onBackPressed() {
    setResult(RESULT_CANCELED);
    super.onBackPressed();
  }
}