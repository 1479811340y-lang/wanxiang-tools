package com.example.gameassistant;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(8, 13, 19);
    private final int panel = Color.rgb(17, 27, 36);
    private final int green = Color.rgb(36, 210, 151);
    private LinearLayout root, body;
    private TextView coinValue, gemValue, status;
    private int coins = 1000, gems = 100;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(11, 17, 24));
        getWindow().setNavigationBarColor(Color.rgb(11, 17, 24));
        showPage("首页");
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        d.setStroke(1, Color.rgb(39, 61, 72));
        return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private void pad(View v, int n) { v.setPadding(n,n,n,n); }
    private void addCard(String title, String subtitle) {
        LinearLayout c = column(); c.setBackground(shape(panel, 24)); pad(c, 28);
        TextView h = text(title, 18, Color.WHITE, true); c.addView(h);
        TextView s = text(subtitle, 13, Color.LTGRAY, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,-2); sp.topMargin=8; c.addView(s,sp);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=18;
        body.addView(c,cp);
    }
    private Button button(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.BLACK);
        b.setAllCaps(false); b.setBackground(shape(green, 18));
        b.setOnClickListener(v -> action.run()); return b;
    }
    private void showPage(String page) {
        root = column(); root.setBackgroundColor(bg);
        TextView header = text("🎮 万能游戏助手", 23, Color.WHITE, true); pad(header,24); root.addView(header);
        TextView sub = text("游戏管理 · 离线测试 · 数值工具", 13, Color.rgb(150,180,185), false); pad(sub,24); root.addView(sub);
        ScrollView scroll = new ScrollView(this); body = column(); pad(body,18); scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        if (page.equals("首页")) {
            addCard("欢迎使用", "版本 1.0 · 全简体中文 · 安卓手机");
            addCard("游戏管理", "登记你拥有或获准测试的离线游戏。");
            addCard("数值测试", "在本工具内模拟金币、钻石数值调整。");
            addCard("人物属性", "演示生命值、攻击力、防御力与速度参数。");
            addCard("重要说明", "本应用不会直接修改任意第三方游戏，也不能修改联网游戏服务器数据。");
            body.addView(button("开始数值测试", () -> showPage("数值测试")));
        } else if (page.equals("游戏管理")) {
            addCard("游戏管理", "添加自有游戏或授权离线测试项目。");
            EditText name = new EditText(this); name.setHint("输入游戏名称"); name.setTextColor(Color.WHITE); name.setHintTextColor(Color.GRAY); name.setBackground(shape(Color.rgb(10,20,27),16)); pad(name,16); body.addView(name);
            TextView result = text("尚未登记测试项目",14,Color.LTGRAY,false); body.addView(result);
            body.addView(button("添加项目", () -> { if(name.getText().length()>0) result.setText("已登记："+name.getText().toString()); else Toast.makeText(this,"请先输入游戏名称",Toast.LENGTH_SHORT).show(); }));
        } else if (page.equals("数值测试")) {
            addCard("金币与钻石", "以下数值仅保存在本工具的演示界面。");
            coinValue=text("金币："+coins,22,green,true); body.addView(coinValue);
            gemValue=text("钻石："+gems,22,green,true); body.addView(gemValue);
            body.addView(button("金币设为 999999", () -> { coins=999999; coinValue.setText("金币："+coins); }));
            body.addView(button("钻石设为 999999", () -> { gems=999999; gemValue.setText("钻石："+gems); }));
            body.addView(button("恢复初始数值", () -> { coins=1000; gems=100; coinValue.setText("金币："+coins); gemValue.setText("钻石："+gems); }));
        } else if (page.equals("属性工具")) {
            addCard("人物属性测试", "调整下面的演示参数，数值不会写入其他应用。");
            addSeek("生命值", 1, 10000, 100);
            addSeek("攻击力", 1, 5000, 50);
            addSeek("防御力", 1, 5000, 30);
            addSeek("游戏速度倍率", 1, 5, 1);
            Switch sw = new Switch(this); sw.setText("无敌状态演示"); sw.setTextColor(Color.WHITE); body.addView(sw);
            Switch unlock = new Switch(this); unlock.setText("全部关卡解锁演示"); unlock.setTextColor(Color.WHITE); body.addView(unlock);
        } else {
            addCard("软件设置", "界面语言：简体中文\n版本：万能游戏助手 1.0");
            addCard("兼容性说明", "如需实现某款游戏的真实离线修改，需要该游戏明确允许修改，并针对其数据格式单独开发适配。");
        }
        LinearLayout nav = new LinearLayout(this); nav.setBackgroundColor(Color.rgb(13,21,29)); nav.setGravity(Gravity.CENTER);
        String[] pages={"首页","游戏管理","数值测试","属性工具","设置"};
        for(String p:pages){ Button b=new Button(this); b.setText(p); b.setTextSize(11); b.setTextColor(p.equals(page)?green:Color.LTGRAY); b.setAllCaps(false); b.setBackgroundColor(Color.TRANSPARENT); b.setOnClickListener(v->showPage(p)); nav.addView(b,new LinearLayout.LayoutParams(0,58,1)); }
        root.addView(nav); setContentView(root);
    }
    private void addSeek(String title, int min, int max, int initial) {
        TextView label=text(title+"："+initial,15,Color.WHITE,true); body.addView(label);
        SeekBar seek=new SeekBar(this); seek.setMax(max-min); seek.setProgress(initial-min); body.addView(seek);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){label.setText(title+"："+(p+min));}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });
    }
}
