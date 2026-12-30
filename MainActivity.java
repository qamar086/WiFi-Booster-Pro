package com.hmz.wifiboosterpro;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.wifi.*;
import android.os.*;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQ = 44;
    private WifiManager wifi;
    private LinearLayout root, networkList;
    private TextView status, details, speedDown, speedUp, ping;
    private Button scanButton, speedButton;
    private final int bg=Color.rgb(7,20,38), panel=Color.rgb(16,35,61), cyan=Color.rgb(66,215,245);
    private BroadcastReceiver scanReceiver;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        wifi=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
        buildUi();
        updateConnection();
        scanReceiver=new BroadcastReceiver(){@Override public void onReceive(Context c, Intent i){showNetworks();}};
        IntentFilter scanFilter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(scanReceiver, scanFilter, Context.RECEIVER_EXPORTED);
        else registerReceiver(scanReceiver, scanFilter);
        requestNeededPermissions();
    }
    private void buildUi(){
        ScrollView scroll=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(18),dp(22),dp(18),dp(28)); root.setBackgroundColor(bg); scroll.addView(root); setContentView(scroll);
        TextView title=text("⌁  WiFi Booster Pro",25,Color.WHITE,true); root.addView(title);
        root.addView(text("Native WiFi analyzer • speed test • optimization",13,0xff9db0ca,false));
        card("CONNECTION HEALTH");
        LinearLayout speedRow=new LinearLayout(this); speedRow.setOrientation(0);
        speedDown=metric(speedRow,"—","DOWNLOAD Mbps"); speedUp=metric(speedRow,"—","UPLOAD Mbps"); ping=metric(speedRow,"—","PING ms"); root.addView(speedRow);
        speedButton=button("RUN INTERNET SPEED TEST"); speedButton.setOnClickListener(v->runSpeedTest());
        status=text("Ready. Allow nearby WiFi permission to scan networks.",12,0xffb7c9df,false); root.addView(status);
        card("CURRENT CONNECTION"); details=text("Loading network details…",14,Color.WHITE,false); root.addView(details); Button refresh=button("REFRESH CONNECTION");root.addView(refresh);refresh.setOnClickListener(v->updateConnection());
        card("NEARBY WIFI NETWORKS");
        Button permissionButton=button("CHECK / REQUEST WIFI PERMISSIONS");
        permissionButton.setOnClickListener(v->requestNeededPermissions());
        scanButton=button("SCAN NEARBY NETWORKS"); scanButton.setOnClickListener(v->startScan());
        networkList=new LinearLayout(this);networkList.setOrientation(1);root.addView(networkList);
        card("SAFE OPTIMIZATION TIPS");
        addTip("Router placement","Place the router high, central and in an open area. Keep it away from thick walls and metal cabinets.");
        addTip("2.4 GHz vs 5 GHz","5 GHz is usually faster nearby; 2.4 GHz usually reaches farther through walls.");
        addTip("Channel guide","For 2.4 GHz at 20 MHz width, channels 1, 6 and 11 are common non-overlapping choices. Choose based on a real scan.");
        addTip("Security","Review connected devices in your router admin page. If you find an unknown device, change your WiFi password.");
        root.addView(text("Important: This app measures and analyzes. It cannot increase your ISP package speed or secretly boost router radio power.",12,0xffffc477,false));
    }
    private void card(String name){TextView t=text(name,12,cyan,true);t.setPadding(0,dp(22),0,dp(9));root.addView(t);}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);t.setPadding(0,dp(5),0,dp(5));return t;}
    private TextView metric(LinearLayout row,String value,String label){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(Gravity.CENTER);box.setPadding(dp(6),dp(12),dp(6),dp(12));box.setBackgroundColor(panel);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(10),dp(3),dp(10));row.addView(box,lp);TextView v=text(value,21,Color.WHITE,true);box.addView(v);box.addView(text(label,9,0xff9db0ca,false));return v;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setTextColor(Color.rgb(5,24,43));b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(cyan));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);root.addView(b,lp);return b;}
    private void addTip(String h,String body){TextView t=text(h+"\n"+body,13,Color.WHITE,true);t.setBackgroundColor(panel);t.setPadding(dp(12),dp(10),dp(12),dp(10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(7);root.addView(t,lp);}
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private void requestNeededPermissions(){
        ArrayList<String> p=new ArrayList<>();
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES)!=PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.NEARBY_WIFI_DEVICES);
        // Android WiFi scan results may be location-sensitive; request location permission too.
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if(!p.isEmpty()) requestPermissions(p.toArray(new String[0]),REQ);
        else status.setText("Required WiFi permissions are already granted. You can scan nearby networks.");
    }
    private void updateConnection(){
        if(wifi==null){details.setText("WiFi service unavailable.");return;}
        WifiInfo info=wifi.getConnectionInfo();
        if(info==null){details.setText("WiFi connection details are unavailable.");return;}
        String ssid=info.getSSID();int rssi=info.getRssi();int freq=info.getFrequency();
        details.setText("Network: "+ssid+"\nSignal: "+rssi+" dBm\nFrequency: "+freq+" MHz\nLink speed: "+info.getLinkSpeed()+" Mbps\nBand: "+(freq>=4900?"5 GHz":freq>=2400?"2.4 GHz":"Unknown"));
    }
    private void startScan(){
        if(wifi==null){status.setText("WiFi service unavailable.");return;}
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES)!=PackageManager.PERMISSION_GRANTED){requestNeededPermissions();status.setText("Allow Nearby WiFi devices permission, then tap Scan again.");return;}
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestNeededPermissions();status.setText("Allow location permission for WiFi scan, then tap Scan again.");return;}
        status.setText("Scanning… Android may limit scan frequency to save battery.");
        boolean started=wifi.startScan();
        if(!started){status.setText("Scan request was limited or unavailable. Showing last available results.");showNetworks();}
    }
    private void showNetworks(){
        networkList.removeAllViews();
        try{
            List<ScanResult> results=wifi.getScanResults();
            if(results==null||results.isEmpty()){networkList.addView(text("No scan results. Turn on WiFi and location services, grant permission, then retry.",12,0xff9db0ca,false));return;}
            Collections.sort(results,(a,b)->Integer.compare(b.level,a.level));
            int count=0;
            for(ScanResult r:results){if(count++>=30)break;int f=r.frequency;String band=f>=4900?"5 GHz":f>=2400?"2.4 GHz":"Other";int ch=frequencyToChannel(f);
                TextView t=text((r.SSID==null||r.SSID.isEmpty()?"Hidden network":r.SSID)+"\n"+r.level+" dBm  •  Channel "+(ch>0?ch:"?")+"  •  "+band,13,Color.WHITE,true);
                t.setBackgroundColor(panel);t.setPadding(dp(12),dp(9),dp(12),dp(9));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(5);networkList.addView(t,lp);
            }
            status.setText("Found "+results.size()+" network(s). Android scan throttling may return cached results.");
        }catch(SecurityException e){status.setText("Permission needed to read scan results.");}
    }
    private int frequencyToChannel(int f){if(f==2484)return 14;if(f>=2412&&f<=2472)return (f-2407)/5;if(f>=5000&&f<=5900)return (f-5000)/5;return -1;}
    private void runSpeedTest(){
        speedButton.setEnabled(false);status.setText("Testing connection…");speedDown.setText("…");speedUp.setText("…");ping.setText("…");
        new Thread(()->{try{
            long t=System.nanoTime();HttpURLConnection c=(HttpURLConnection)new URL("https://www.cloudflare.com/cdn-cgi/trace?x="+System.nanoTime()).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(10000);c.getInputStream().close();double p=(System.nanoTime()-t)/1e6;
            double d=download(3_000_000);double u=upload(500_000);
            runOnUiThread(()->{ping.setText(String.format(Locale.US,"%.0f",p));speedDown.setText(String.format(Locale.US,"%.1f",d));speedUp.setText(String.format(Locale.US,"%.1f",u));status.setText("Test complete. Results are estimates.");speedButton.setEnabled(true);});
        }catch(Exception e){runOnUiThread(()->{status.setText("Speed test failed: "+e.getMessage());speedDown.setText("—");speedUp.setText("—");ping.setText("—");speedButton.setEnabled(true);});}}).start();
    }
    private double download(int bytes)throws Exception{long start=System.nanoTime();HttpURLConnection c=(HttpURLConnection)new URL("https://speed.cloudflare.com/__down?bytes="+bytes+"&x="+System.nanoTime()).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(20000);InputStream in=c.getInputStream();byte[] buf=new byte[32768];int n,total=0;while((n=in.read(buf))!=-1)total+=n;in.close();return total*8.0/((System.nanoTime()-start)/1e9)/1e6;}
    private double upload(int bytes)throws Exception{byte[] data=new byte[bytes];new Random().nextBytes(data);long start=System.nanoTime();HttpURLConnection c=(HttpURLConnection)new URL("https://speed.cloudflare.com/__up?x="+System.nanoTime()).openConnection();c.setRequestMethod("POST");c.setDoOutput(true);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setFixedLengthStreamingMode(bytes);c.setRequestProperty("Content-Type","application/octet-stream");OutputStream out=c.getOutputStream();out.write(data);out.close();int code=c.getResponseCode();if(code<200||code>=300)throw new IOException("Upload server returned "+code);return bytes*8.0/((System.nanoTime()-start)/1e9)/1e6;}
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==REQ){
            boolean all=true;
            for(int result:grantResults) if(result!=PackageManager.PERMISSION_GRANTED) all=false;
            status.setText(all?"Permissions granted. Tap Scan Nearby Networks.":"Some permissions were denied. Nearby WiFi scan may not work; grant permissions in Android Settings.");
        }
    }
    @Override protected void onDestroy(){super.onDestroy();if(scanReceiver!=null)try{unregisterReceiver(scanReceiver);}catch(Exception ignored){}}
}
