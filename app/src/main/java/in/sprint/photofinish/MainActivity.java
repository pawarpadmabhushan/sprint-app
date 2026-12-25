package in.sprint.photofinish;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONObject;
import java.io.OutputStream;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final int PORT = 47555;
    private WebView web;
    private DatagramSocket socket;
    private WifiManager.MulticastLock lock;
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private final Set<InetAddress> peers = ConcurrentHashMap.newKeySet();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        lock = ((WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).createMulticastLock("sprint");
        lock.acquire();
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                runOnUiThread(() -> r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE}));
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        startNetwork();
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    }

    private void startNetwork() {
        try {
            socket = new DatagramSocket(null);
            socket.setReuseAddress(true);
            socket.setBroadcast(true);
            socket.bind(new InetSocketAddress(PORT));
        } catch (Exception e) { return; }
        new Thread(() -> {
            byte[] buf = new byte[8192];
            while (!socket.isClosed()) {
                try {
                    DatagramPacket p = new DatagramPacket(buf, buf.length);
                    socket.receive(p);
                    peers.add(p.getAddress());
                    String text = new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8);
                    runOnUiThread(() -> web.evaluateJavascript(
                            "window.__rx&&__rx(" + JSONObject.quote(text) + ")", null));
                } catch (Exception ignored) { }
            }
        }).start();
    }

    class Bridge {
        @JavascriptInterface public void send(String text) {
            sender.execute(() -> {
                byte[] d = text.getBytes(StandardCharsets.UTF_8);
                Set<InetAddress> to = new HashSet<>(peers);
                try {
                    to.add(InetAddress.getByName("255.255.255.255"));
                    for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
                        for (InterfaceAddress a : n.getInterfaceAddresses())
                            if (a.getBroadcast() != null) to.add(a.getBroadcast());
                } catch (Exception ignored) { }
                for (InetAddress a : to) {
                    try { socket.send(new DatagramPacket(d, d.length, a, PORT)); }
                    catch (Exception ignored) { }
                }
            });
        }

        @JavascriptInterface public boolean savePng(String base64) {
            if (Build.VERSION.SDK_INT < 29) return false;
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, "photo-finish-" + System.currentTimeMillis() + ".png");
                v.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/PhotoFinish");
                Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                try (OutputStream o = getContentResolver().openOutputStream(u)) {
                    o.write(Base64.decode(base64, Base64.DEFAULT));
                }
                return true;
            } catch (Exception e) { return false; }
        }
    }

    @Override protected void onDestroy() {
        if (socket != null) socket.close();
        if (lock.isHeld()) lock.release();
        sender.shutdown();
        web.destroy();
        super.onDestroy();
    }
}
