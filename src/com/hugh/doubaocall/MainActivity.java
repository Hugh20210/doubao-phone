package com.hugh.doubaocall;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 点击桌面图标后直接调用豆包官方「语音通话」入口。
 * Intent 构造参数与豆包官方 RealtimeCallTileService（快捷通话磁贴）保持一致。
 */
public class MainActivity extends Activity {
    private static final String DOUBAO_PACKAGE = "com.larus.nova";
    private static final String DOUBAO_CALL_URI =
            "sslocal://flow/realtime_chat"
            + "?is_from_outer=true"
            + "&bot_id=7234781073513644036"
            + "&open_method=shortcuts"
            + "&sec_scene=shortcuts_call"
            + "&enter_method=shortcuts";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!launchDoubaoCall()) {
            showFallbackUi();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!launchDoubaoCall()) {
            showFallbackUi();
        }
    }

    private boolean launchDoubaoCall() {
        try {
            PackageManager pm = getPackageManager();
            // 与豆包官方磁贴一致：先取豆包默认桌面启动 Intent（携带真实 Launcher 组件），再改写 action/data/flags
            Intent intent = pm.getLaunchIntentForPackage(DOUBAO_PACKAGE);
            if (intent == null) {
                return false;
            }
            intent.setAction(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(DOUBAO_CALL_URI));
            intent.setFlags(0x10008000); // FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private void showFallbackUi() {
        // 仅在跳转失败（例如未安装豆包）时显示可见界面
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.rgb(245, 248, 250)));
        getWindow().setStatusBarColor(Color.rgb(245, 248, 250));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(32), dp(32), dp(32), dp(32));
        root.setBackgroundColor(Color.rgb(245, 248, 250));

        TextView badge = new TextView(this);
        badge.setText("☎");
        badge.setTextSize(42);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(Color.WHITE);
        badge.setBackground(rounded(Color.rgb(24, 169, 153), 28));
        root.addView(badge, new LinearLayout.LayoutParams(dp(96), dp(96)));

        TextView title = new TextView(this);
        title.setText("未能直接发起豆包通话");
        title.setTextSize(21);
        title.setTextColor(Color.rgb(25, 38, 48));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(24), 0, dp(10));
        root.addView(title);

        TextView tip = new TextView(this);
        tip.setText("请确认魅族 20 已安装并登录「豆包」（包名 com.larus.nova），并已授予麦克风权限。豆包版本过旧时可能只打开首页。");
        tip.setTextSize(15);
        tip.setTextColor(Color.rgb(88, 103, 115));
        tip.setGravity(Gravity.CENTER);
        tip.setLineSpacing(0, 1.25f);
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tipLp.setMargins(0, 0, 0, dp(28));
        root.addView(tip, tipLp);

        Button retry = new Button(this);
        retry.setText("重新拨打");
        retry.setTextSize(16);
        retry.setTextColor(Color.WHITE);
        retry.setBackground(rounded(Color.rgb(24, 169, 153), 14));
        retry.setOnClickListener(v -> {
            if (!launchDoubaoCall()) {
                Toast.makeText(this, "仍未检测到可用的豆包通话入口", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        btnLp.setMargins(0, 0, 0, dp(14));
        root.addView(retry, btnLp);

        Button install = new Button(this);
        install.setText("去应用商店安装 / 更新豆包");
        install.setTextSize(15);
        install.setTextColor(Color.rgb(24, 169, 153));
        install.setBackground(rounded(Color.rgb(224, 244, 241), 14));
        install.setOnClickListener(v -> openMarket());
        root.addView(install, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        setContentView(root);
    }

    private void openMarket() {
        try {
            Intent market = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=" + DOUBAO_PACKAGE));
            startActivity(market);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.doubao.com/download")));
            } catch (Exception ignored) {
                Toast.makeText(this, "请在应用商店搜索安装「豆包」", Toast.LENGTH_LONG).show();
            }
        }
    }
}
