package app.adshield.home;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;

public class WizardActivity extends Activity {
    private LinearLayout list; private TextView progress; private final ArrayList<CheckBox> checks=new ArrayList<>();
    private final String[] labels={"Install Ad Shield","Turn blocking on and tap Allow on the VPN prompt","Always-on VPN on in Android settings","Battery set to Unrestricted for Ad Shield","Install Ad-Free Tube Setup","Install MicroG helper, arm64 icon build","Download the exact clean YouTube version the setup app names. Do NOT install that download; let Tube Setup patch it.","Install patched YouTube and sign in","Install Spotube","Sign in to Spotube","Set streaming quality 96 kbps and smart transitions off BEFORE first play"};
    @Override public void onCreate(Bundle b){super.onCreate(b); build();}
    @Override protected void onResume(){super.onResume(); int[] auto={0,1,4,5,7,8}; for(int i:auto) if(i<checks.size()) checks.get(i).setChecked(detected(i)); if(checks.size()>10){boolean all=true; for(String key:MainActivity.MUSIC_KEYS) all &= getSharedPreferences(MainActivity.PREFS,0).getBoolean(key,false); checks.get(10).setChecked(all);} if(progress!=null) updateProgress();}
    private void build(){
        ScrollView s=new ScrollView(this); list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(18,18,18,24); s.addView(list); setContentView(s);
        TextView title=new TextView(this); title.setText("Setup guide"); title.setTextSize(26); title.setPadding(0,0,0,8); list.addView(title);
        progress=new TextView(this); progress.setTextSize(16); list.addView(progress);
        for(int i=0;i<labels.length;i++) addStep(i);
        Button done=new Button(this); done.setText("Done"); done.setAllCaps(false); done.setOnClickListener(v->finish()); list.addView(done); updateProgress();
    }
    private void addStep(int i){
        final int n=i; LinearLayout group=new LinearLayout(this); group.setOrientation(LinearLayout.VERTICAL); group.setPadding(0,10,0,10); list.addView(group);
        TextView title=new TextView(this); title.setText((i+1)+". "+labels[i]); title.setTextSize(16); if(i==6)title.setTypeface(null,1); group.addView(title);
        boolean auto=i==0||i==1||i==4||i==5||i==7||i==8;
        CheckBox c=new CheckBox(this); c.setText(auto?"Detected automatically":i==10?"Checklist complete":"Mark complete"); c.setChecked(getSharedPreferences(MainActivity.PREFS,0).getBoolean("wizard_"+i,false));
        if(auto){ boolean detected=detected(i); c.setChecked(detected); c.setEnabled(false); }
        if(i==10){boolean all=true;for(String key:MainActivity.MUSIC_KEYS)all &= getSharedPreferences(MainActivity.PREFS,0).getBoolean(key,false);c.setChecked(all);c.setEnabled(false);}
        c.setOnCheckedChangeListener((v,on)->{getSharedPreferences(MainActivity.PREFS,0).edit().putBoolean("wizard_"+n,on).apply(); updateProgress();}); checks.add(c); group.addView(c);
        if(i==7){CheckBox sign=new CheckBox(this);sign.setText("Sign in to patched YouTube");sign.setChecked(getSharedPreferences(MainActivity.PREFS,0).getBoolean("wizard_youtube_signin",false));sign.setOnCheckedChangeListener((v,on)->{getSharedPreferences(MainActivity.PREFS,0).edit().putBoolean("wizard_youtube_signin",on).apply();updateProgress();});group.addView(sign);}
        if(i==0) group.addView(Installer.downloadButton(this,Installer.AD_SHIELD));
        if(i==4) group.addView(Installer.downloadButton(this,Installer.TUBE_SETUP));
        if(i==5) group.addView(Installer.downloadButton(this,Installer.MICROG));
        if(i==8) group.addView(Installer.downloadButton(this,Installer.SPOTUBE));
        if(i==2) action(group,"Open VPN settings",()->open(Settings.ACTION_VPN_SETTINGS,Settings.ACTION_SETTINGS));
        if(i==3) action(group,"Open Ad Shield app settings",()->open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",Packages.AD_SHIELD,null)));
        if(i==6){TextView w=new TextView(this);w.setText("Important: do not install the clean download. Tube Setup patches it.");w.setTypeface(null,1);group.addView(w); TextView note=new TextView(this);note.setText("Tube Setup names the exact version to download. Download only; never install that file yourself.");group.addView(note);}
        if(i==10){ for(int j=0;j<3;j++){ final int k=j; CheckBox m=new CheckBox(this); m.setText(new String[]{"Streaming quality set to 96 kbps","Smart transitions off","Music caching on"}[j]); m.setChecked(getSharedPreferences(MainActivity.PREFS,0).getBoolean(MainActivity.MUSIC_KEYS[j],false)); m.setOnCheckedChangeListener((v,on)->{getSharedPreferences(MainActivity.PREFS,0).edit().putBoolean(MainActivity.MUSIC_KEYS[k],on).apply(); boolean all=true;for(String key:MainActivity.MUSIC_KEYS)all &= getSharedPreferences(MainActivity.PREFS,0).getBoolean(key,false);c.setChecked(all);updateProgress();}); group.addView(m); } }
    }
    private boolean detected(int i){ if(i==0)return MainActivity.readShield(this).installed; if(i==1){MainActivity.Shield s=MainActivity.readShield(this);return s.installed&&s.query&&s.blocking==1;} if(i==4)return has(Packages.TUBE_SETUP); if(i==5)return has(Packages.MICROG); if(i==7)return !patched().isEmpty(); return !Packages.firstInstalled(getPackageManager(),Packages.SPOTUBE).isEmpty(); }
    private String patched(){String p=Packages.firstInstalled(getPackageManager(),Packages.PATCHED_YOUTUBE);if(!p.isEmpty())return p; try{for(android.content.pm.PackageInfo installed:getPackageManager().getInstalledPackages(0)){String n=installed.packageName.toLowerCase();if(n.contains("morphe")&&n.contains("youtube"))return installed.packageName;}}catch(Exception ignored){}return "";}
    private boolean has(String p){try{getPackageManager().getPackageInfo(p,0);return true;}catch(Exception e){return false;}}
    private void action(LinearLayout g,String label,Runnable r){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->r.run());g.addView(b);}
    private void open(String action,String fallback){try{startActivity(new Intent(action));}catch(Exception e){try{startActivity(new Intent(fallback));}catch(Exception ignored){}}}
    private void open(String action,Uri uri){try{startActivity(new Intent(action,uri));}catch(Exception ignored){}}
    private void updateProgress(){int count=0;for(int i=0;i<checks.size();i++){boolean done=checks.get(i).isChecked();if(i==7)done &= getSharedPreferences(MainActivity.PREFS,0).getBoolean("wizard_youtube_signin",false);if(done)count++;}progress.setText(count+" of 11 done");}
}
