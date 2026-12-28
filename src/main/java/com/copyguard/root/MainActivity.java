package com.copyguard.root;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private final int BG=0xff101820, CARD=0xff1a2731, TXT=0xffeef5f7, MUTED=0xffa6b8bf, ACCENT=0xff71e6c2;
    private LinearLayout list;
    private TextView rootLabel, count;
    private EditText search;
    private android.content.SharedPreferences prefs;
    private ClipboardOps ops;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<App> apps=new ArrayList<>();
    private boolean busy=false;
    private static final class App {
        String pkg,label; int uid; android.graphics.drawable.Drawable icon;
        App(String p,String l,int u,android.graphics.drawable.Drawable i){pkg=p;label=l;uid=u;icon=i;}
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("original_modes",MODE_PRIVATE);
        ops=new ClipboardOps(android.os.Process.myUid()/100000);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        LinearLayout outer=new LinearLayout(this);
        outer.setOrientation(1); outer.setPadding(dp(18),dp(18),dp(18),dp(8)); outer.setBackgroundColor(BG);
        TextView header=label("CopyGuard",30,TXT,true); outer.addView(header);
        outer.addView(label("Защита буфера обмена",15,MUTED,false));
        rootLabel=label("Root: не проверен",14,ACCENT,true);
        LinearLayout bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(0,dp(14),0,dp(8));
        bar.addView(rootLabel,new LinearLayout.LayoutParams(0,-2,1));
        Button check=button("Проверить Root"); bar.addView(check); check.setOnClickListener(v->runTask("Проверка Root",()->{ops.checkRoot();return "Root доступен";},r->{rootLabel.setText("Root: доступен");toast(r);}));
        outer.addView(bar);
        TextView info=label("Выбери игру и запрети запись в буфер. Это отключает и ручное, и автоматическое копирование в ней.",14,MUTED,false);
        info.setPadding(0,0,0,dp(12));outer.addView(info);
        search=new EditText(this); search.setSingleLine(true);search.setTextColor(TXT);search.setHintTextColor(MUTED);search.setHint("Поиск приложения"); search.setTextSize(15);
        search.setPadding(dp(15),dp(12),dp(15),dp(12));search.setBackground(shape(CARD,13));outer.addView(search,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout sub=new LinearLayout(this);sub.setGravity(Gravity.CENTER_VERTICAL);sub.setPadding(0,dp(8),0,dp(4));
        count=label("",13,MUTED,false);sub.addView(count,new LinearLayout.LayoutParams(0,-2,1));
        Button restore=button("Отменить всё");sub.addView(restore);restore.setOnClickListener(v->restoreAll());outer.addView(sub);
        ScrollView scroll=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(1);scroll.addView(list);outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(outer);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){render();}public void afterTextChanged(Editable e){}});
        loadApps(); render();
    }
    private int dp(float d){return (int)(d*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView label(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private Button button(String t){Button b=new Button(this);b.setText(t);b.setTextSize(12);b.setTextColor(ACCENT);b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(CARD));return b;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void loadApps(){
        PackageManager pm=getPackageManager();
        for(ApplicationInfo i:pm.getInstalledApplications(0)){
            if(i.packageName.equals(getPackageName())||(i.flags&ApplicationInfo.FLAG_SYSTEM)!=0)continue;
            apps.add(new App(i.packageName,pm.getApplicationLabel(i).toString(),i.uid,pm.getApplicationIcon(i)));
        }
        apps.sort((a,b)->a.label.compareToIgnoreCase(b.label));
    }
    private void render(){
        list.removeAllViews();
        String q=search.getText().toString().toLowerCase(Locale.ROOT);
        int tracked=0, shown=0;
        for(App a:apps){
            boolean owned=prefs.contains(a.pkg);if(owned)tracked++;
            if(!a.label.toLowerCase(Locale.ROOT).contains(q)&&!a.pkg.toLowerCase(Locale.ROOT).contains(q))continue;
            shown++;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(12),dp(12),dp(12));row.setBackground(shape(CARD,14));
            ImageView image=new ImageView(this);image.setImageDrawable(a.icon);row.addView(image,new LinearLayout.LayoutParams(dp(42),dp(42)));
            LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(12),0,dp(8),0);
            TextView title=label(a.label,16,TXT,true);title.setMaxLines(2);body.addView(title);
            TextView pkg=label(a.pkg,11,MUTED,false);pkg.setMaxLines(2);body.addView(pkg);
            row.addView(body,new LinearLayout.LayoutParams(0,-2,1));
            TextView state=label(owned?"Настроено":"›",owned?11:24,owned?ACCENT:MUTED,true);row.addView(state);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);list.addView(row,lp);row.setOnClickListener(v->open(a));
        }
        count.setText("Приложения: "+shown+"  •  Настроено: "+tracked);
        if(shown==0)list.addView(label("Нет подходящих приложений",15,MUTED,false));
    }
    interface Task {String run()throws Exception;}
    interface Done {void run(String s);}
    private void runTask(String title,Task task,Done done){
        if(busy)return;busy=true;
        ProgressDialog dialog=new ProgressDialog(this);dialog.setMessage(title+"…");dialog.setCancelable(false);dialog.show();
        worker.execute(()->{
            String value=null,error=null;
            try{value=task.run();}catch(Exception e){error=e.getMessage()==null?e.toString():e.getMessage();}
            final String result=value, failure=error;
            runOnUiThread(()->{
                busy=false;if(isFinishing()||isDestroyed())return;dialog.dismiss();render();
                if(failure!=null)new AlertDialog.Builder(this).setTitle("Не удалось выполнить").setMessage(failure).setPositiveButton("ОК",null).show();
                else done.run(result);
            });
        });
    }
    private void validate(App a)throws Exception {
        ApplicationInfo current=getPackageManager().getApplicationInfo(a.pkg,0);
        if(current.uid!=a.uid || (current.flags&ApplicationInfo.FLAG_SYSTEM)!=0)throw new Exception("Приложение изменилось. Перезапусти CopyGuard.");
    }
    private void open(App a){
        runTask("Чтение режима",()->{ops.checkRoot();validate(a);return ops.get(a.pkg);},mode->{
            rootLabel.setText("Root: доступен");
            boolean owned=prefs.contains(a.pkg);
            String human="ignore".equals(mode)?"Запись заблокирована":("allow".equals(mode)||"default".equals(mode))?"Запись разрешена":"Особый режим: "+mode;
            AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(a.label).setMessage(human+"\n\n"+a.pkg).setNegativeButton("Закрыть",null);
            if(owned){
                b.setPositiveButton("Восстановить", (d,w)->change(a,false));
                if(!"ignore".equals(mode))b.setNeutralButton("Блокировать снова",(d,w)->change(a,true));
            }else if(!"ignore".equals(mode)&&!"deny".equals(mode))b.setPositiveButton("Запретить копирование",(d,w)->change(a,true));
            else b.setMessage(human+"\nЭтот режим настроен вне CopyGuard. Мы его не меняем.\n\n"+a.pkg);
            b.show();
        });
    }
    private void change(App a, boolean block){
        runTask(block?"Блокировка":"Восстановление",()->{
            ops.checkRoot();validate(a);
            String before=ops.get(a.pkg);
            if(block){
                if(!prefs.contains(a.pkg)){
                    if("ignore".equals(before)||"deny".equals(before))throw new Exception("Запрет уже установлен другим способом.");
                    if(!prefs.edit().putString(a.pkg,before).commit())throw new Exception("Не удалось сохранить исходный режим.");
                }
                ops.set(a.pkg,"ignore");
                return "Копирование запрещено";
            }
            restore(a);return "Исходный режим восстановлен";
        },this::toast);
    }
    private void restore(App a)throws Exception{
        validate(a);
        String saved=prefs.getString(a.pkg,null);if(saved==null)return;
        String current=ops.get(a.pkg);
        if(!"ignore".equals(current) && !saved.equals(current))throw new Exception("Режим был изменён вне CopyGuard: "+a.label+". Исходное значение сохранено.");
        if(!saved.equals(current))ops.set(a.pkg,saved);
        if(!prefs.edit().remove(a.pkg).commit())throw new Exception("Режим восстановлен, но запись не удалена.");
    }
    private void restoreAll(){
        if(prefs.getAll().isEmpty()){toast("Нет сохранённых изменений");return;}
        new AlertDialog.Builder(this).setTitle("Восстановить все приложения?").setMessage("Вернём исходные режимы записи в буфер обмена.").setNegativeButton("Отмена",null).setPositiveButton("Восстановить",(d,w)->runTask("Восстановление",()->{
            ops.checkRoot();int ok=0;StringBuilder errors=new StringBuilder();Set<String> remaining=new HashSet<>(prefs.getAll().keySet());
            for(App a:apps)if(remaining.remove(a.pkg))try{restore(a);ok++;}catch(Exception e){errors.append(a.label).append(": ").append(e.getMessage()).append("\n");}
            for(String p:remaining)errors.append(p).append(": приложение не найдено\n");
            if(errors.length()>0)throw new Exception("Восстановлено: "+ok+"\n"+errors);
            return "Восстановлено: "+ok;
        },this::toast)).show();
    }
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}
