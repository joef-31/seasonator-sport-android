package uk.metv.sport;
import android.app.*;
import android.content.*;
import android.os.Build;
import com.google.firebase.messaging.*;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Arrays;

public final class SportMessaging extends FirebaseMessagingService {
    static final String TOPIC="metv-public-v1", CHANNEL="match_events", PREFS="sport_push";
    static void channel(Context c){if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel(CHANNEL,"Match notifications",NotificationManager.IMPORTANCE_HIGH);c.getSystemService(NotificationManager.class).createNotificationChannel(ch);}}
    static boolean follows(String raw,Map<String,String> d){try{JSONArray list=new JSONArray(raw);for(int i=0;i<list.length();i++){JSONArray k=new JSONArray(list.getString(i));if(!k.getString(0).equals(d.get("country")))continue;String v=k.getString(1);if(v.equals("team:"+d.get("home"))||v.equals("team:"+d.get("away"))||v.equals("comp:"+d.get("competition"))||v.equals("match:"+d.get("fixture")))return true;}}catch(Exception ignored){}return false;}
    static String key(String country,String value){return new JSONArray().put(country).put(value).toString();}
    static boolean includes(JSONArray a,String type){if(a==null)return false;for(int i=0;i<a.length();i++)if(type.equals(a.optString(i)))return true;return false;}
    static boolean allowed(android.content.SharedPreferences p,Map<String,String> d){
        String type=d.get("type");if(type==null)return false;
        if("test".equals(type))return true;
        String country=d.get("country"),match=key(country,"match:"+d.get("fixture"));
        try{JSONObject rules=new JSONObject(p.getString("rules","{}"));JSONArray favorites=new JSONArray(p.getString("favourites","[]"));
            boolean matchFollow=false;for(int i=0;i<favorites.length();i++)if(match.equals(favorites.optString(i)))matchFollow=true;
            if("test".equals(country)&&!matchFollow)return false;
            if(rules.has(match))return includes(rules.optJSONArray(match),type);
            String h=key(country,"team:"+d.get("home")),a=key(country,"team:"+d.get("away")),c=key(country,"comp:"+d.get("competition"));
            if(rules.has(h)||rules.has(a))return includes(rules.optJSONArray(h),type)||includes(rules.optJSONArray(a),type);
            if(rules.has(c))return includes(rules.optJSONArray(c),type);
        }catch(Exception ignored){}
        return follows(p.getString("favourites","[]"),d)&&Arrays.asList(p.getString("types","kickoff,goal,red,halftime,fulltime,reschedule").split(",")).contains(type);
    }
    @Override public void onNewToken(String token){if(getSharedPreferences(PREFS,0).getBoolean("enabled",false))FirebaseMessaging.getInstance().subscribeToTopic(TOPIC);}
    @Override public void onMessageReceived(RemoteMessage m){Map<String,String>d=m.getData();android.content.SharedPreferences p=getSharedPreferences(PREFS,0);if(!p.getBoolean("enabled",false))return;if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;String type=d.get("type");if(!allowed(p,d))return;String id=d.get("id");if(id==null||p.getBoolean("seen_"+id,false))return;String path=d.get("path");if(path==null||!path.startsWith("/app/"))return;channel(this);Intent intent=new Intent(this,MainActivity.class).putExtra("sport_path",path).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);PendingIntent pi=PendingIntent.getActivity(this,id.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);b.setSmallIcon(R.drawable.ic_notification).setContentTitle(d.get("title")).setContentText(d.get("body")).setStyle(new Notification.BigTextStyle().bigText(d.get("body"))).setContentIntent(pi).setAutoCancel(true).setWhen(System.currentTimeMillis()).setPriority(Notification.PRIORITY_HIGH);getSystemService(NotificationManager.class).notify(id,id.hashCode(),b.build());p.edit().putBoolean("seen_"+id,true).apply();}
}
