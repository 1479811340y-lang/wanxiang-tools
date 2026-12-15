package cn.tools.imagetoword;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

/** Cloud OCR test adapter. Images are uploaded to OCR.space for recognition. */
public final class CloudOcr {
    private CloudOcr() {}
    public static String recognize(Context context, Uri uri) throws Exception {
        String boundary="----ImageToWord"+System.currentTimeMillis();
        HttpURLConnection c=(HttpURLConnection)new URL("https://api.ocr.space/parse/image").openConnection();
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setConnectTimeout(20000);
        c.setReadTimeout(90000);
        c.setRequestProperty("apikey","helloworld");
        c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
        try(OutputStream out=c.getOutputStream()){
            write(out,"--"+boundary+"\r\nContent-Disposition: form-data; name=\"language\"\r\n\r\nchs\r\n");
            write(out,"--"+boundary+"\r\nContent-Disposition: form-data; name=\"OCREngine\"\r\n\r\n2\r\n");
            write(out,"--"+boundary+"\r\nContent-Disposition: form-data; name=\"isTable\"\r\n\r\ntrue\r\n");
            write(out,"--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"scan.jpg\"\r\nContent-Type: application/octet-stream\r\n\r\n");
            try(InputStream in=context.getContentResolver().openInputStream(uri)){
                if(in==null) throw new IOException("无法读取所选图片");
                byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))!=-1) out.write(buf,0,n);
            }
            write(out,"\r\n--"+boundary+"--\r\n");
        }
        int code=c.getResponseCode();
        InputStream stream=(code>=200&&code<300)?c.getInputStream():c.getErrorStream();
        StringBuilder response=new StringBuilder();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,"UTF-8"))){
            String line; while((line=reader.readLine())!=null) response.append(line);
        } finally { c.disconnect(); }
        if(code<200||code>=300) throw new IOException("云端服务返回 HTTP "+code);
        JSONObject json=new JSONObject(response.toString());
        if(json.optBoolean("IsErroredOnProcessing",false)) throw new IOException(json.optString("ErrorMessage","云端识别服务暂不可用"));
        JSONArray parsed=json.optJSONArray("ParsedResults");
        if(parsed==null||parsed.length()==0) throw new IOException("没有识别到文字");
        String text=parsed.getJSONObject(0).optString("ParsedText","");
        if(text.trim().isEmpty()) throw new IOException("识别结果为空");
        return text.replace("\r\n","\n").replace("\r","\n");
    }
    private static void write(OutputStream out,String s)throws IOException{out.write(s.getBytes("UTF-8"));}
}
