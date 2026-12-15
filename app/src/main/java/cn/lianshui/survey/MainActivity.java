package cn.lianshui.survey;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.content.Intent;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
  private static final int CREATE_DOCX_REQUEST = 71;
  private byte[] pendingDocx;

  private class AndroidBridge {
    @JavascriptInterface
    public void exportDocx(String json) {
      runOnUiThread(() -> {
        try {
          JSONObject payload = new JSONObject(json);
          pendingDocx = buildDocx(payload);
          String fileName = "涟水县2027年度城市体检调查_" + payload.optJSONArray("records").length() + "份记录.docx";
          Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
          intent.addCategory(Intent.CATEGORY_OPENABLE);
          intent.setType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
          intent.putExtra(Intent.EXTRA_TITLE, fileName);
          startActivityForResult(intent, CREATE_DOCX_REQUEST);
        } catch (Exception e) {
          Toast.makeText(MainActivity.this, "生成Word失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
      });
    }
  }

  private byte[] buildDocx(JSONObject payload) throws Exception {
    StringBuilder body = new StringBuilder();
    addParagraph(body, payload.optString("title", "涟水县2027年度城市体检调查记录"), true);
    JSONArray records = payload.optJSONArray("records");
    if (records == null || records.length() == 0) throw new Exception("没有可导出的记录");
    for (int i = 0; i < records.length(); i++) {
      JSONObject record = records.getJSONObject(i);
      String type = "xq".equals(record.optString("type")) ? "住宅小区调查表" : "社区调查表";
      addParagraph(body, "第" + (i + 1) + "份：" + type + " —— " + record.optString("name"), true);
      addParagraph(body, "记录时间：" + record.optString("updatedAt"), false);
      JSONArray fields = record.optJSONArray("fields");
      if (fields != null) {
        for (int j = 0; j < fields.length(); j++) {
          JSONObject field = fields.getJSONObject(j);
          addParagraph(body, field.optString("label") + "： " + field.optString("value"), false);
        }
      }
      addParagraph(body, " ", false);
    }
    String document = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
      "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>" +
      body + "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\"/></w:sectPr>" +
      "</w:body></w:document>";
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ZipOutputStream zip = new ZipOutputStream(bytes);
    putZip(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
      "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
      "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
      "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
      "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
      "</Types>");
    putZip(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
      "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
      "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" +
      "</Relationships>");
    putZip(zip, "word/document.xml", document);
    zip.close();
    return bytes.toByteArray();
  }

  private void addParagraph(StringBuilder out, String text, boolean bold) {
    out.append("<w:p><w:r><w:rPr><w:rFonts w:ascii=\"Arial\" w:eastAsia=\"宋体\" w:hAnsi=\"Arial\"/>");
    if (bold) out.append("<w:b/>");
    out.append("</w:rPr><w:t xml:space=\"preserve\">").append(xmlEscape(text)).append("</w:t></w:r></w:p>");
  }

  private String xmlEscape(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
      .replace("\"", "&quot;").replace("'", "&apos;");
  }

  private void putZip(ZipOutputStream zip, String name, String content) throws Exception {
    zip.putNextEntry(new ZipEntry(name));
    zip.write(content.getBytes(StandardCharsets.UTF_8));
    zip.closeEntry();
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

  @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == CREATE_DOCX_REQUEST && resultCode == RESULT_OK && data != null && pendingDocx != null) {
      try {
        Uri uri = data.getData();
        OutputStream out = getContentResolver().openOutputStream(uri);
        out.write(pendingDocx);
        out.close();
        Toast.makeText(this, "Word导出成功", Toast.LENGTH_LONG).show();
      } catch (Exception e) {
        Toast.makeText(this, "保存Word失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
      } finally {
        pendingDocx = null;
      }
    } else if (requestCode == CREATE_DOCX_REQUEST) {
      pendingDocx = null;
      Toast.makeText(this, "已取消导出", Toast.LENGTH_SHORT).show();
    }
  }

  @Override public void onBackPressed() {
    setResult(RESULT_CANCELED);
    super.onBackPressed();
  }
}