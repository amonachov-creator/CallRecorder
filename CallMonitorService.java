package lt.aleksej.callrecorder;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.telephony.*;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class CallMonitorService extends Service {
    private final Map<Integer,TelephonyCallback> callbacks=new HashMap<>();
    private MediaRecorder recorder; private TextToSpeech tts; private AudioManager audio; private int activeSlot=-1;
    @Override public void onCreate(){super.onCreate();audio=getSystemService(AudioManager.class);channel();startForeground(7,notification("Ожидание звонка"));tts=new TextToSpeech(this,s->{});register();}
    void channel(){NotificationManager n=getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("rec","Запись звонков",NotificationManager.IMPORTANCE_LOW));}
    Notification notification(String s){return new Notification.Builder(this,"rec").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("Запись звонков").setContentText(s).setOngoing(true).build();}
    void register(){
        SubscriptionManager sm=getSystemService(SubscriptionManager.class);TelephonyManager tm=getSystemService(TelephonyManager.class);
        List<SubscriptionInfo> list=sm.getActiveSubscriptionInfoList();if(list==null)return;
        for(SubscriptionInfo si:list){int slot=si.getSimSlotIndex()+1;if(Prefs.sim(this)!=0&&Prefs.sim(this)!=slot)continue;TelephonyCallback cb=new StateCb(slot);tm.createForSubscriptionId(si.getSubscriptionId()).registerTelephonyCallback(getMainExecutor(),cb);callbacks.put(si.getSubscriptionId(),cb);}
    }
    class StateCb extends TelephonyCallback implements TelephonyCallback.CallStateListener {final int slot;StateCb(int s){slot=s;}public void onCallStateChanged(int state){if(state==TelephonyManager.CALL_STATE_OFFHOOK)start(slot);else if(state==TelephonyManager.CALL_STATE_IDLE&&slot==activeSlot)stop();}}
    synchronized void start(int slot){if(recorder!=null||!Prefs.enabled(this))return;String number=NumberScreeningService.lastIncomingNumber;if(!Prefs.allowed(this,number))return;activeSlot=slot;
        try{if(Prefs.speaker(this)){audio.setMode(AudioManager.MODE_IN_COMMUNICATION);audio.setSpeakerphoneOn(true);}announce();File dir=new File(getExternalFilesDir(null),"Recordings");dir.mkdirs();String stamp=LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));File out=new File(dir,stamp+"_SIM"+slot+".m4a");recorder=new MediaRecorder(this);recorder.setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION);recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);recorder.setAudioEncodingBitRate(96000);recorder.setAudioSamplingRate(44100);recorder.setOutputFile(out);recorder.prepare();recorder.start();getSystemService(NotificationManager.class).notify(7,notification("Идёт запись • SIM "+slot));}
        catch(Exception e){recorder=null;getSystemService(NotificationManager.class).notify(7,notification("Ошибка записи: "+e.getClass().getSimpleName()));}}
    void announce(){String n=Prefs.notice(this);if("voice".equals(n))tts.speak("Разговор записывается",TextToSpeech.QUEUE_FLUSH,null,"notice");else if("beep".equals(n)){ToneGenerator g=new ToneGenerator(AudioManager.STREAM_VOICE_CALL,80);g.startTone(ToneGenerator.TONE_PROP_BEEP,500);new Handler(Looper.getMainLooper()).postDelayed(g::release,700);}}
    synchronized void stop(){if(recorder!=null){try{recorder.stop();}catch(Exception ignored){}recorder.release();recorder=null;}activeSlot=-1;audio.setSpeakerphoneOn(false);audio.setMode(AudioManager.MODE_NORMAL);NumberScreeningService.lastIncomingNumber=null;getSystemService(NotificationManager.class).notify(7,notification("Ожидание звонка"));}
    @Override public void onDestroy(){stop();TelephonyManager tm=getSystemService(TelephonyManager.class);for(TelephonyCallback cb:callbacks.values())tm.unregisterTelephonyCallback(cb);if(tts!=null)tts.shutdown();super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
