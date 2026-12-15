package cn.tools.imagetoword;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private static final int PICK_IMAGE=11, TAKE_PHOTO=12, SAVE_DOCX=13;
    private Uri cameraUri;
    private ImageView preview;
    private EditText editor;
    private TextView status;
    private Button recognizeBtn, exportBtn;
    private Spinner layoutMode;
    private static final String MODE_KEEP="尽量保留原版式";
    private static final String MODE_CLEAN="智能美化排版";
    private Uri selectedImage;
    private TextRecognizer recognizer;
    private String documentTitle="图片识别结果";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        recognizer=TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
        buildUi();
    }

    private int dp(float n){ return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    private TextView text(String s,int size){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(Color.rgb(32,45,60)); return t; }
    private Button button(String s){ Button b=new Button(this); b.setText(s); return b; }

    private void buildUi(){
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(18),dp(18),dp(26)); root.setBackgroundColor(Color.rgb(245,247,250));
        scroll.addView(root); setContentView(scroll);
        TextView title=text("图文识别转 Word",25); title.setTypeface(null,1); title.setTextColor(Color.rgb(23,105,170)); root.addView(title);
        TextView sub=text("拍照 / 相册 · 联网中文 OCR · 智能排版 · Word 导出",13); sub.setPadding(0,dp(6),0,dp(18)); root.addView(sub);
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        Button camera=button("拍照"); Button album=button("选择图片");
        row.addView(camera,new LinearLayout.LayoutParams(0,dp(52),1)); row.addView(album,new LinearLayout.LayoutParams(0,dp(52),1)); root.addView(row);
        camera.setOnClickListener(v->takePhoto()); album.setOnClickListener(v->pickImage());
        preview=new ImageView(this); preview.setAdjustViewBounds(true); preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(230)); pp.topMargin=dp(12); root.addView(preview,pp);
        recognizeBtn=button("联网识别并排版"); recognizeBtn.setEnabled(false); root.addView(recognizeBtn);
        status=text("请先拍照或从相册选择图片。",13); status.setPadding(0,dp(10),0,dp(8)); root.addView(status);
        TextView modeLabel=text("Word 自动排版模式",16); modeLabel.setTypeface(null,1); modeLabel.setPadding(0,dp(14),0,dp(6)); root.addView(modeLabel);
        layoutMode=new Spinner(this);
        ArrayAdapter<String> modes=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{MODE_KEEP,MODE_CLEAN});
        modes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); layoutMode.setAdapter(modes); root.addView(layoutMode);
        TextView label=text("识别结果（可修改、校对）",17); label.setTypeface(null,1); label.setPadding(0,dp(14),0,dp(8)); root.addView(label);
        editor=new EditText(this); editor.setGravity(Gravity.TOP|Gravity.LEFT); editor.setMinLines(10); editor.setTextSize(15);
        editor.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editor.setPadding(dp(12),dp(12),dp(12),dp(12)); editor.setBackgroundColor(Color.WHITE); root.addView(editor,new LinearLayout.LayoutParams(-1,-2));
        exportBtn=button("导出 Word（.docx）"); root.addView(exportBtn);
        exportBtn.setOnClickListener(v->saveDocx());
        recognizeBtn.setOnClickListener(v->recognize());
        TextView note=text("测试版：图片会上传至第三方 OCR 服务识别。请勿上传身份证、住址、涉密或其他敏感资料。当前云端返回文字结果，复杂表格及原图版式仍需人工校对。",12);
        note.setTextColor(Color.GRAY); note.setPadding(0,dp(12),0,0); root.addView(note);
    }

    private void pickImage(){
        Intent i=new Intent(Intent.ACTION_GET_CONTENT); i.setType("image/*"); startActivityForResult(Intent.createChooser(i,"选择图片"),PICK_IMAGE);
    }
    private void takePhoto(){
        try{
            String name="IMG_"+System.currentTimeMillis()+".jpg";
            ContentValues values=new ContentValues(); values.put(MediaStore.Images.Media.DISPLAY_NAME,name); values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
            cameraUri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
            Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE); i.putExtra(MediaStore.EXTRA_OUTPUT,cameraUri); startActivityForResult(i,TAKE_PHOTO);
        }catch(Exception e){ status.setText("无法启动相机："+e.getMessage()); }
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==SAVE_DOCX){
            if(resultCode==RESULT_OK && data!=null && data.getData()!=null){
                try(OutputStream out=getContentResolver().openOutputStream(data.getData())){
                    out.write(makeDocx(editor.getText().toString(), layoutMode.getSelectedItemPosition()));
                    status.setText("Word 导出成功，已保存到你选择的位置。");
                    Toast.makeText(this,"Word 导出成功",Toast.LENGTH_LONG).show();
                }catch(Exception e){ status.setText("保存 Word 失败："+e.getMessage()); }
            }
            return;
        }
        if(resultCode!=RESULT_OK)return;
        if(requestCode==PICK_IMAGE && data!=null) selectedImage=data.getData();
        if(requestCode==TAKE_PHOTO) selectedImage=cameraUri;
        if(selectedImage!=null){
            try{ preview.setImageURI(selectedImage); recognizeBtn.setEnabled(true); status.setText("图片已载入，可以开始识别。"); }
            catch(Exception e){ status.setText("图片读取失败："+e.getMessage()); }
        }
    }

    private void recognize(){
        if(selectedImage==null)return;
        recognizeBtn.setEnabled(false);
        status.setText("正在上传图片并进行云端中文识别，请保持网络畅通…");
        new Thread(()->{
            try{
                String result=CloudOcr.recognize(this,selectedImage);
                runOnUiThread(()->{
                    editor.setText(result);
                    status.setText("云端识别完成。请逐项校对文字和表格，再导出 Word。");
                    recognizeBtn.setEnabled(true);
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    status.setText("在线识别失败："+e.getMessage()+"。请检查网络后重试。");
                    recognizeBtn.setEnabled(true);
                });
            }
        }).start();
    }

    // Rebuild editable rows and cells from individual OCR element geometry.
    // Adjacent text elements are merged into one cell; large horizontal gaps indicate cell boundaries.
    private String buildLayoutText(Text result){
        class Item { String value; android.graphics.Rect box; Item(String v, android.graphics.Rect b){value=v;box=b;} }
        ArrayList<Item> items=new ArrayList<>();
        ArrayList<Integer> heights=new ArrayList<>();
        for(Text.TextBlock block:result.getTextBlocks()) for(Text.Line line:block.getLines()){
            List<Text.Element> elements=line.getElements();
            if(elements==null || elements.isEmpty()){
                android.graphics.Rect b=line.getBoundingBox();
                if(b!=null){items.add(new Item(line.getText(),b));heights.add(Math.max(1,b.height()));}
            }else{
                for(Text.Element element:elements){
                    android.graphics.Rect b=element.getBoundingBox();
                    if(b!=null && element.getText()!=null && !element.getText().trim().isEmpty()){
                        items.add(new Item(element.getText(),b));
                        heights.add(Math.max(1,b.height()));
                    }
                }
            }
        }
        if(items.isEmpty()) return result.getText();
        Collections.sort(heights);
        int medianHeight=heights.get(heights.size()/2);
        int rowTolerance=Math.max(8,medianHeight/2);
        int cellGap=Math.max(12,medianHeight);
        Collections.sort(items,(a,b)->Integer.compare(a.box.centerY(),b.box.centerY()));
        ArrayList<ArrayList<Item>> rows=new ArrayList<>();
        for(Item item:items){
            ArrayList<Item> target=null;
            for(int i=rows.size()-1;i>=0;i--){
                ArrayList<Item> row=rows.get(i);
                int cy=0;
                for(Item p:row) cy+=p.box.centerY();
                cy/=row.size();
                if(Math.abs(item.box.centerY()-cy)<=rowTolerance){target=row;break;}
                if(item.box.centerY()-cy>rowTolerance)break;
            }
            if(target==null){target=new ArrayList<>();rows.add(target);}
            target.add(item);
        }
        StringBuilder out=new StringBuilder();
        for(ArrayList<Item> row:rows){
            Collections.sort(row,(a,b)->Integer.compare(a.box.left,b.box.left));
            ArrayList<String> cells=new ArrayList<>();
            StringBuilder cell=new StringBuilder();
            int previousRight=-1;
            for(Item item:row){
                int gap=previousRight<0?0:item.box.left-previousRight;
                if(cell.length()>0 && gap>cellGap){
                    cells.add(cell.toString().trim());
                    cell.setLength(0);
                }
                if(cell.length()>0) cell.append("");
                cell.append(item.value);
                previousRight=Math.max(previousRight,item.box.right);
            }
            if(cell.length()>0) cells.add(cell.toString().trim());
            if(out.length()>0)out.append('\n');
            for(int c=0;c<cells.size();c++){
                if(c>0)out.append('\t');
                out.append(cells.get(c));
            }
        }
        return out.toString().trim();
    }

    private void saveDocx(){
        if(editor.getText().toString().trim().isEmpty()){ status.setText("没有识别内容，请先识别或输入文字。"); return; }
        String stamp=new SimpleDateFormat("yyyyMMdd_HHmm",Locale.CHINA).format(new Date());
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        i.putExtra(Intent.EXTRA_TITLE,"图片识别结果_"+stamp+".docx"); startActivityForResult(i,SAVE_DOCX);
    }
    private String esc(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
    private byte[] makeDocx(String content,int mode)throws Exception{
        StringBuilder body=new StringBuilder();
        String[] lines=content.split("\\r?\n",-1);
        boolean clean=(mode==1);
        boolean first=true;
        int i=0;
        while(i<lines.length){
            String t=lines[i].trim();
            if(t.contains("\t")){
                ArrayList<String[]> tableRows=new ArrayList<>();
                int cols=1;
                while(i<lines.length && lines[i].contains("\t")){
                    String[] cells=lines[i].split("\t",-1);
                    tableRows.add(cells); cols=Math.max(cols,cells.length); i++;
                }
                body.append("<w:tbl><w:tblPr><w:tblBorders><w:top w:val=\"single\" w:sz=\"6\"/><w:left w:val=\"single\" w:sz=\"6\"/><w:bottom w:val=\"single\" w:sz=\"6\"/><w:right w:val=\"single\" w:sz=\"6\"/><w:insideH w:val=\"single\" w:sz=\"6\"/><w:insideV w:val=\"single\" w:sz=\"6\"/></w:tblBorders></w:tblPr>");
                for(String[] cells:tableRows){
                    body.append("<w:tr>");
                    for(int c=0;c<cols;c++){
                        String value=c<cells.length?cells[c]:"";
                        body.append("<w:tc><w:tcPr><w:tcW w:w=\"2400\" w:type=\"dxa\"/></w:tcPr><w:p><w:r><w:rPr><w:rFonts w:eastAsia=\"宋体\"/><w:sz w:val=\"20\"/></w:rPr><w:t xml:space=\"preserve\">").append(esc(value)).append("</w:t></w:r></w:p></w:tc>");
                    }
                    body.append("</w:tr>");
                }
                body.append("</w:tbl>");
                continue;
            }
            boolean heading=clean && first && !t.isEmpty() && t.length()<=32;
            int after=clean?(t.isEmpty()?80:160):100;
            int size=heading?32:22;
            String bold=heading?"<w:b/>":"";
            String align=heading?"<w:jc w:val=\"center\"/>":"";
            body.append("<w:p><w:pPr><w:spacing w:after=\"").append(after).append("\" w:line=\"360\" w:lineRule=\"auto\"/>")
                .append(align).append("</w:pPr><w:r><w:rPr><w:rFonts w:eastAsia=\"宋体\"/><w:sz w:val=\"").append(size).append("\"/>").append(bold)
                .append("</w:rPr><w:t xml:space=\"preserve\">").append(esc(lines[i])).append("</w:t></w:r></w:p>");
            if(!t.isEmpty()) first=false;
            i++;
        }
        String xml="<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>"+body+
            "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\"/></w:sectPr></w:body></w:document>";
        ByteArrayOutputStream bytes=new ByteArrayOutputStream(); ZipOutputStream z=new ZipOutputStream(bytes);
        put(z,"[Content_Types].xml","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>");
        put(z,"_rels/.rels","<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
        put(z,"word/document.xml",xml); z.close(); return bytes.toByteArray();
    }
    private void put(ZipOutputStream z,String n,String s)throws Exception{z.putNextEntry(new ZipEntry(n));z.write(s.getBytes("UTF-8"));z.closeEntry();}

}
