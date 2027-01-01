package app.adshield.home;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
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
    private LinearLayout root, gamesBody, tubeBody, musicBody, updateBody, updateRows;
    // Static so rotation / rapid reopening shares one check, its results,
    // and its debounce clock instead of starting over each time.
    private static boolean updateInFlight;
    private static long lastUpdateStartedMs;
    private static String lastUpdateSnapshot;
    private static String[] lastUpdateRows;

    @Override public void onCreate(Bundle b) { super.onCreate(b); current=this; build(); }
    @Override protected void onResume() { super.onResume(); if (root != null) { refresh(); renderUpdateRows(lastUpdateRows); maybeCheckUpdates(false); } }

    private void build() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18), dp(20), dp(18), dp(26)); root.setBackgroundColor(Color.rgb(246,248,250));
        scroll.addView(root); setContentView(scroll);
        TextView title = text("Ad Shield Home", 28, Color.rgb(23,50,77), true); root.addView(title);
        root.addView(text("One front door for your privacy tools", 15, Color.DKGRAY, false));
        gamesBody = card("GAMES · AD SHIELD"); tubeBody = card("YOUTUBE"); musicBody = card("MUSIC · SPOTUBE");
        Button wizard = button("Setup guide"); wizard.setOnClickListener(v -> startActivity(new Intent(this, WizardActivity.class))); root.addView(wizard);
        updateBody = card("UPDATES"); Button check = button("Check for updates"); check.setOnClickListener(v -> maybeCheckUpdates(true)); updateBody.addView(check);
        updateRows = new LinearLayout(this); updateRows.setOrientation(LinearLayout.VERTICAL); updateBody.addView(updateRows);
        refresh(); renderUpdateRows(lastUpdateRows);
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
    private void addDownload(LinearLayout box,Installer.Piece piece) { box.addView(Installer.downloadButton(this,piece)); }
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
    private void component(String cls) { try { Intent i=new Intent(); i.setClassName(Packages.AD_SHIELD,cls); startActivity(i); } catch(Exception e){toast("That Ad Shield screen is not available.");} }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }

    static final class Shield { boolean installed, query; int blocking; long blocked, ads, trackers, unknown, bad, time; String app,domain,list; }
    static Shield readShield(Activity a) {
        Shield s=new Shield(); try { PackageInfo p=a.getPackageManager().getPackageInfo(Packages.AD_SHIELD,0); s.installed=true; } catch(Exception e){return s;}
        Cursor c=null; try {
            c=a.getContentResolver().query(Uri.parse("content://"+Packages.AD_SHIELD+".status"),null,null,null,null);
            if(c!=null && c.moveToFirst()) { s.query=true; s.blocking=c.getInt(c.getColumnIndexOrThrow("blocking")); s.blocked=c.getLong(c.getColumnIndexOrThrow("blocked_today")); s.ads=c.getLong(c.getColumnIndexOrThrow("ads")); s.trackers=c.getLong(c.getColumnIndexOrThrow("trackers")); s.unknown=c.getLong(c.getColumnIndexOrThrow("unknown")); s.bad=c.getLong(c.getColumnIndexOrThrow("known_bad")); s.app=str(c,"latest_known_bad_app"); s.domain=str(c,"latest_known_bad_domain"); s.list=str(c,"latest_known_bad_list"); s.time=c.getLong(c.getColumnIndexOrThrow("latest_known_bad_time")); }
        } catch(Exception ignored) { s.query=false; } finally { if(c!=null)c.close(); } return s;
    }
    private static String str(Cursor c,String col) { int i=c.getColumnIndex(col); return i<0||c.isNull(i)?"":c.getString(i); }
    private void renderGames() {
        gamesBody.removeViews(1,gamesBody.getChildCount()-1); Shield s=readShield(this);
        if(!s.installed) { dotLine(gamesBody,"Ad Shield · not installed",false,true); addDownload(gamesBody,Installer.AD_SHIELD); return; }
        line(gamesBody,"Ad Shield","Installed · "+version(Packages.AD_SHIELD));
        if(!s.query) dotLine(gamesBody,"Live status unavailable · update Ad Shield to see live status",false,false);
        else { dotLine(gamesBody,"Blocking "+(s.blocking==1?"on":"off"),s.blocking==1,s.blocking!=1); line(gamesBody,"Blocked today",String.valueOf(s.blocked)); line(gamesBody,"X-ray totals","Ads "+s.ads+" · trackers "+s.trackers+" · unknown "+s.unknown+" · known-bad "+s.bad);
            if(s.bad>0 && (!s.domain.isEmpty() || !s.app.isEmpty())) { String who=s.app.isEmpty()?"unknown app":s.app; if(s.time>0) who += ", "+DateFormat.getDateTimeInstance().format(new Date(s.time)); line(gamesBody,"Latest known-bad",(s.domain.isEmpty()?"unknown domain":s.domain)+" in "+who+" — a reason to look, not an accusation"); }
        }
        addButton(gamesBody,"Open Ad Shield",()->launch(Packages.AD_SHIELD)); addButton(gamesBody,"Doctor",()->component("dnsfilter.android.DoctorActivity")); addButton(gamesBody,"X-ray report",()->component("dnsfilter.android.XRayActivity")); addDownload(gamesBody,Installer.AD_SHIELD);
    }

    private String patchedPackage() { String p=Packages.firstInstalled(getPackageManager(),Packages.PATCHED_YOUTUBE); if(!p.isEmpty())return p; try { for(PackageInfo i:getPackageManager().getInstalledPackages(0)) { String n=i.packageName.toLowerCase(); if(n.contains("morphe")&&n.contains("youtube"))return i.packageName; } } catch(Exception ignored){} return ""; }
    private void renderTube() {
        tubeBody.removeViews(1,tubeBody.getChildCount()-1); String patched=patchedPackage(); boolean setup=installed(Packages.TUBE_SETUP), micro=installed(Packages.MICROG);
        boolean tubeReady=!patched.isEmpty()&&micro;
        dotLine(tubeBody,"Patched YouTube · "+(patched.isEmpty()?"missing":"present · "+version(patched)),tubeReady,!setup&&patched.isEmpty());
        dotLine(tubeBody,"MicroG · "+(micro?"present · "+version(Packages.MICROG):"missing"),tubeReady,!setup&&patched.isEmpty());
        dotLine(tubeBody,"Tube Setup · "+(setup?"present · "+version(Packages.TUBE_SETUP):"missing"),setup,!setup);
        dotLine(tubeBody,patched.isEmpty()?(setup?"Setup needs finishing":"YouTube setup not installed"):micro?"YouTube and MicroG present":"MicroG helper missing",tubeReady,!setup&&patched.isEmpty());
        dotLine(tubeBody,"Patch freshness: unknown — open Tube Setup to check",false,false);
        if(setup && patched.isEmpty()) line(tubeBody,"Setup","Setup is not finished yet.");
        addButton(tubeBody,"Open YouTube",()->{if(patched.isEmpty())toast("Patched YouTube is not installed.");else launch(patched);});
        if(setup)addButton(tubeBody,"Open Tube Setup / Re-run setup",()->launch(Packages.TUBE_SETUP));
        addDownload(tubeBody,Installer.TUBE_SETUP); addDownload(tubeBody,Installer.MICROG);
    }

    private void renderMusic() {
        musicBody.removeViews(1,musicBody.getChildCount()-1); String pkg=Packages.firstInstalled(getPackageManager(),Packages.SPOTUBE); boolean present=!pkg.isEmpty();
        boolean all=true; for(int i=0;i<3;i++){ final int ix=i; CheckBox c=new CheckBox(this); c.setText(new String[]{"Streaming quality set to 96 kbps","Smart transitions off","Music caching on"}[i]); c.setChecked(getSharedPreferences(PREFS,0).getBoolean(MUSIC_KEYS[i],false)); c.setOnCheckedChangeListener((v,on)->{getSharedPreferences(PREFS,0).edit().putBoolean(MUSIC_KEYS[ix],on).apply(); renderMusic();}); musicBody.addView(c); all &= c.isChecked(); }
        dotLine(musicBody,"Spotube · "+(present?"present · "+version(pkg)+(all?" · settings confirmed by you":""):"missing"),present&&all,!present);
        line(musicBody,"Confirmed by you","This app cannot read Spotube's settings.");
        addButton(musicBody,"Open Spotube",()->{if(present)launch(pkg);else toast("Spotube is not installed.");});
        addDownload(musicBody,Installer.SPOTUBE);
    }

    private String installedVersion(Installer.Piece piece) {
        String pkg = Packages.firstInstalled(getPackageManager(), piece.expectedPackages);
        return pkg.isEmpty() ? "" : version(pkg);
    }
    private String updateSnapshot(Installer.Piece[] pieces) {
        StringBuilder b = new StringBuilder();
        for (Installer.Piece piece : pieces) b.append(piece.id).append('=').append(installedVersion(piece)).append(';');
        return b.toString();
    }
    private void renderUpdateRows(String[] rows) {
        if (updateRows == null) return;
        Installer.Piece[] pieces = UpdateCheck.pieces();
        updateRows.removeAllViews();
        for (int i = 0; i < pieces.length; i++) {
            String row = rows != null && i < rows.length ? rows[i] : null;
            if (row == null) row = UpdateCheck.checkingText(pieces[i].displayName, installedVersion(pieces[i]));
            int color = row.contains("update available") ? Color.rgb(175,115,0) : Color.DKGRAY;
            updateRows.addView(text(row, 14, color, false));
            addDownload(updateRows, pieces[i]);
        }
    }
    // Runs on hub open (onResume) and from the manual button. Async: the
    // screen paints first, each row updates when its answer lands.
    private void maybeCheckUpdates(boolean manual) {
        final Installer.Piece[] pieces = UpdateCheck.pieces();
        final String snapshot = updateSnapshot(pieces);
        boolean changed = lastUpdateSnapshot != null && !snapshot.equals(lastUpdateSnapshot);
        synchronized (MainActivity.class) {
            if (!UpdateCheck.shouldCheck(manual, updateInFlight, System.currentTimeMillis(), lastUpdateStartedMs, changed)) return;
            updateInFlight = true; lastUpdateStartedMs = System.currentTimeMillis();
        }
        final String[] result = new String[pieces.length];
        renderUpdateRows(result);
        new Thread(() -> {
            try {
                for (int i = 0; i < pieces.length; i++) {
                    String tag = "";
                    try {
                        HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/" + pieces[i].repo + "/releases/latest").openConnection();
                        c.setConnectTimeout(8000); c.setReadTimeout(8000);
                        c.setRequestProperty("User-Agent", Installer.USER_AGENT);
                        c.setRequestProperty("Accept", "application/vnd.github+json");
                        if (c.getResponseCode() == 200) {
                            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                            StringBuilder b = new StringBuilder(); String line;
                            while ((line = r.readLine()) != null) b.append(line);
                            r.close(); tag = Versioning.parseTag(b.toString());
                        }
                        c.disconnect();
                    } catch (Exception ignored) { tag = ""; }
                    result[i] = UpdateCheck.rowText(pieces[i].displayName, installedVersion(pieces[i]), tag);
                    final String[] partial = result.clone();
                    runOnUiThread(() -> renderOnCurrent(partial));
                }
            } finally {
                synchronized (MainActivity.class) {
                    updateInFlight = false; lastUpdateRows = result.clone(); lastUpdateSnapshot = snapshot;
                }
                runOnUiThread(() -> renderOnCurrent(result.clone()));
            }
        }).start();
    }
    private void renderOnCurrent(String[] rows) {
        // After rotation the running check belongs to the old screen;
        // paint its answers on whichever hub screen is showing now.
        if (current instanceof MainActivity) ((MainActivity) current).renderUpdateRows(rows);
    }
}
