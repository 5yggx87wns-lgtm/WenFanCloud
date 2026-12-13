package wfcloud.app;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainActivity extends Activity {
    private Prefs pf;
    private EditText etIp, etPort, etDev;
    private TextView tvLog, tvStatus;
    private Switch swAuto;
    private CheckBox cbWifi;
    private Handler ui = new Handler(Looper.getMainLooper());
    private long logVer = -1;

    private final int REQ_FILE = 11, REQ_TREE = 12, REQ_PERM = 21;

    private Runnable refresh = new Runnable() {
        @Override
        public void run() {
            if (Logs.version != logVer) {
                logVer = Logs.version;
                tvLog.setText(Logs.text());
            }
            long t = pf.lastSync();
            tvStatus.setText((SyncService.RUNNING ? "● 自动备份运行中" : "○ 自动备份已停止")
                    + "   累计 " + pf.uploadedCount() + " 个文件"
                    + (t > 0 ? "\n上次同步 " + new SimpleDateFormat("MM-dd HH:mm").format(new Date(t)) : ""));
            ui.postDelayed(this, 1200);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pf = new Prefs(this);
        setContentView(buildUi());
        askPermissions();
        if (pf.auto() && !pf.ip().isEmpty()) SyncService.start(this);
        ui.post(refresh);
        ui.postDelayed(new Runnable() {
            @Override
            public void run() { autoConnect(); }
        }, 600);
    }

    private void autoConnect() {
        if (!pf.autoDiscover()) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (!pf.ip().isEmpty() && Net.ping(pf.ip(), pf.port())) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() { Logs.add("已连接 " + pf.base()); }
                    });
                    return;
                }
                Logs.add("正在自动搜索服务器…");
                final String[] r = Net.discover();
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (r == null) {
                            Logs.add("没发现服务器，确认电脑端已启动且在同一 WiFi");
                            return;
                        }
                        etIp.setText(r[0]);
                        etPort.setText(r[1]);
                        try { pf.port(Integer.parseInt(r[1])); } catch (Exception ignored) {}
                        pf.ip(r[0]);
                        Logs.add("自动连接 " + r[0] + ":" + r[1]);
                    }
                });
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(refresh);
        super.onDestroy();
    }

    private View buildUi() {
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(Color.parseColor("#0E1218"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        root.setPadding(pad, dp(24), pad, dp(28));
        sc.addView(root);

        TextView title = new TextView(this);
        title.setText("文凡云");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setTypeface(null, 1);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("家庭云 · 局域网自动备份相册与文件");
        sub.setTextColor(Color.parseColor("#8B98A9"));
        sub.setTextSize(12.5f);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        LinearLayout card = card();
        card.addView(label("服务器 IP"));
        etIp = input(pf.ip(), "例如 192.168.31.219", InputType.TYPE_CLASS_TEXT);
        card.addView(etIp);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout portBox = new LinearLayout(this);
        portBox.setOrientation(LinearLayout.VERTICAL);
        portBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        portBox.addView(label("端口"));
        etPort = input(String.valueOf(pf.port()), "8787", InputType.TYPE_CLASS_NUMBER);
        portBox.addView(etPort);
        LinearLayout devBox = new LinearLayout(this);
        devBox.setOrientation(LinearLayout.VERTICAL);
        devBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f));
        devBox.setPadding(dp(12), 0, 0, 0);
        devBox.addView(label("设备名"));
        etDev = input(pf.dev(), "phone", InputType.TYPE_CLASS_TEXT);
        devBox.addView(etDev);
        row.addView(portBox);
        row.addView(devBox);
        card.addView(row);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setPadding(0, dp(12), 0, 0);
        Button find = btn("自动发现");
        find.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Logs.add("正在局域网搜索服务器…");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final String[] r = Net.discover();
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                if (r == null) {
                                    Logs.add("没找到服务器，请确认电脑端已启动且在同一 WiFi");
                                } else {
                                    etIp.setText(r[0]);
                                    etPort.setText(r[1]);
                                    pf.ip(r[0]);
                                    pf.port(Integer.parseInt(r[1]));
                                    Logs.add("已发现服务器 " + r[0] + ":" + r[1]);
                                }
                            }
                        });
                    }
                }).start();
            }
        });
        Button test = btn("测试连接");
        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final boolean ok = Net.ping(pf.ip(), pf.port());
                        ui.post(new Runnable() {
                            @Override
                            public void run() { Logs.add(ok ? "连接成功 " + pf.base() : "连接失败，检查 IP 与电脑防火墙"); }
                        });
                    }
                }).start();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        find.setLayoutParams(lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp2.leftMargin = dp(10);
        test.setLayoutParams(lp2);
        btns.addView(find);
        btns.addView(test);
        card.addView(btns);
        root.addView(card);

        LinearLayout card2 = card();
        swAuto = new Switch(this);
        swAuto.setText("自动备份相册（新增照片自动上传）");
        swAuto.setTextColor(Color.parseColor("#E6EDF3"));
        swAuto.setTextSize(14);
        swAuto.setChecked(pf.auto());
        swAuto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean on) {
                pf.auto(on);
                if (on) {
                    save();
                    if (pf.ip().isEmpty()) {
                        Logs.add("请先填写服务器 IP");
                        return;
                    }
                    SyncService.start(MainActivity.this);
                } else {
                    stopService(new Intent(MainActivity.this, SyncService.class));
                }
            }
        });
        card2.addView(swAuto);
        cbWifi = new CheckBox(this);
        cbWifi.setText("仅 WiFi 下同步");
        cbWifi.setTextColor(Color.parseColor("#A9B6C7"));
        cbWifi.setTextSize(13.5f);
        cbWifi.setChecked(pf.wifiOnly());
        cbWifi.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean on) { pf.wifiOnly(on); }
        });
        card2.addView(cbWifi);
        CheckBox cbAuto = new CheckBox(this);
        cbAuto.setText("启动时自动连接服务器（不用手填 IP）");
        cbAuto.setTextColor(Color.parseColor("#A9B6C7"));
        cbAuto.setTextSize(13.5f);
        cbAuto.setChecked(pf.autoDiscover());
        cbAuto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean on) { pf.autoDiscover(on); }
        });
        card2.addView(cbAuto);

        LinearLayout btns2 = new LinearLayout(this);
        btns2.setOrientation(LinearLayout.HORIZONTAL);
        btns2.setPadding(0, dp(12), 0, 0);
        Button sync = btn("立即同步");
        sync.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                if (pf.ip().isEmpty()) { Logs.add("请先填写服务器 IP"); return; }
                SyncService.scanNow(MainActivity.this);
                Logs.add("已触发同步…");
            }
        });
        Button upFile = btn("上传文件");
        upFile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { pickFiles(); }
        });
        Button upDir = btn("上传文件夹");
        upDir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { pickFolder(); }
        });
        for (Button x : new Button[]{sync, upFile, upDir}) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (x != sync) p.leftMargin = dp(10);
            x.setLayoutParams(p);
            btns2.addView(x);
        }
        card2.addView(btns2);
        root.addView(card2);

        tvStatus = new TextView(this);
        tvStatus.setTextColor(Color.parseColor("#7FD6A1"));
        tvStatus.setTextSize(12.5f);
        tvStatus.setPadding(dp(2), dp(6), 0, dp(10));
        root.addView(tvStatus);

        TextView logTitle = new TextView(this);
        logTitle.setText("运行日志");
        logTitle.setTextColor(Color.parseColor("#8B98A9"));
        logTitle.setTextSize(12);
        root.addView(logTitle);

        tvLog = new TextView(this);
        tvLog.setTextColor(Color.parseColor("#9FE0B0"));
        tvLog.setTextSize(11.5f);
        tvLog.setTypeface(android.graphics.Typeface.MONOSPACE);
        tvLog.setText(Logs.text());
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#0B0F14"));
        g.setCornerRadius(dp(12));
        g.setStroke(1, Color.parseColor("#232D3A"));
        tvLog.setBackground(g);
        tvLog.setPadding(dp(12), dp(10), dp(12), dp(10));
        tvLog.setTextIsSelectable(true);
        root.addView(tvLog, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260)));
        return sc;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#161D26"));
        g.setCornerRadius(dp(14));
        g.setStroke(1, Color.parseColor("#232D3A"));
        l.setBackground(g);
        l.setPadding(dp(16), dp(14), dp(16), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = dp(14);
        l.setLayoutParams(p);
        return l;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.parseColor("#8B98A9"));
        t.setTextSize(11.5f);
        t.setPadding(0, dp(6), 0, dp(4));
        return t;
    }

    private EditText input(String value, String hint, int type) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setHint(hint);
        e.setHintTextColor(Color.parseColor("#4E5B6B"));
        e.setTextColor(Color.parseColor("#E6EDF3"));
        e.setTextSize(14.5f);
        e.setInputType(type);
        e.setSingleLine(true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#0B0F14"));
        g.setCornerRadius(dp(10));
        g.setStroke(1, Color.parseColor("#232D3A"));
        e.setBackground(g);
        e.setPadding(dp(12), dp(8), dp(12), dp(8));
        return e;
    }

    private Button btn(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(13.5f);
        b.setTextColor(Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#2F7BFF"));
        g.setCornerRadius(dp(10));
        b.setBackground(g);
        b.setPadding(0, dp(8), 0, dp(8));
        return b;
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void save() {
        pf.ip(etIp.getText().toString().trim());
        try { pf.port(Integer.parseInt(etPort.getText().toString().trim())); } catch (Exception ignored) {}
        pf.dev(etDev.getText().toString().trim());
    }

    private void askPermissions() {
        List<String> need = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33) {
            need.add("android.permission.READ_MEDIA_IMAGES");
            need.add("android.permission.READ_MEDIA_VIDEO");
            need.add("android.permission.POST_NOTIFICATIONS");
        } else {
            need.add("android.permission.READ_EXTERNAL_STORAGE");
        }
        List<String> ask = new ArrayList<>();
        for (String p : need) if (checkSelfPermission(p) != 0) ask.add(p);
        if (!ask.isEmpty()) requestPermissions(ask.toArray(new String[0]), REQ_PERM);
    }

    private void pickFiles() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(i, REQ_FILE);
    }

    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(i, REQ_TREE);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        save();
        if (pf.ip().isEmpty()) { Logs.add("请先填写服务器 IP"); return; }
        if (req == REQ_FILE) {
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int k = 0; k < data.getClipData().getItemCount(); k++) uris.add(data.getClipData().getItemAt(k).getUri());
            } else if (data.getData() != null) {
                uris.add(data.getData());
            }
            for (final Uri u : uris) uploadUri(u);
        } else if (req == REQ_TREE) {
            final Uri tree = data.getData();
            Logs.add("开始上传文件夹…");
            new Thread(new Runnable() {
                @Override
                public void run() { walkTree(tree, DocumentsContract.getTreeDocumentId(tree), ""); }
            }).start();
        }
    }

    private void uploadUri(final Uri u) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String name = u.getLastPathSegment();
                long size = 0;
                try {
                    Cursor c = getContentResolver().query(u, null, null, null, null);
                    if (c != null) {
                        if (c.moveToFirst()) {
                            int i = c.getColumnIndex("_display_name");
                            if (i >= 0) name = c.getString(i);
                            int j = c.getColumnIndex("_size");
                            if (j >= 0) size = c.getLong(j);
                        }
                        c.close();
                    }
                    if (name == null) name = "file_" + System.currentTimeMillis();
                    InputStream in = getContentResolver().openInputStream(u);
                    if (in == null) { Logs.add("无法读取文件"); return; }
                    int code = Net.upload(pf.base(), pf.dev(), "file", name, System.currentTimeMillis(), in, size);
                    in.close();
                    if (code == 200 || code == 201) {
                        pf.addUploaded(1);
                        Logs.add("↑ " + name + " 完成");
                    } else {
                        Logs.add("上传失败(" + code + ") " + name);
                    }
                } catch (Exception e) {
                    Logs.add("上传出错 " + name + ": " + e.getMessage());
                }
            }
        }).start();
    }

    private void walkTree(Uri tree, String parentId, String prefix) {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId);
        Cursor c = null;
        try {
            c = getContentResolver().query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE}, null, null, null);
            if (c == null) return;
            while (c.moveToNext()) {
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                long size = c.getLong(3);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    walkTree(tree, id, prefix + name + "/");
                } else {
                    Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    InputStream in = null;
                    try {
                        in = getContentResolver().openInputStream(doc);
                        if (in == null) continue;
                        int code = Net.upload(pf.base(), pf.dev(), "file", prefix + name, System.currentTimeMillis(), in, size);
                        if (code == 200 || code == 201) {
                            pf.addUploaded(1);
                            Logs.add("↑ " + prefix + name);
                        } else {
                            Logs.add("失败(" + code + ") " + name);
                        }
                    } catch (Exception e) {
                        Logs.add("出错 " + name + ": " + e.getMessage());
                    } finally {
                        if (in != null) try { in.close(); } catch (Exception ignored) {}
                    }
                }
            }
        } catch (Exception e) {
            Logs.add("遍历目录失败 " + e.getMessage());
        } finally {
            if (c != null) c.close();
        }
    }
}