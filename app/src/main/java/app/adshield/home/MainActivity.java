package app.adshield.home;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    static final String PREFS = "home";
    static final String[] MUSIC_KEYS = {"music_quality", "music_transitions", "music_cache"};
    private LinearLayout root, gamesBody, tubeBody, musicBody, updateBody;
    private final String[] repos = {"battlesbudz/ad-shield", "battlesbudz/morphe-manager", "battlesbudz/ad-shield-home", "team-spotube/spotube"};
    private final String[] updateNames = {"Ad Shield", "Tube Setup", "Ad Shield Home", "Spotube"};

    @Override public void onCreate(Bundle b) { super.onCreate(b); current=this; build(); }
    @Override protected void onResume() { super.onResume(); if (root != null) refresh(); }

    private void build() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18), dp(20), dp(18), dp(26)); root.setBackgroundColor(Color.rgb(246,248,250));
        scroll.addView(root); setContentView(scroll);
        TextView title = text("Ad Shield Home", 28, Color.rgb(23,50,77), true); root.addView(title);
        root.addView(text("One front door for your privacy tools", 15, Color.DKGRAY, false));
        gamesBody = card("GAMES · AD SHIELD"); tubeBody = card("YOUTUBE"); musicBody = card("MUSIC · SPOTUBE");
        Button wizard = button("Setup guide"); wizard.setOnClickListener(v -> startActivity(new Intent(this, WizardActivity.class))); root.addView(wizard);
        updateBody = card("UPDATES"); Button check = button("Check for updates"); check.setOnClickListener(v -> checkUpdates()); updateBody.addView(check);
        refresh();
    }

    private LinearLayout card(String heading) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(16),dp(13),dp(16),dp(15)); box.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(14); root.addView(box,p);
        box.addView(text(heading,17,Color.rgb(23,50,77),true)); return box;
    }
    static TextView text(String s,int size,int color,boolean bold) { TextView t=new TextView(current, null); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(null,1); t.setPadding(0,dp(5),0,dp(5)); return t; }
    private static Activity current;
    private static int dp(float x) { return (int)(x * current.getResources().getDisplayMetrics().density + .5f); }
    private Button button(String label) { Button b=new Button(this); b.setText(label); b.setAllCaps(false); return b; }
    private void addButton(LinearLayout box,String label,Runnable action) { Button b=button(label); b.setOnClickListener(v -> action.run()); box.addView(b); }
    private void line(LinearLayout box,String label,String state) { TextView t=text(label+"\n"+state,15,Color.DKGRAY,false); box.addView(t); }
    private void dotLine(LinearLayout box,String label,boolean good,boolean bad) {
        int c=good?Color.rgb(30,135,75):bad?Color.rgb(190,50,45):Color.rgb(190,135,0);
        TextView t=text("●  "+label,15,c,true); box.addView(t);
    }
    private void refresh() {
        current=this;
        renderGames(); renderTube(); renderMusic();
    }

    private boolean installed(String pkg) { try { getPackageManager().getPackageInfo(pkg,0); return true; } catch (Exception e) { return false; } }
    private String version(String pkg) { try { PackageInfo i=getPackageManager().getPackageInfo(pkg,0); return i.versionName==null?"version unknown":i.versionName; } catch(Exception e){return "";} }
    private void launch(String pkg) { try { Intent i=getPackageManager().getLaunchIntentForPackage(pkg); if(i==null) throw new Exception(); startActivity(i); } catch(Exception e){ toast("Could not open that app."); } }
    private void external(String url) { try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); } catch(Exception e){toast("Could not open the link.");} }
    private void component(String cls) { try { Intent i=new Intent(); i.setClassName("app.adshield.blocker",cls); startActivity(i); } catch(Exception e){toast("That Ad Shield screen is not available.");} }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }

    private static class Shield { boolean installed, query; int blocking; long blocked, ads, trackers, unknown, bad, time; String app,domain,list; }
    static Shield readShield(Activity a) {
        Shield s=new Shield(); try { PackageInfo p=a.getPackageManager().getPackageInfo("app.adshield.blocker",0); s.installed=true; } catch(Exception e){return s;}
        Cursor c=null; try {
            c=a.getContentResolver().query(Uri.parse("content://app.adshield.blocker.status"),null,null,null,null);
            if(c!=null && c.moveToFirst()) { s.query=true; s.blocking=c.getInt(c.getColumnIndexOrThrow("blocking")); s.blocked=c.getLong(c.getColumnIndexOrThrow("blocked_today")); s.ads=c.getLong(c.getColumnIndexOrThrow("ads")); s.trackers=c.getLong(c.getColumnIndexOrThrow("trackers")); s.unknown=c.getLong(c.getColumnIndexOrThrow("unknown")); s.bad=c.getLong(c.getColumnIndexOrThrow("known_bad")); s.app=str(c,"latest_known_bad_app"); s.domain=str(c,"latest_known_bad_domain"); s.list=str(c,"latest_known_bad_list"); s.time=c.getLong(c.getColumnIndexOrThrow("latest_known_bad_time")); }
        } catch(Exception ignored) { s.query=false; } finally { if(c!=null)c.close(); } return s;
    }
    private static String str(Cursor c,String col) { int i=c.getColumnIndex(col); return i<0||c.isNull(i)?"":c.getString(i); }
    private void renderGames() {
        gamesBody.removeViews(1,gamesBody.getChildCount()-1); Shield s=readShield(this);
        if(!s.installed) { dotLine(gamesBody,"Ad Shield · not installed",false,true); addButton(gamesBody,"Get Ad Shield",()->external("https://github.com/battlesbudz/ad-shield/releases/latest")); return; }
        line(gamesBody,"Ad Shield","Installed · "+version("app.adshield.blocker"));
        if(!s.query) dotLine(gamesBody,"Live status unavailable · update Ad Shield to see live status",false,false);
        else { dotLine(gamesBody,"Blocking "+(s.blocking==1?"on":"off"),s.blocking==1,s.blocking!=1); line(gamesBody,"Blocked today",String.valueOf(s.blocked)); line(gamesBody,"X-ray totals","Ads "+s.ads+" · trackers "+s.trackers+" · unknown "+s.unknown+" · known-bad "+s.bad);
            if(s.bad>0 && (!s.domain.isEmpty() || !s.app.isEmpty())) { String who=s.app.isEmpty()?"unknown app":s.app; if(s.time>0) who += ", "+DateFormat.getDateTimeInstance().format(new Date(s.time)); line(gamesBody,"Latest known-bad",(s.domain.isEmpty()?"unknown domain":s.domain)+" in "+who+" — a reason to look, not an accusation"); }
        }
        addButton(gamesBody,"Open Ad Shield",()->launch("app.adshield.blocker")); addButton(gamesBody,"Doctor",()->component("dnsfilter.android.DoctorActivity")); addButton(gamesBody,"X-ray report",()->component("dnsfilter.android.XRayActivity"));
    }

    private String patchedPackage() { String[] c={"app.morphe.android.youtube","com.google.android.youtube.morphe","app.revanced.android.youtube","com.google.android.youtube"}; for(String p:c) if(p.contains("morphe") && installed(p)) return p; try { for(PackageInfo i:getPackageManager().getInstalledPackages(0)) { String n=i.packageName.toLowerCase(); if(n.contains("morphe")&&n.contains("youtube"))return i.packageName; } } catch(Exception ignored){} return ""; }
    private void renderTube() {
        tubeBody.removeViews(1,tubeBody.getChildCount()-1); String patched=patchedPackage(); boolean setup=installed("app.adfreetube.setup"), micro=installed("app.morphe.android.gms");
        boolean tubeReady=!patched.isEmpty()&&micro;
        dotLine(tubeBody,"Patched YouTube · "+(patched.isEmpty()?"missing":"present · "+version(patched)),tubeReady,!setup&&patched.isEmpty());
        dotLine(tubeBody,"MicroG · "+(micro?"present · "+version("app.morphe.android.gms"):"missing"),tubeReady,!setup&&patched.isEmpty());
        dotLine(tubeBody,"Tube Setup · "+(setup?"present · "+version("app.adfreetube.setup"):"missing"),false,!setup);
        dotLine(tubeBody,patched.isEmpty()?(setup?"Setup needs finishing":"YouTube setup not installed"):micro?"YouTube and MicroG present":"MicroG helper missing",tubeReady,!setup&&patched.isEmpty());
        dotLine(tubeBody,"Patch freshness: unknown — open Tube Setup to check",false,false);
        if(setup && patched.isEmpty()) line(tubeBody,"Setup","Setup is not finished yet.");
        addButton(tubeBody,"Open YouTube",()->{if(patched.isEmpty())toast("Patched YouTube is not installed.");else launch(patched);});
        addButton(tubeBody,setup?"Open Tube Setup / Re-run setup":"Get Tube Setup",()->{if(setup)launch("app.adfreetube.setup");else external("https://github.com/battlesbudz/morphe-manager/releases/latest");});
    }

    private void renderMusic() {
        musicBody.removeViews(1,musicBody.getChildCount()-1); String pkg=installed("oss.krtirtho.spotube")?"oss.krtirtho.spotube":installed("com.github.KRTirtho.spotube")?"com.github.KRTirtho.spotube":""; boolean present=!pkg.isEmpty();
        boolean all=true; for(int i=0;i<3;i++){ final int ix=i; CheckBox c=new CheckBox(this); c.setText(new String[]{"Streaming quality set to 96 kbps","Smart transitions off","Music caching on"}[i]); c.setChecked(getSharedPreferences(PREFS,0).getBoolean(MUSIC_KEYS[i],false)); c.setOnCheckedChangeListener((v,on)->{getSharedPreferences(PREFS,0).edit().putBoolean(MUSIC_KEYS[ix],on).apply(); renderMusic();}); musicBody.addView(c); all &= c.isChecked(); }
        dotLine(musicBody,"Spotube · "+(present?"present · "+version(pkg)+(all?" · settings confirmed by you":""):"missing"),present&&all,!present);
        line(musicBody,"Confirmed by you","This app cannot read Spotube's settings.");
        addButton(musicBody,"Open Spotube",()->{if(present)launch(pkg);else toast("Spotube is not installed.");});
        if(!present)addButton(musicBody,"Get Spotube",()->external("https://github.com/team-spotube/spotube/releases/latest"));
    }

    private void checkUpdates() {
        updateBody.removeViews(1,updateBody.getChildCount()-1); updateBody.addView(text("Checking releases…",14,Color.DKGRAY,false));
        new Thread(() -> { String[] result=new String[repos.length], urls=new String[repos.length];
            for(int i=0;i<repos.length;i++){ try { HttpURLConnection c=(HttpURLConnection)new URL("https://api.github.com/repos/"+repos[i]+"/releases/latest").openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setRequestProperty("User-Agent","Ad-Shield-Home/0.1.0"); c.setRequestProperty("Accept","application/vnd.github+json"); BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8")); StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line); r.close(); c.disconnect(); String tag=Versioning.parseTag(b.toString()); urls[i]=Versioning.parseHtmlUrl(b.toString()); String pkg=new String[]{"app.adshield.blocker","app.adfreetube.setup","app.adshield.home","oss.krtirtho.spotube"}[i]; if(tag.isEmpty())result[i]="could not check"; else if(!installed(pkg))result[i]="not installed · latest v"+tag; else result[i]=Versioning.compare(version(pkg),tag)>=0?"up to date":"update available: v"+tag; } catch(Exception e){result[i]="could not check";} }
            runOnUiThread(()->{ updateBody.removeViews(1,updateBody.getChildCount()-1); for(int i=0;i<result.length;i++){ final String url=urls[i]; TextView t=text(updateNames[i]+" · "+result[i],14,result[i].startsWith("update available")?Color.rgb(175,115,0):Color.DKGRAY,false); if(result[i].startsWith("update available")&&url!=null&&!url.isEmpty())t.setOnClickListener(v->external(url)); updateBody.addView(t); } });
        }).start();
    }
}
