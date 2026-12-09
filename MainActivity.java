package lt.aleksej.callrecorder;

import android.Manifest;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.stream.Collectors;

public class MainActivity extends Activity {
    LinearLayout root; TextView status; EditText numbers;
    @Override public void onCreate(Bundle b){super.onCreate(b); build(); requestPermissions();}
    TextView title(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(Color.rgb(25,25,25));v.setPadding(0,14,0,8);return v;}
    Spinner spinner(String[] items,int selected){Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,items));s.setSelection(selected);return s;}
    void build(){
        ScrollView scroll=new ScrollView(this); root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(40,35,40,45);scroll.addView(root);setContentView(scroll);
        root.addView(title("Запись телефонных звонков",26));
        TextView info=title("Версия без root. Для слышимости собеседника рекомендуется громкая связь. Записи хранятся только на телефоне.",15);root.addView(info);
        Switch enabled=new Switch(this);enabled.setText("Автоматическая запись включена");enabled.setChecked(Prefs.enabled(this));root.addView(enabled);enabled.setOnCheckedChangeListener((v,x)->{Prefs.put(this,"enabled",x);syncService();});
        root.addView(title("Какие звонки записывать",17));
        Spinner mode=spinner(new String[]{"Все звонки","Только выбранные номера"},"selected".equals(Prefs.mode(this))?1:0);root.addView(mode);mode.setOnItemSelectedListener(listener(i->Prefs.put(this,"mode",i==0?"all":"selected")));
        numbers=new EditText(this);numbers.setHint("Номера через запятую, например +370..., +48...");numbers.setMinLines(2);numbers.setText(String.join(", ",Prefs.numbers(this)));root.addView(numbers);
        Button save=new Button(this);save.setText("Сохранить номера");root.addView(save);save.setOnClickListener(v->{Prefs.setNumbers(this,Arrays.stream(numbers.getText().toString().split(",")).map(String::trim).filter(x->!x.isEmpty()).collect(Collectors.toCollection(HashSet::new)));toast("Номера сохранены");});
        root.addView(title("SIM-карта",17));
        Spinner sim=spinner(new String[]{"Обе SIM","Только SIM 1","Только SIM 2"},Prefs.sim(this));root.addView(sim);sim.setOnItemSelectedListener(listener(i->Prefs.put(this,"sim",i)));
        root.addView(title("Предупреждение после ответа",17));
        int ni="beep".equals(Prefs.notice(this))?1:"none".equals(Prefs.notice(this))?2:0;
        Spinner notice=spinner(new String[]{"Фраза: «Разговор записывается»","Звуковой сигнал","Не предупреждать"},ni);root.addView(notice);notice.setOnItemSelectedListener(listener(i->Prefs.put(this,"notice",i==0?"voice":i==1?"beep":"none")));
        Switch speaker=new Switch(this);speaker.setText("Автоматически включать громкую связь");speaker.setChecked(Prefs.speaker(this));root.addView(speaker);speaker.setOnCheckedChangeListener((v,x)->Prefs.put(this,"speaker",x));
        Button role=new Button(this);role.setText("Разрешить определение номера");root.addView(role);role.setOnClickListener(v->requestScreeningRole());
        Button open=new Button(this);open.setText("Открыть папку записей");root.addView(open);open.setOnClickListener(v->{Intent i=new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS);startActivity(i);});
        status=title("",14);root.addView(status);syncService();
    }
    AdapterView.OnItemSelectedListener listener(java.util.function.IntConsumer c){return new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?>p,View v,int i,long l){c.accept(i);}public void onNothingSelected(AdapterView<?>p){}};}
    void requestPermissions(){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.READ_PHONE_STATE,Manifest.permission.READ_PHONE_NUMBERS,Manifest.permission.READ_CALL_LOG,Manifest.permission.POST_NOTIFICATIONS},10);}
    void requestScreeningRole(){RoleManager r=getSystemService(RoleManager.class);if(r!=null&&r.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)&&!r.isRoleHeld(RoleManager.ROLE_CALL_SCREENING))startActivityForResult(r.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),11);else toast("Разрешение уже включено или недоступно");}
    void syncService(){if(status==null)return;if(Prefs.enabled(this)){startForegroundService(new Intent(this,CallMonitorService.class));status.setText("Служба активна");}else{stopService(new Intent(this,CallMonitorService.class));status.setText("Служба выключена");}}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
