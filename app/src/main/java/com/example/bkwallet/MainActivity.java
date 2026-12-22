package com.example.bkwallet;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {

    private static final String CREATOR_NAME = "باران کازم محمد";

    private static final int BG = Color.rgb(11, 13, 18);
    private static final int SURFACE = Color.rgb(18, 21, 29);
    private static final int SURFACE2 = Color.rgb(27, 31, 42);
    private static final int GOLD = Color.rgb(232, 185, 84);
    private static final int WHITE = Color.WHITE;
    private static final int MUTED = Color.rgb(156, 163, 175);
    private static final int GREEN = Color.rgb(52, 211, 153);
    private static final int RED = Color.rgb(248, 113, 113);

    private static final String[] COMPANIES = {"LEZZO", "TALABAT", "ZUU", "WADE", "TOTORES"};

    private LinearLayout root, content, nav;
    private ScrollView scroll;
    private DB db;
    private SharedPreferences prefs;

    private String page = "home", lang = "ku", txFilter = "all", txQuery = "";
    private String activeCompany = "LEZZO", activeDriverId = "", activeAccountKey = "";
    private Uri pickedReceipt = null;
    private TextView receiptStatusView = null;
    private final ArrayList<ValueAnimator> animators = new ArrayList<>();

    private static final int PICK_RECEIPT = 501;
    private static final int CREATE_PDF = 502;
    private static final int EXPORT_DB = 503;
    private static final int IMPORT_DB = 504;
    private static final int EXPORT_TXT = 505;

    private int companyColor(String company) {
        if ("LEZZO".equals(company)) return Color.rgb(225, 29, 72);
        if ("TALABAT".equals(company)) return Color.rgb(249, 115, 22);
        if ("ZUU".equals(company)) return Color.rgb(56, 189, 248);
        if ("WADE".equals(company)) return Color.rgb(96, 165, 250);
        if ("TOTORES".equals(company)) return Color.rgb(148, 163, 184);
        return GOLD;
    }

    private int companyAccent(String company) {
        if ("ZUU".equals(company)) return Color.rgb(250, 204, 21);
        return companyColor(company);
    }

    private String companyEmoji(String company) {
        if ("LEZZO".equals(company)) return "🔴";
        if ("TALABAT".equals(company)) return "🟠";
        if ("ZUU".equals(company)) return "🔵";
        if ("WADE".equals(company)) return "🩵";
        if ("TOTORES".equals(company)) return "⚪";
        return "🟡";
    }

    private String tr(String key) {
        String[][] words = {
            {"home","سەرەکی","Home","الرئيسية"},
            {"transactions","مامەڵەکان","Transactions","المعاملات"},
            {"shifts","شەفت","Shifts","الورديات"},
            {"debts","قەرز","Debts","الديون"},
            {"reports","ڕاپۆرت","Reports","التقارير"},
            {"settings","ڕێکخستن","Settings","الإعدادات"},
            {"welcome","بەخێربێیت، سایەق","Welcome, Driver","أهلاً أيها السائق"},
            {"balance","باڵانسی گشتی","Net balance","الرصيد الصافي"},
            {"income","داهات","Income","الدخل"},
            {"expense","خەرجی","Expense","المصروفات"},
            {"allFilter","هەموو","All","الكل"},
            {"addIncome","➕ زیادکردنی داهات","➕ Add income","➕ إضافة دخل"},
            {"addExpense","➖ زیادکردنی خەرجی","➖ Add expense","➖ إضافة مصروف"},
            {"recent","دوایین مامەڵەکان","Recent transactions","أحدث المعاملات"},
            {"all","هەمووی ببینە","View all","عرض الكل"},
            {"empty","هێشتا تۆمارێک نییە","No records yet","لا توجد سجلات"},
            {"name","ناوی مامەڵە","Transaction name","اسم المعاملة"},
            {"amount","بڕی پارە بە دینار","Amount in IQD","المبلغ بالدينار"},
            {"save","پاشەکەوتکردن","Save","حفظ"},
            {"cancel","داخستن","Cancel","إلغاء"},
            {"fuel","⛽ بەنزین","⛽ Fuel","⛽ وقود"},
            {"food","🍔 خواردن","🍔 Food","🍔 طعام"},
            {"maintenance","🔧 چاککردنەوە","🔧 Maintenance","🔧 صيانة"},
            {"phone","📶 مۆبایل و ئینتەرنێت","📶 Phone & Internet","📶 هاتف وإنترنت"},
            {"delivery","🛵 کرێی دلیڤەری","🛵 Delivery earnings","🛵 أجور التوصيل"},
            {"other","📦 هی تر","📦 Other","📦 أخرى"},
            {"savings","🏦 پاشەکەوت","🏦 Savings","🏦 الادخار"},
            {"goal","ئامانجی پاشەکەوت","Savings goal","هدف الادخار"},
            {"setGoal","🎯 دانانی ئامانج","🎯 Set goal","🎯 تحديد الهدف"},
            {"owed","🟢 لای من قەرزدارە","🟢 Owed to me","🟢 ديون لي"},
            {"owe","🔴 من قەرزدارم","🔴 I owe","🔴 ديون عليّ"},
            {"person","ناوی کەس","Person's name","اسم الشخص"},
            {"note","تێبینی","Note","ملاحظة"},
            {"addDebt","➕ تۆمارکردنی قەرز","➕ Add debt","➕ إضافة دين"},
            {"payDebt","💸 دانەوەی بەشێک","💸 Pay part","💸 سداد جزء"},
            {"debtCalc","🧮 حیساباتی ماوەی دانەوە","🧮 Payoff calculator","🧮 حاسبة السداد"},
            {"dailyPayPlan","پشکی ڕۆژانە بۆ قەرز (IQD)","Daily debt payment (IQD)","القسط اليومي للدين"},
            {"leftAfterDebt","ماوەی ڕۆژانە دوای قەرز","Left daily after debt","المتبقي اليومي بعد الدين"},
            {"daysToClear","ماوەی تەواوبوون","Payoff duration","مدة السداد"},
            {"daily","📅 ئەمڕۆ","📅 Today","📅 اليوم"},
            {"weekly","🗓️ ئەم هەفتەیە","🗓️ This week","🗓️ هذا الأسبوع"},
            {"monthly","📆 ئەم مانگە","📆 This month","📆 هذا الشهر"},
            {"net","قازانجی پاک","Net profit","صافي الربح"},
            {"company","کۆمپانیای گەیاندن","Delivery company","شركة التوصيل"},
            {"driverId","کۆدی سایەق (ID)","Driver ID","معرّف السائق (ID)"},
            {"password","پاسەۆرد","Password","كلمة المرور"},
            {"oldPassword","پاسەۆردی کۆن","Old password","كلمة المرور القديمة"},
            {"newPassword","پاسەۆردی نوێ","New password","كلمة المرور الجديدة"},
            {"changePassword","🔑 گۆڕینی پاسەۆرد","🔑 Change Password","🔑 تغيير كلمة المرور"},
            {"driver","ناوی سایەق","Driver name","اسم السائق"},
            {"phoneNumber","ژمارەی مۆبایل","Phone number","رقم الهاتف"},
            {"profile","👤 زانیاری سایەق","👤 Driver profile","👤 بيانات السائق"},
            {"language","🌐 زمان","🌐 Language","🌐 اللغة"},
            {"chooseLang","زمانی بەرنامە هەڵبژێرە","Choose app language","اختر لغة التطبيق"},
            {"receipt","📎 زیادکردنی وەسڵ","📎 Attach receipt","📎 إرفاق إيصال"},
            {"receiptAttached","✅ وەسڵ لکێنرا","✅ Receipt attached","✅ تم إرفاق الإيصال"},
            {"viewReceipt","🖼️ بینینی وەسڵ","🖼️ View receipt","🖼️ عرض الإيصال"},
            {"htmlPrint","🖨️ چاپکردنی HTML / PDF (کوردی RTL)","🖨️ Print HTML / PDF (RTL)","🖨️ طباعة HTML / PDF"},
            {"pdf","📄 دەرکردنی PDF","📄 Export PDF","📄 تصدير PDF"},
            {"txtReport","📝 دەرکردنی ڕاپۆرتی TXT","📝 Export TXT Report","📝 تصدير تقرير TXT"},
            {"printDaily","🖨️ پرێنت / شەیری ڕۆژانە","🖨️ Print / Share Daily","🖨️ طباعة / مشاركة اليوم"},
            {"backup","💾 باکئەپی داتابەیس","💾 Backup Database","💾 نسخ احتياطي للقاعدة"},
            {"restore","♻️ ڕیستۆری داتابەیس","♻️ Restore Database","♻️ استعادة القاعدة"},
            {"wipeAll","🗑️ سڕینەوەی هەموو داتاکان","🗑️ Wipe All Account Data","🗑️ مسح جميع بيانات الحساب"},
            {"wipeConfirm","هەموو مامەڵە، قەرز، و شەفتەکانی ئەم ئەکاونتە بە یەکجاری دەسڕدرێنەوە. دڵنیایت؟","All transactions, debts, and shifts for this account will be deleted. Continue?","سيتم حذف جميع المعاملات والديون والورديات لهذا الحساب. متابعة؟"},
            {"wiped","🗑️ هەموو داتاکانی ئەکاونت سڕانەوە","🗑️ Account data wiped","🗑️ تم مسح بيانات الحساب"},
            {"restoreConfirm","داتای ئێستا بە باکئەپەکە دەگۆڕدرێت. بەردەوام بم؟","Current data will be replaced by backup. Continue?","سيتم استبدال البيانات الحالية بالنسخة. متابعة؟"},
            {"delete","🗑️ سڕینەوە","🗑️ Delete","🗑️ حذف"},
            {"edit","✏️ دەستکاری","✏️ Edit","✏️ تعديل"},
            {"search","🔍 گەڕان...","🔍 Search...","🔍 بحث..."},
            {"confirm","دڵنیایت؟","Are you sure?","هل أنت متأكد؟"},
            {"no","نەخێر","No","لا"},
            {"yes","بەڵێ","Yes","نعم"},
            {"saved","✅ بە سەرکەوتوویی پاشەکەوت کرا","✅ Saved successfully","✅ تم الحفظ بنجاح"},
            {"restored","♻️ داتابەیس بە سەرکەوتوویی گەڕێندرایەوە","♻️ Database restored","♻️ تمت استعادة القاعدة"},
            {"bad","⚠️ تکایە زانیارییەکان بە دروستی بنووسە","⚠️ Please enter valid details","⚠️ يرجى إدخال بيانات صحيحة"},
            {"authPrompt","ئەکاونتت هەیە یان دروستی دەکەی؟","Do you have an account or create one?","هل لديك حساب أم ستنشئ حساباً؟"},
            {"login","🔐 چوونەژوورەوە","🔐 Sign In","🔐 تسجيل الدخول"},
            {"register","✨ دروستکردنی ئەکاونت","✨ Create Account","✨ إنشاء حساب"},
            {"accountExists","⚠️ ئەم IDیە پێشتر لەم کۆمپانیایە تۆمار کراوە","⚠️ This ID already exists","⚠️ هذا المعرف مسجل مسبقاً"},
            {"invalidAuth","⚠️ ID یان پاسەۆرد هەڵەیە","⚠️ Invalid ID or password","⚠️ المعرف أو كلمة المرور غير صحيحة"},
            {"logout","🚪 چوونەدەرەوە / گۆڕینی ئەکاونت","🚪 Logout / Switch","🚪 تسجيل الخروج / تبديل"},
            {"loggedOut","چوویتە دەرەوە","Signed out","تم تسجيل الخروج"},
            {"txCount","ژمارەی مامەڵەکان","Transactions count","عدد المعاملات"},
            {"tripsToday","🛵 گەشتەکانی ئەمڕۆ","🛵 Trips today","🛵 رحلات اليوم"},
            {"addTrip","➕ گەشتێک (+1)","➕ Add trip (+1)","➕ رحلة (+1)"},
            {"addShift","➕ تۆمارکردنی شەفت","➕ Log Shift","➕ تسجيل وردية"},
            {"ordersCount","ژمارەی ئۆردەر","Orders count","عدد الطلبات"},
            {"fuelLiters","بەنزین (لیتر)","Fuel (Liters)","الوقود (لتر)"},
            {"fuelCost","نرخی بەنزین (IQD)","Fuel cost (IQD)","تكلفة الوقود"},
            {"commission","رێژەی کۆمیسیۆن (%)","Commission (%)","نسبة العمولة (%)"},
            {"afterCommission","دوای کۆمیسیۆن","After commission","بعد العمولة"},
            {"avgPerTrip","تێکڕای هەر گەشتێک","Avg per trip","متوسط الرحلة"},
            {"fuelCalc","⛽ هەژمارکردنی بەنزین","⛽ Fuel Calculator","⛽ حاسبة الوقود"},
            {"km","مەودا (KM)","Distance (KM)","المسافة (كم)"},
            {"pricePerLiter","نرخی لیترێک (IQD)","Price / Liter (IQD)","السعر / لتر"},
            {"kmPerLiter","KM بۆ هەر لیترێک","KM per Liter","كم لكل لتر"},
            {"lastLogin","دوایین چوونەژوورەوە","Last shift login","آخر دخول للوردية"},
            {"debtAlert","⚠️ ئاگاداری قەرز: قەرزی لەسەرە یان لای کەسێکە","⚠️ Debt notice active","⚠️ تنبيه الديون نشط"},
            {"creator","دروستکراوە لەلایەن: باران کازم محمد","Created by: باران کازم محمد","تم الإنشاء بواسطة: باران کازم محمد"}
        };
        int col = lang.equals("ku") ? 1 : (lang.equals("en") ? 2 : 3);
        for (String[] row : words) if (row[0].equals(key)) return row[col];
        return key;
    }

    private int dp(float n) { return (int) (n * getResources().getDisplayMetrics().density + 0.5f); }
    private String money(double n) { return new DecimalFormat("#,##0.##").format(n) + " IQD"; }
    private String today() { return new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date()); }
    private String nowStamp() { return new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(new Date()); }
    private String month() { return new SimpleDateFormat("yyyy/MM", Locale.US).format(new Date()); }
    private boolean rtl() { return !lang.equals("en"); }

    private void addLogoIfPresent(LinearLayout parent, int sizeDp) {
        int resId = getResources().getIdentifier("bk_logo", "drawable", getPackageName());
        if (resId == 0) return;
        ImageView iv = new ImageView(this);
        iv.setImageResource(resId);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.setMargins(0, 0, dp(8), 0);
        parent.addView(iv, lp);
    }

    private GradientDrawable shape(int color, int radius, int strokeColor, int strokeWidth) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeWidth > 0) d.setStroke(dp(strokeWidth), strokeColor);
        return d;
    }

    private GradientDrawable companyHeroGradient(String company) {
        int c = companyColor(company);
        int c2 = companyAccent(company);
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{
                Color.argb(115, Color.red(c), Color.green(c), Color.blue(c)),
                Color.rgb(24, 28, 38),
                Color.rgb(14, 17, 24)
            }
        );
        d.setCornerRadius(dp(24));
        d.setStroke(dp(2), c2);
        return d;
    }

    private TextView txt(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(3), dp(3), dp(3), dp(3));
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private View movingBanner(String text, int size, int color) {
        clearAnimators();
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        TextView tv = new TextView(this);
        tv.setText(text + "     •     " + text + "     •     " + text);
        tv.setTextSize(size);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tv.setSingleLine(true);
        hsv.addView(tv);

        hsv.post(() -> {
            int maxScroll = Math.max(1, tv.getWidth() - hsv.getWidth());
            ValueAnimator va = ValueAnimator.ofInt(0, maxScroll);
            va.setDuration(7500);
            va.setRepeatCount(ValueAnimator.INFINITE);
            va.setRepeatMode(ValueAnimator.RESTART);
            va.setInterpolator(new LinearInterpolator());
            va.addUpdateListener(a -> hsv.scrollTo((Integer) a.getAnimatedValue(), 0));
            va.start();
            animators.add(va);
        });
        return hsv;
    }

    private void clearAnimators() {
        for (ValueAnimator va : animators) va.cancel();
        animators.clear();
    }

    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout horizontal() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void gap(LinearLayout l, int h) { l.addView(new View(this), new LinearLayout.LayoutParams(1, dp(h))); }

    private void card(LinearLayout parent, View child) {
        child.setPadding(dp(15), dp(13), dp(15), dp(13));
        int c = companyColor(activeCompany);
        child.setBackground(shape(SURFACE, 20, Color.argb(110, Color.red(c), Color.green(c), Color.blue(c)), 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        parent.addView(child, p);
    }

    private Button button(String s, int color) {
        Button b = new Button(this);
        b.setText(s);
        boolean lightBg = color == GOLD || color == Color.rgb(56, 189, 248) || color == Color.rgb(250, 204, 21);
        b.setTextColor(lightBg ? Color.BLACK : WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setMinHeight(dp(46));
        b.setBackground(shape(color, 15, 0, 0));
        return b;
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setTextColor(WHITE);
        e.setHintTextColor(MUTED);
        e.setInputType(type);
        e.setPadding(dp(13), dp(11), dp(13), dp(11));
        e.setBackground(shape(SURFACE2, 14, companyColor(activeCompany), 1));
        return e;
    }

    @Override
    public void onCreate(Bundle b) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(b);
        if (getActionBar() != null) getActionBar().hide();

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(SURFACE);

        prefs = getSharedPreferences("bk_driver_prefs", MODE_PRIVATE);
        db = new DB(this);

        boolean langChosen = prefs.getBoolean("lang_chosen", false);
        lang = prefs.getString("language", "ku");

        activeCompany = prefs.getString("session_company", "LEZZO");
        activeDriverId = prefs.getString("session_driver_id", "");
        activeAccountKey = prefs.getString("session_account_key", "");

        if (!langChosen) showLanguagePicker();
        else if (activeAccountKey.isEmpty() || activeDriverId.isEmpty()) showAuthScreen(true);
        else build();
    }

    @Override
    protected void onDestroy() {
        clearAnimators();
        super.onDestroy();
        if (db != null) db.close();
    }

    private String makeAccountKey(String company, String driverId) {
        return company.trim().toUpperCase(Locale.US) + ":" + driverId.trim().toUpperCase(Locale.US);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private void showLanguagePicker() {
        LinearLayout box = vertical();
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(24), dp(30), dp(24), dp(30));
        box.setBackgroundColor(BG);

        LinearLayout top = horizontal();
        top.setGravity(Gravity.CENTER);
        addLogoIfPresent(top, 44);
        top.addView(movingBanner("⚡ BK WALLET  •  " + CREATOR_NAME, 21, GOLD));
        box.addView(top); gap(box, 18);

        TextView title = txt(tr("chooseLang"), 16, WHITE, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title); gap(box, 18);

        Button ku = button("🇮🇶 کوردی (سۆرانی)", GOLD);
        Button en = button("🇬🇧 English", SURFACE2);
        Button ar = button("🇸🇦 العربية", SURFACE2);
        box.addView(ku, new LinearLayout.LayoutParams(-1, dp(52))); gap(box, 10);
        box.addView(en, new LinearLayout.LayoutParams(-1, dp(52))); gap(box, 10);
        box.addView(ar, new LinearLayout.LayoutParams(-1, dp(52)));
        setContentView(box);

        View.OnClickListener pick = v -> {
            lang = (v == ku) ? "ku" : (v == en ? "en" : "ar");
            prefs.edit().putString("language", lang).putBoolean("lang_chosen", true).apply();
            if (activeAccountKey.isEmpty() || activeDriverId.isEmpty()) showAuthScreen(true);
            else build();
        };
        ku.setOnClickListener(pick); en.setOnClickListener(pick); ar.setOnClickListener(pick);
    }

    private void showAuthScreen(boolean defaultRegisterMode) {
        final boolean[] isRegister = {defaultRegisterMode};
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setLayoutDirection(rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        LinearLayout box = vertical();
        box.setPadding(dp(20), dp(22), dp(20), dp(30));
        sv.addView(box);

        LinearLayout langRow = horizontal();
        langRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        Button bKu = button("کوردی", lang.equals("ku") ? GOLD : SURFACE2);
        Button bEn = button("English", lang.equals("en") ? GOLD : SURFACE2);
        Button bAr = button("العربية", lang.equals("ar") ? GOLD : SURFACE2);
        langRow.addView(bKu, new LinearLayout.LayoutParams(0, dp(38), 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(38), 1); lp.setMargins(dp(5), 0, dp(5), 0);
        langRow.addView(bEn, lp);
        langRow.addView(bAr, new LinearLayout.LayoutParams(0, dp(38), 1));
        box.addView(langRow); gap(box, 12);

        LinearLayout bannerRow = horizontal();
        addLogoIfPresent(bannerRow, 36);
        bannerRow.addView(movingBanner("⚡ BK WALLET  •  " + CREATOR_NAME, 21, GOLD));
        box.addView(bannerRow); gap(box, 6);

        TextView prompt = txt(tr("authPrompt"), 14, WHITE, true);
        prompt.setGravity(Gravity.CENTER);
        box.addView(prompt); gap(box, 12);

        LinearLayout modeRow = horizontal();
        Button tabReg = button(tr("register"), isRegister[0] ? companyColor(activeCompany) : SURFACE2);
        Button tabLogin = button(tr("login"), !isRegister[0] ? companyColor(activeCompany) : SURFACE2);
        modeRow.addView(tabReg, new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, dp(44), 1); mp.setMargins(dp(6), 0, 0, 0);
        modeRow.addView(tabLogin, mp);
        box.addView(modeRow); gap(box, 12);

        LinearLayout form = vertical();
        form.setPadding(dp(16), dp(16), dp(16), dp(16));
        form.setBackground(companyHeroGradient(activeCompany));

        form.addView(txt("🏢 " + tr("company"), 13, WHITE, true));
        String[] labels = new String[COMPANIES.length];
        for (int i = 0; i < COMPANIES.length; i++) labels[i] = companyEmoji(COMPANIES[i]) + " " + COMPANIES[i];
        Spinner companySpinner = new Spinner(this);
        companySpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        int cIdx = 0;
        for (int i = 0; i < COMPANIES.length; i++) if (COMPANIES[i].equals(activeCompany)) cIdx = i;
        companySpinner.setSelection(cIdx);
        form.addView(companySpinner); gap(form, 10);

        EditText driverIdInput = field("🪪 " + tr("driverId"), android.text.InputType.TYPE_CLASS_TEXT);
        form.addView(driverIdInput); gap(form, 10);

        EditText passwordInput = field("🔑 " + tr("password"), android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(passwordInput); gap(form, 14);

        Button submitBtn = button(isRegister[0] ? tr("register") : tr("login"), companyColor(activeCompany));
        form.addView(submitBtn);
        box.addView(form);

        gap(box, 14);
        TextView credit = txt(tr("creator"), 11, MUTED, true);
        credit.setGravity(Gravity.CENTER);
        box.addView(credit);
        setContentView(sv);

        View.OnClickListener langSwitch = v -> {
            lang = (v == bKu) ? "ku" : (v == bEn ? "en" : "ar");
            prefs.edit().putString("language", lang).putBoolean("lang_chosen", true).apply();
            showAuthScreen(isRegister[0]);
        };
        bKu.setOnClickListener(langSwitch); bEn.setOnClickListener(langSwitch); bAr.setOnClickListener(langSwitch);

        companySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                activeCompany = COMPANIES[position];
                form.setBackground(companyHeroGradient(activeCompany));
                submitBtn.setBackground(shape(companyColor(activeCompany), 15, 0, 0));
                tabReg.setBackground(shape(isRegister[0] ? companyColor(activeCompany) : SURFACE2, 15, 0, 0));
                tabLogin.setBackground(shape(!isRegister[0] ? companyColor(activeCompany) : SURFACE2, 15, 0, 0));
            }
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        tabReg.setOnClickListener(v -> { isRegister[0] = true; submitBtn.setText(tr("register")); tabReg.setBackground(shape(companyColor(activeCompany), 15, 0, 0)); tabLogin.setBackground(shape(SURFACE2, 15, 0, 0)); });
        tabLogin.setOnClickListener(v -> { isRegister[0] = false; submitBtn.setText(tr("login")); tabLogin.setBackground(shape(companyColor(activeCompany), 15, 0, 0)); tabReg.setBackground(shape(SURFACE2, 15, 0, 0)); });

        submitBtn.setOnClickListener(v -> {
            String company = COMPANIES[companySpinner.getSelectedItemPosition()];
            String driverId = driverIdInput.getText().toString().trim();
            String pass = passwordInput.getText().toString().trim();
            if (driverId.isEmpty() || pass.length() < 4) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); return; }

            String accKey = makeAccountKey(company, driverId);
            String passHash = hash(pass);
            if (isRegister[0]) {
                try (Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM driver_accounts WHERE account_key=?", new String[]{accKey})) {
                    if (c.moveToFirst()) { Toast.makeText(this, tr("accountExists"), Toast.LENGTH_SHORT).show(); return; }
                }
                ContentValues cv = new ContentValues();
                cv.put("account_key", accKey); cv.put("company", company); cv.put("driver_id", driverId); cv.put("password_hash", passHash);
                db.getWritableDatabase().insert("driver_accounts", null, cv);
                openSession(company, driverId, accKey);
            } else {
                try (Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM driver_accounts WHERE account_key=? AND password_hash=?", new String[]{accKey, passHash})) {
                    if (!c.moveToFirst()) { Toast.makeText(this, tr("invalidAuth"), Toast.LENGTH_SHORT).show(); return; }
                }
                openSession(company, driverId, accKey);
            }
        });
    }

    private void openSession(String company, String driverId, String accKey) {
        activeCompany = company; activeDriverId = driverId; activeAccountKey = accKey;
        txFilter = "all"; txQuery = "";
        prefs.edit().putString("session_company", company).putString("session_driver_id", driverId).putString("session_account_key", accKey).putString("last_login_" + accKey, nowStamp()).apply();
        page = "home";
        build();
    }

    private void build() {
        root = vertical();
        root.setBackgroundColor(BG);
        root.setLayoutDirection(rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        setContentView(root);

        LinearLayout header = horizontal();
        header.setPadding(dp(14), dp(10), dp(14), dp(10));
        header.setBackgroundColor(SURFACE);
        addLogoIfPresent(header, 34);

        LinearLayout brand = vertical();
        brand.addView(movingBanner("⚡ BK WALLET  •  " + activeCompany + "  •  " + CREATOR_NAME, 17, companyAccent(activeCompany)));
        brand.addView(txt(companyEmoji(activeCompany) + " " + activeCompany + " • ID: " + activeDriverId, 10, MUTED, true));
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        TextView tag = txt(activeCompany, 10, WHITE, true);
        tag.setGravity(Gravity.CENTER);
        tag.setPadding(dp(12), dp(7), dp(12), dp(7));
        tag.setBackground(shape(companyColor(activeCompany), 20, companyAccent(activeCompany), 1));
        header.addView(tag);
        root.addView(header);

        scroll = new ScrollView(this);
        content = vertical();
        content.setPadding(dp(15), dp(10), dp(15), dp(22));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        nav = horizontal();
        nav.setPadding(dp(2), dp(5), dp(2), dp(5));
        nav.setBackgroundColor(SURFACE);
        root.addView(nav, new LinearLayout.LayoutParams(-1, dp(66)));

        render();
    }

    private int tripsToday() { return prefs.getInt("trips_" + activeAccountKey + "_" + today(), 0); }
    private double commissionPct() { return Double.longBitsToDouble(prefs.getLong("comm_" + activeAccountKey, 0L)); }
    private double dailyDebtPlan() { return Double.longBitsToDouble(prefs.getLong("debt_plan_" + activeAccountKey, 0L)); }

    private double debtSum(String type) {
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM debts WHERE account_key=? AND type=?", new String[]{activeAccountKey, type})) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    private double sum(String type, String period) {
        StringBuilder where = new StringBuilder("account_key=? AND type=?");
        ArrayList<String> args = new ArrayList<>();
        args.add(activeAccountKey); args.add(type);
        if ("daily".equals(period)) { where.append(" AND date=?"); args.add(today()); }
        else if ("monthly".equals(period)) { where.append(" AND date LIKE ?"); args.add(month() + "%"); }
        else if ("weekly".equals(period)) {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.DAY_OF_WEEK, c.getFirstDayOfWeek());
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
            where.append(" AND date>=?");
            args.add(new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(c.getTime()));
        }
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM \"transactions\" WHERE " + where, args.toArray(new String[0]))) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    private int countDailyTx() {
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM \"transactions\" WHERE account_key=? AND date=?", new String[]{activeAccountKey, today()})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private double balance() { return sum("income", "all") - sum("expense", "all"); }
    private void title(String a, String b) { content.addView(txt(a, 21, WHITE, true)); if (b != null) content.addView(txt(b, 11, MUTED, false)); gap(content, 6); }

    private void render() {
        content.removeAllViews(); nav.removeAllViews();
        if ("transactions".equals(page)) transactionsPage();
        else if ("shifts".equals(page)) shiftsPage();
        else if ("debts".equals(page)) debtsPage();
        else if ("reports".equals(page)) reportsPage();
        else if ("settings".equals(page)) settingsPage();
        else homePage();

        addNav("🏠", "home", "home");
        addNav("💳", "transactions", "transactions");
        addNav("🤝", "debts", "debts");
        addNav("🛵", "shifts", "shifts");
        addNav("📊", "reports", "reports");
        addNav("⚙️", "settings", "settings");
    }

    private void addNav(String icon, String label, String target) {
        LinearLayout item = vertical(); item.setGravity(Gravity.CENTER);
        boolean active = page.equals(target);
        if (active) item.setBackground(shape(SURFACE2, 14, companyAccent(activeCompany), 1));
        TextView a = txt(icon, 15, active ? companyAccent(activeCompany) : MUTED, true); a.setGravity(Gravity.CENTER);
        TextView b = txt(tr(label), 8, active ? WHITE : MUTED, true); b.setGravity(Gravity.CENTER);
        item.addView(a); item.addView(b);
        nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        item.setOnClickListener(v -> { page = target; render(); scroll.scrollTo(0, 0); });
    }

    private void homePage() {
        String driverName = prefs.getString("driver_" + activeAccountKey, "");
        title(tr("welcome") + " 👋", activeCompany + " • ID: " + activeDriverId + (driverName.isEmpty() ? "" : " • " + driverName));

        double owed = debtSum("owed"), owe = debtSum("owe");
        if (owed > 0 || owe > 0) {
            LinearLayout alert = horizontal(); alert.setPadding(dp(12), dp(10), dp(12), dp(10)); alert.setBackground(shape(SURFACE2, 16, GOLD, 1));
            alert.addView(txt(tr("debtAlert") + " (" + money(owed) + " / " + money(owe) + ")", 11, GOLD, true));
            content.addView(alert); alert.setOnClickListener(v -> { page = "debts"; render(); }); gap(content, 4);
        }

        LinearLayout hero = vertical(); hero.setPadding(dp(18), dp(18), dp(18), dp(18)); hero.setBackground(companyHeroGradient(activeCompany));
        hero.addView(txt("💰 " + tr("balance"), 13, MUTED, true));
        hero.addView(txt(money(balance()), 29, companyAccent(activeCompany), true));

        double dailyInc = sum("income", "daily"), dailyExp = sum("expense", "daily"), dailyNet = dailyInc - dailyExp;
        int trips = tripsToday();
        double avg = trips > 0 ? (dailyInc / trips) : 0;
        double netAfterComm = dailyNet * (1.0 - commissionPct() / 100.0);
        double debtPlan = dailyDebtPlan();
        double leftAfterDebt = dailyNet - debtPlan;

        hero.addView(txt(tr("tripsToday") + ": " + trips + " • " + tr("avgPerTrip") + ": " + money(avg), 11, WHITE, true));
        if (commissionPct() > 0) hero.addView(txt(tr("afterCommission") + ": " + money(netAfterComm), 11, GOLD, true));
        if (debtPlan > 0) hero.addView(txt(tr("leftAfterDebt") + ": " + money(leftAfterDebt), 11, GREEN, true));
        gap(hero, 10);

        LinearLayout actions = horizontal();
        Button in = button(tr("addIncome"), GREEN); Button out = button(tr("addExpense"), RED);
        actions.addView(in, new LinearLayout.LayoutParams(0, dp(45), 1));
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(0, dp(45), 1); op.setMargins(dp(8), 0, 0, 0);
        actions.addView(out, op); hero.addView(actions); gap(hero, 8);

        LinearLayout toolsRow = horizontal();
        Button tripBtn = button(tr("addTrip"), SURFACE2); Button fuelBtn = button(tr("fuelCalc"), SURFACE2);
        toolsRow.addView(tripBtn, new LinearLayout.LayoutParams(0, dp(42), 1));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, dp(42), 1); fp.setMargins(dp(8), 0, 0, 0);
        toolsRow.addView(fuelBtn, fp); hero.addView(toolsRow);

        tripBtn.setOnClickListener(v -> { String k = "trips_" + activeAccountKey + "_" + today(); prefs.edit().putInt(k, prefs.getInt(k, 0) + 1).apply(); render(); });
        fuelBtn.setOnClickListener(v -> fuelCalculatorDialog());
        card(content, hero);

        in.setOnClickListener(v -> transactionDialog(0, "income"));
        out.setOnClickListener(v -> transactionDialog(0, "expense"));

        gap(content, 6);
        content.addView(txt(tr("monthly"), 16, WHITE, true));
        LinearLayout stats = horizontal();
        stats.addView(stat("📈 " + tr("income"), sum("income", "monthly"), GREEN), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(stat("📉 " + tr("expense"), sum("expense", "monthly"), RED), new LinearLayout.LayoutParams(0, -2, 1));
        card(content, stats);

        LinearLayout h = horizontal();
        h.addView(txt("🕒 " + tr("recent"), 16, WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView all = txt(tr("all") + " →", 11, companyAccent(activeCompany), true); h.addView(all);
        all.setOnClickListener(v -> { page = "transactions"; render(); });
        content.addView(h);
        fillTransactions(content, "", 4);

        gap(content, 6);
        LinearLayout savings = vertical();
        savings.addView(txt(tr("savings") + " • " + tr("goal"), 14, companyAccent(activeCompany), true));
        double goal = Double.longBitsToDouble(prefs.getLong("goal_" + activeAccountKey, 0L));
        savings.addView(txt(money(Math.max(0, balance())) + " / " + money(goal), 12, WHITE, false));
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100); pb.setProgress(goal > 0 ? (int) Math.min(100, Math.max(0, balance()) * 100 / goal) : 0);
        savings.addView(pb);
        Button goalButton = button(tr("setGoal"), SURFACE2);
        savings.addView(goalButton);
        goalButton.setOnClickListener(v -> goalDialog());
        card(content, savings);
    }

    private void goalDialog() {
        EditText e = field(tr("goal") + " (IQD)", android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        double old = Double.longBitsToDouble(prefs.getLong("goal_" + activeAccountKey, 0L));
        if (old > 0) e.setText(String.valueOf(old));
        new AlertDialog.Builder(this).setTitle(tr("setGoal")).setView(e).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                try {
                    double value = Double.parseDouble(e.getText().toString().trim());
                    if (value <= 0) throw new IllegalArgumentException();
                    prefs.edit().putLong("goal_" + activeAccountKey, Double.doubleToRawLongBits(value)).apply();
                    render();
                } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
            }).show();
    }

    private void shiftsPage() {
        title("🛵 " + tr("shifts"), activeCompany + " • ID: " + activeDriverId);
        Button addShift = button(tr("addShift"), companyColor(activeCompany));
        content.addView(addShift);
        addShift.setOnClickListener(v -> shiftDialog());

        Cursor c = db.getReadableDatabase().rawQuery("SELECT id,date,orders_count,fuel_liters,fuel_cost,income,note FROM shift_logs WHERE account_key=? ORDER BY id DESC", new String[]{activeAccountKey});
        if (c.getCount() == 0) { content.addView(txt(tr("empty"), 12, MUTED, false)); c.close(); return; }
        while (c.moveToNext()) {
            final int id = c.getInt(0);
            LinearLayout item = vertical();
            item.addView(txt("📅 " + c.getString(1) + " • " + c.getInt(2) + " " + tr("ordersCount"), 13, WHITE, true));
            item.addView(txt(tr("fuelLiters") + ": " + c.getDouble(3) + " L (" + money(c.getDouble(4)) + ")", 11, RED, true));
            item.addView(txt(tr("income") + ": " + money(c.getDouble(5)), 12, GREEN, true));
            String note = c.getString(6);
            if (note != null && !note.isEmpty()) item.addView(txt("📝 " + note, 10, MUTED, false));
            card(content, item);
            item.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage(tr("confirm")).setNegativeButton(tr("no"), null)
                .setPositiveButton(tr("delete"), (d, w) -> { db.getWritableDatabase().delete("shift_logs", "id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey}); render(); }).show());
        }
        c.close();
    }

    private void shiftDialog() {
        LinearLayout f = vertical(); f.setPadding(dp(8), dp(8), dp(8), 0);
        EditText ordersEt = field(tr("ordersCount"), android.text.InputType.TYPE_CLASS_NUMBER);
        EditText litersEt = field(tr("fuelLiters"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText fuelCostEt = field(tr("fuelCost"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText incomeEt = field(tr("amount"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText noteEt = field(tr("note"), android.text.InputType.TYPE_CLASS_TEXT);
        f.addView(ordersEt); gap(f, 6); f.addView(litersEt); gap(f, 6); f.addView(fuelCostEt); gap(f, 6); f.addView(incomeEt); gap(f, 6); f.addView(noteEt);
        new AlertDialog.Builder(this).setTitle(tr("addShift")).setView(f).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                try {
                    int orders = Integer.parseInt(ordersEt.getText().toString().trim());
                    double liters = litersEt.getText().toString().trim().isEmpty() ? 0 : Double.parseDouble(litersEt.getText().toString().trim());
                    double fuelCost = fuelCostEt.getText().toString().trim().isEmpty() ? 0 : Double.parseDouble(fuelCostEt.getText().toString().trim());
                    double inc = incomeEt.getText().toString().trim().isEmpty() ? 0 : Double.parseDouble(incomeEt.getText().toString().trim());
                    ContentValues cv = new ContentValues();
                    cv.put("account_key", activeAccountKey); cv.put("date", today()); cv.put("orders_count", orders);
                    cv.put("fuel_liters", liters); cv.put("fuel_cost", fuelCost); cv.put("income", inc); cv.put("note", noteEt.getText().toString().trim());
                    db.getWritableDatabase().insert("shift_logs", null, cv);
                    render();
                } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
            }).show();
    }

    private void fuelCalculatorDialog() {
        LinearLayout box = vertical(); box.setPadding(dp(8), dp(8), dp(8), 0);
        EditText km = field(tr("km"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText kmPerL = field(tr("kmPerLiter"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText priceL = field(tr("pricePerLiter"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        kmPerL.setText("30"); priceL.setText("850");
        box.addView(km); gap(box, 6); box.addView(kmPerL); gap(box, 6); box.addView(priceL); gap(box, 8);
        TextView res = txt(tr("expense") + ": 0 IQD", 15, companyAccent(activeCompany), true); box.addView(res);
        Button calc = button(tr("fuelCalc"), companyColor(activeCompany)); box.addView(calc);
        calc.setOnClickListener(v -> {
            try {
                double d = Double.parseDouble(km.getText().toString().trim());
                double kpl = Double.parseDouble(kmPerL.getText().toString().trim());
                double ppl = Double.parseDouble(priceL.getText().toString().trim());
                res.setText(tr("expense") + ": " + money((d / kpl) * ppl));
            } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
        });
        new AlertDialog.Builder(this).setTitle(tr("fuelCalc")).setView(box).setNegativeButton(tr("cancel"), null).show();
    }

    private View stat(String label, double amount, int color) {
        LinearLayout c = vertical(); c.setPadding(dp(10), dp(9), dp(10), dp(9)); c.setBackground(shape(SURFACE2, 15, companyColor(activeCompany), 1));
        c.addView(txt(label, 12, color, true)); c.addView(txt(money(amount), 14, WHITE, true)); return c;
    }

    private void transactionsPage() {
        title(tr("transactions"), activeCompany + " • ID: " + activeDriverId);
        LinearLayout filterRow = horizontal();
        Button bAll = button(tr("allFilter"), txFilter.equals("all") ? companyColor(activeCompany) : SURFACE2);
        Button bInc = button(tr("income"), txFilter.equals("income") ? GREEN : SURFACE2);
        Button bExp = button(tr("expense"), txFilter.equals("expense") ? RED : SURFACE2);
        filterRow.addView(bAll, new LinearLayout.LayoutParams(0, dp(38), 1));
        filterRow.addView(bInc, new LinearLayout.LayoutParams(0, dp(38), 1));
        filterRow.addView(bExp, new LinearLayout.LayoutParams(0, dp(38), 1));
        content.addView(filterRow); gap(content, 6);

        LinearLayout row = horizontal();
        EditText search = field(tr("search"), android.text.InputType.TYPE_CLASS_TEXT); search.setText(txQuery);
        row.addView(search, new LinearLayout.LayoutParams(0, dp(47), 1));
        Button clear = button("✕", SURFACE2);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(44), dp(47)); cp.setMargins(dp(5), 0, 0, 0);
        row.addView(clear, cp);
        Button add = button("➕", companyColor(activeCompany));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(52), dp(47)); p.setMargins(dp(5), 0, 0, 0);
        row.addView(add, p);
        content.addView(row);

        LinearLayout list = vertical(); content.addView(list);
        fillTransactions(list, txQuery, 0);

        bAll.setOnClickListener(v -> { txFilter = "all"; render(); });
        bInc.setOnClickListener(v -> { txFilter = "income"; render(); });
        bExp.setOnClickListener(v -> { txFilter = "expense"; render(); });
        clear.setOnClickListener(v -> { txQuery = ""; search.setText(""); fillTransactions(list, "", 0); });
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) { txQuery = s.toString(); fillTransactions(list, txQuery, 0); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        add.setOnClickListener(v -> transactionDialog(0, "income"));
    }

    private void fillTransactions(LinearLayout parent, String query, int limit) {
        if (limit == 0) parent.removeAllViews();
        StringBuilder sql = new StringBuilder("SELECT id,name,amount,type,date,category,receipt_uri FROM \"transactions\" WHERE account_key=? AND name LIKE ?");
        ArrayList<String> args = new ArrayList<>();
        args.add(activeAccountKey); args.add("%" + query + "%");
        if (limit == 0 && !txFilter.equals("all")) { sql.append(" AND type=?"); args.add(txFilter); }
        sql.append(" ORDER BY id DESC");
        if (limit > 0) sql.append(" LIMIT ").append(limit);

        Cursor c = db.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        if (c.getCount() == 0) { TextView e = txt(tr("empty"), 12, MUTED, false); e.setGravity(Gravity.CENTER); parent.addView(e); c.close(); return; }
        while (c.moveToNext()) {
            final int id = c.getInt(0); final String name = c.getString(1); final double amount = c.getDouble(2);
            final String type = c.getString(3); final String date = c.getString(4); final String cat = c.getString(5); final String receipt = c.getString(6);
            LinearLayout item = horizontal();
            String badge = (receipt != null && !receipt.isEmpty()) ? "  📎" : "";
            item.addView(txt((cat == null ? "" : cat + " • ") + name + badge + "\n" + date, 12, WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
            item.addView(txt((type.equals("income") ? "+" : "−") + money(amount), 12, type.equals("income") ? GREEN : RED, true));
            card(parent, item);
            item.setOnClickListener(v -> transactionMenu(id, name, type, receipt));
        }
        c.close();
    }

    private void transactionMenu(int id, String name, String type, String receiptUri) {
        ArrayList<String> opts = new ArrayList<>();
        boolean hasReceipt = receiptUri != null && !receiptUri.isEmpty();
        if (hasReceipt) opts.add(tr("viewReceipt"));
        opts.add(tr("edit")); opts.add(tr("delete"));
        new AlertDialog.Builder(this).setTitle(name).setItems(opts.toArray(new String[0]), (d, w) -> {
            int idx = w;
            if (hasReceipt) {
                if (idx == 0) {
                    try { Intent intent = new Intent(Intent.ACTION_VIEW); intent.setDataAndType(Uri.parse(receiptUri), "image/*"); intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); startActivity(intent); } catch (Exception ignored) {}
                    return;
                }
                idx--;
            }
            if (idx == 0) transactionDialog(id, type);
            else new AlertDialog.Builder(this).setMessage(tr("confirm")).setNegativeButton(tr("no"), null)
                .setPositiveButton(tr("yes"), (x, y) -> { db.getWritableDatabase().delete("\"transactions\"", "id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey}); render(); }).show();
        }).show();
    }

    private void transactionDialog(int id, String initialType) {
        String oldName = "", oldType = initialType, oldCat = "delivery", oldDate = today(), oldReceipt = null;
        double oldAmount = 0;
        if (id > 0) {
            try (Cursor c = db.getReadableDatabase().rawQuery("SELECT name,amount,type,category,receipt_uri,date FROM \"transactions\" WHERE id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey})) {
                if (c.moveToFirst()) { oldName = c.getString(0); oldAmount = c.getDouble(1); oldType = c.getString(2); oldCat = c.getString(3); oldReceipt = c.getString(4); oldDate = c.getString(5); }
            }
        }
        pickedReceipt = (oldReceipt == null || oldReceipt.isEmpty()) ? null : Uri.parse(oldReceipt);
        LinearLayout f = vertical(); f.setPadding(dp(8), dp(8), dp(8), 0);
        EditText name = field(tr("name"), android.text.InputType.TYPE_CLASS_TEXT); name.setText(oldName); f.addView(name); gap(f, 7);
        EditText amount = field(tr("amount"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); if (id > 0) amount.setText(String.valueOf(oldAmount)); f.addView(amount); gap(f, 7);

        Spinner cat = new Spinner(this);
        String[] cats = {tr("delivery"), tr("fuel"), tr("food"), tr("maintenance"), tr("phone"), tr("other")};
        String[] keys = {"delivery", "fuel", "food", "maintenance", "phone", "other"};
        cat.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats));
        int selected = 0; for (int i = 0; i < keys.length; i++) if (keys[i].equals(oldCat)) selected = i;
        cat.setSelection(selected); f.addView(cat);

        RadioGroup rg = new RadioGroup(this); rg.setOrientation(LinearLayout.HORIZONTAL);
        int idIncome = View.generateViewId(), idExpense = View.generateViewId();
        RadioButton ri = new RadioButton(this); ri.setText(tr("income")); ri.setTextColor(GREEN); ri.setId(idIncome);
        RadioButton re = new RadioButton(this); re.setText(tr("expense")); re.setTextColor(RED); re.setId(idExpense);
        rg.addView(ri); rg.addView(re); rg.check(oldType.equals("income") ? idIncome : idExpense); f.addView(rg);

        receiptStatusView = txt(pickedReceipt != null ? tr("receiptAttached") : "", 11, companyAccent(activeCompany), true);
        f.addView(receiptStatusView);
        Button receipt = button(tr("receipt"), SURFACE2);
        f.addView(receipt);
        receipt.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, PICK_RECEIPT);
        });

        final String finalDate = oldDate;
        new AlertDialog.Builder(this).setTitle(id == 0 ? tr("save") : tr("edit")).setView(f).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                try {
                    String nm = name.getText().toString().trim();
                    double val = Double.parseDouble(amount.getText().toString().trim());
                    if (nm.isEmpty() || val <= 0) throw new IllegalArgumentException();
                    ContentValues cv = new ContentValues();
                    cv.put("account_key", activeAccountKey); cv.put("name", nm); cv.put("amount", val);
                    cv.put("type", rg.getCheckedRadioButtonId() == idIncome ? "income" : "expense");
                    cv.put("date", id == 0 ? today() : finalDate); cv.put("category", keys[cat.getSelectedItemPosition()]);
                    cv.put("receipt_uri", pickedReceipt == null ? null : pickedReceipt.toString());
                    if (id == 0) db.getWritableDatabase().insert("\"transactions\"", null, cv);
                    else db.getWritableDatabase().update("\"transactions\"", cv, "id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey});
                    receiptStatusView = null;
                    render();
                } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
            }).show();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == PICK_RECEIPT) {
            pickedReceipt = uri;
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
            if (receiptStatusView != null) receiptStatusView.setText(tr("receiptAttached"));
        } else if (request == CREATE_PDF) writePdf(uri);
        else if (request == EXPORT_TXT) writeTxtReport(uri);
        else if (request == EXPORT_DB) exportDatabase(uri);
        else if (request == IMPORT_DB) {
            new AlertDialog.Builder(this).setMessage(tr("restoreConfirm")).setNegativeButton(tr("no"), null)
                .setPositiveButton(tr("yes"), (d, w) -> importDatabase(uri)).show();
        }
    }

    private void exportDatabase(Uri uri) {
        try {
            db.close();
            File dbFile = getDatabasePath(DB.DB_NAME);
            try (InputStream in = new FileInputStream(dbFile); OutputStream out = getContentResolver().openOutputStream(uri)) {
                byte[] buf = new byte[8192]; int len;
                while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
            }
            db = new DB(this);
            Toast.makeText(this, tr("saved"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) { db = new DB(this); Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void importDatabase(Uri uri) {
        try {
            db.close();
            File dbFile = getDatabasePath(DB.DB_NAME);
            try (InputStream in = getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(dbFile)) {
                byte[] buf = new byte[8192]; int len;
                while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
            }
            db = new DB(this); render();
            Toast.makeText(this, tr("restored"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) { db = new DB(this); Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void reportsPage() {
        title(tr("reports"), activeCompany + " • ID: " + activeDriverId);
        for (String[] p : new String[][]{{tr("daily"), "daily"}, {tr("weekly"), "weekly"}, {tr("monthly"), "monthly"}}) {
            double inc = sum("income", p[1]), exp = sum("expense", p[1]), net = inc - exp, comm = net * (commissionPct() / 100.0);
            LinearLayout c = vertical(); c.addView(txt(p[0], 15, companyAccent(activeCompany), true));
            c.addView(txt(tr("income") + ": " + money(inc), 13, GREEN, true));
            c.addView(txt(tr("expense") + ": " + money(exp), 13, RED, true));
            c.addView(txt(tr("net") + ": " + money(net), 15, WHITE, true));
            if (commissionPct() > 0) c.addView(txt(tr("afterCommission") + ": " + money(net - comm), 12, GOLD, true));
            card(content, c);
        }

        Button htmlPrintBtn = button(tr("htmlPrint"), GOLD);
        content.addView(htmlPrintBtn);
        htmlPrintBtn.setOnClickListener(v -> printHtmlReport());
        gap(content, 4);

        Button share = button(tr("printDaily"), companyColor(activeCompany)); content.addView(share);
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, buildDailyReportText());
            startActivity(Intent.createChooser(i, tr("printDaily")));
        }); gap(content, 4);

        Button txtBtn = button(tr("txtReport"), SURFACE2); content.addView(txtBtn);
        txtBtn.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("text/plain"); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE, "BK_WALLET_" + activeCompany + "_" + today().replace("/", "-") + ".txt");
            startActivityForResult(i, EXPORT_TXT);
        }); gap(content, 4);

        Button pdf = button(tr("pdf"), SURFACE2); content.addView(pdf);
        pdf.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/pdf"); i.addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE, "BK_WALLET_" + activeCompany + "_" + activeDriverId + ".pdf");
            startActivityForResult(i, CREATE_PDF);
        });
    }

    private void printHtmlReport() {
        double incAll = sum("income", "all"), expAll = sum("expense", "all"), netAll = incAll - expAll;
        double incDay = sum("income", "daily"), expDay = sum("expense", "daily"), netDay = incDay - expDay;
        double owed = debtSum("owed"), owe = debtSum("owe");
        double goal = Double.longBitsToDouble(prefs.getLong("goal_" + activeAccountKey, 0L));
        String driverName = prefs.getString("driver_" + activeAccountKey, "");

        int totalOrders = 0;
        double totalFuelCost = 0;
        StringBuilder shiftRows = new StringBuilder();
        try (Cursor sc = db.getReadableDatabase().rawQuery(
            "SELECT date, orders_count, fuel_liters, fuel_cost, income, note FROM shift_logs WHERE account_key=? ORDER BY id DESC LIMIT 30",
            new String[]{activeAccountKey}
        )) {
            while (sc.moveToNext()) {
                String d = sc.getString(0);
                int ord = sc.getInt(1);
                double lit = sc.getDouble(2);
                double fCost = sc.getDouble(3);
                double sInc = sc.getDouble(4);
                String note = sc.getString(5);
                totalOrders += ord;
                totalFuelCost += fCost;
                shiftRows.append("<tr>")
                    .append("<td dir=\"ltr\">").append(escapeHtml(d)).append("</td>")
                    .append("<td class=\"num\">").append(ord).append("</td>")
                    .append("<td class=\"num\">").append(lit).append(" L</td>")
                    .append("<td class=\"num\">").append(escapeHtml(money(fCost))).append("</td>")
                    .append("<td class=\"num income\">").append(escapeHtml(money(sInc))).append("</td>")
                    .append("<td>").append(escapeHtml(note)).append("</td>")
                    .append("</tr>");
            }
        }

        StringBuilder txRows = new StringBuilder();
        try (Cursor tc = db.getReadableDatabase().rawQuery(
            "SELECT id, name, type, amount, category, date FROM \"transactions\" WHERE account_key=? ORDER BY id DESC LIMIT 60",
            new String[]{activeAccountKey}
        )) {
            while (tc.moveToNext()) {
                int id = tc.getInt(0);
                String nm = tc.getString(1);
                String tp = tc.getString(2);
                double amt = tc.getDouble(3);
                String cat = tc.getString(4);
                String dt = tc.getString(5);
                boolean isInc = "income".equals(tp);
                txRows.append("<tr>")
                    .append("<td>").append(id).append("</td>")
                    .append("<td>").append(escapeHtml(nm)).append("</td>")
                    .append("<td>").append(escapeHtml(cat)).append("</td>")
                    .append("<td class=\"").append(isInc ? "income" : "expense").append("\">").append(isInc ? tr("income") : tr("expense")).append("</td>")
                    .append("<td class=\"num ").append(isInc ? "income" : "expense").append("\">").append(isInc ? "+" : "-").append(escapeHtml(money(amt))).append("</td>")
                    .append("<td dir=\"ltr\">").append(escapeHtml(dt)).append("</td>")
                    .append("</tr>");
            }
        }

        double avgOrder = totalOrders > 0 ? (incAll / totalOrders) : 0;

        String html = "<!DOCTYPE html><html lang=\"ckb\" dir=\"rtl\"><head><meta charset=\"UTF-8\"/>"
            + "<style>"
            + "body{font-family:'Noto Naskh Arabic',Tahoma,Arial,sans-serif;margin:18px;color:#111318;font-size:12px}"
            + ".hdr{display:flex;justify-content:space-between;border-bottom:2px solid #111318;padding-bottom:8px;margin-bottom:14px}"
            + ".hdr h1{margin:0;font-size:18px;white-space:nowrap}.meta{color:#525866;font-size:11px}"
            + ".grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:14px}"
            + ".box{border:1px solid #d6dae2;border-radius:6px;padding:10px;background:#f5f7fa}"
            + ".box h2{margin:0 0 6px;font-size:13px;color:#b45309;white-space:nowrap}"
            + "table{width:100%;border-collapse:collapse;margin-bottom:14px}"
            + "th,td{border:1px solid #d6dae2;padding:5px 7px;vertical-align:middle}"
            + "th{background:#f5f7fa;text-align:start;white-space:nowrap}"
            + ".kv th{border:none;border-bottom:1px solid #e5e8ef;background:transparent;color:#525866;width:45%}"
            + ".kv td{border:none;border-bottom:1px solid #e5e8ef}"
            + ".num{text-align:end;white-space:nowrap;font-variant-numeric:tabular-nums}"
            + ".income{color:#0f766e;font-weight:700}.expense{color:#b91c1c;font-weight:700}"
            + ".sec{font-size:14px;font-weight:700;border-right:4px solid #b45309;padding:4px 8px;background:#f5f7fa;margin:12px 0 6px;white-space:nowrap}"
            + "</style></head><body>"
            + "<div class=\"hdr\"><div><h1>BK WALLET — ڕاپۆرتی فەرمی</h1>"
            + "<div class=\"meta\">کۆمپانیا: <b>" + escapeHtml(activeCompany) + "</b> | ID: <b>" + escapeHtml(activeDriverId) + "</b>"
            + (driverName.isEmpty() ? "" : " | سایەق: <b>" + escapeHtml(driverName) + "</b>") + "</div></div>"
            + "<div class=\"meta\" dir=\"ltr\">" + escapeHtml(nowStamp()) + "</div></div>"
            + "<div class=\"grid\">"
            + "<div class=\"box\"><h2>پوختەی ئەمڕۆ</h2><table class=\"kv\">"
            + "<tr><th>داهاتی ئەمڕۆ</th><td class=\"num income\">" + escapeHtml(money(incDay)) + "</td></tr>"
            + "<tr><th>خەرجیی ئەمڕۆ</th><td class=\"num expense\">" + escapeHtml(money(expDay)) + "</td></tr>"
            + "<tr><th>پاکی ئەمڕۆ</th><td class=\"num\">" + escapeHtml(money(netDay)) + "</td></tr>"
            + "<tr><th>ئامانجی پاشەکەوت</th><td class=\"num\">" + escapeHtml(money(goal)) + "</td></tr>"
            + "</table></div>"
            + "<div class=\"box\"><h2>پوختەی گشتی</h2><table class=\"kv\">"
            + "<tr><th>کۆی داهات</th><td class=\"num income\">" + escapeHtml(money(incAll)) + "</td></tr>"
            + "<tr><th>کۆی خەرجی</th><td class=\"num expense\">" + escapeHtml(money(expAll)) + "</td></tr>"
            + "<tr><th>باڵانسی پاک</th><td class=\"num\">" + escapeHtml(money(netAll)) + "</td></tr>"
            + "<tr><th>قەرز (لای من / من)</th><td class=\"num\">" + escapeHtml(money(owed)) + " / " + escapeHtml(money(owe)) + "</td></tr>"
            + "</table></div></div>"
            + "<div class=\"sec\">تۆماری شەفت و بەنزین (کۆی ئۆردەر: " + totalOrders + " | تێکڕا: " + escapeHtml(money(avgOrder)) + " | بەنزین: " + escapeHtml(money(totalFuelCost)) + ")</div>"
            + "<table><thead><tr><th>بەروار</th><th class=\"num\">ئۆردەر</th><th class=\"num\">لیتر</th><th class=\"num\">نرخی بەنزین</th><th class=\"num\">داهات</th><th>تێبینی</th></tr></thead><tbody>"
            + shiftRows + "</tbody></table>"
            + "<div class=\"sec\">مامەڵەکان (Transactions)</div>"
            + "<table><thead><tr><th>#</th><th>ناو</th><th>بەش</th><th>جۆر</th><th class=\"num\">بڕ</th><th>بەروار</th></tr></thead><tbody>"
            + txRows + "</tbody></table>"
            + "<div class=\"meta\" style=\"margin-top:10px\">" + escapeHtml(tr("creator")) + "</div>"
            + "</body></html>";

        WebView webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                    if (pm != null) {
                        String jobName = "BK_WALLET_" + activeCompany + "_" + activeDriverId;
                        PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(jobName);
                        pm.print(jobName, adapter, new PrintAttributes.Builder().build());
                    }
                }
            }
        });
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    private String buildDailyReportText() {
        double inc = sum("income", "daily"), exp = sum("expense", "daily"), net = inc - exp;
        return "⚡ BK WALLET — DAILY REPORT\nCompany: " + activeCompany + "\nDriver ID: " + activeDriverId +
            "\nDate: " + nowStamp() + "\nTrips: " + tripsToday() + "\nTx: " + countDailyTx() +
            "\nIncome: " + money(inc) + "\nExpense: " + money(exp) + "\nNet: " + money(net) + "\n" + tr("creator");
    }

    private void writeTxtReport(Uri uri) {
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            out.write(buildDailyReportText().getBytes("UTF-8"));
            Toast.makeText(this, tr("saved"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void writePdf(Uri uri) {
        android.graphics.pdf.PdfDocument pdf = new android.graphics.pdf.PdfDocument();
        try {
            android.graphics.pdf.PdfDocument.PageInfo info = new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create();
            android.graphics.pdf.PdfDocument.Page page = pdf.startPage(info);
            Canvas c = page.getCanvas(); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.BLACK); c.drawColor(Color.WHITE);
            p.setTextSize(20); p.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText("BK WALLET - " + activeCompany + " (" + activeDriverId + ")", 40, 55, p);
            p.setTextSize(14); p.setTypeface(Typeface.DEFAULT);
            int y = 100;
            for (String line : buildDailyReportText().split("\n")) { c.drawText(line, 40, y, p); y += 28; }
            pdf.finishPage(page);
            try (OutputStream out = getContentResolver().openOutputStream(uri)) { pdf.writeTo(out); }
            Toast.makeText(this, tr("saved"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show(); }
        finally { pdf.close(); }
    }

    private void debtsPage() {
        title("🤝 " + tr("debts"), activeCompany + " • ID: " + activeDriverId);

        LinearLayout sumRow = horizontal();
        sumRow.addView(stat(tr("owed"), debtSum("owed"), GREEN), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, -2, 1); sp.setMargins(dp(8), 0, 0, 0);
        sumRow.addView(stat(tr("owe"), debtSum("owe"), RED), sp);
        card(content, sumRow);

        LinearLayout btnRow = horizontal();
        Button add = button(tr("addDebt"), companyColor(activeCompany));
        Button calcBtn = button(tr("debtCalc"), GOLD);
        btnRow.addView(add, new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(46), 1); bp.setMargins(dp(8), 0, 0, 0);
        btnRow.addView(calcBtn, bp);
        content.addView(btnRow); gap(content, 8);

        add.setOnClickListener(v -> debtDialog());
        calcBtn.setOnClickListener(v -> debtPayoffDialog());

        Cursor c = db.getReadableDatabase().rawQuery("SELECT id,person,amount,type,note FROM debts WHERE account_key=? ORDER BY id DESC", new String[]{activeAccountKey});
        if (c.getCount() == 0) { content.addView(txt(tr("empty"), 12, MUTED, false)); c.close(); return; }
        while (c.moveToNext()) {
            final int id = c.getInt(0);
            final String person = c.getString(1);
            final double amt = c.getDouble(2);
            final String type = c.getString(3);
            final String note = c.getString(4);

            LinearLayout item = vertical();
            item.addView(txt("👤 " + person + " • " + money(amt), 13, "owed".equals(type) ? GREEN : RED, true));
            item.addView(txt("owed".equals(type) ? tr("owed") : tr("owe"), 10, MUTED, false));
            if (note != null && !note.isEmpty()) item.addView(txt("📝 " + note, 10, MUTED, false));
            card(content, item);

            item.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(person + " (" + money(amt) + ")")
                .setItems(new String[]{tr("payDebt"), tr("delete")}, (d, w) -> {
                    if (w == 0) payDebtDialog(id, person, amt, type);
                    else new AlertDialog.Builder(this).setMessage(tr("confirm")).setNegativeButton(tr("no"), null)
                        .setPositiveButton(tr("yes"), (x, y) -> { db.getWritableDatabase().delete("debts", "id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey}); render(); }).show();
                }).show());
        }
        c.close();
    }

    private void debtDialog() {
        LinearLayout f = vertical(); f.setPadding(dp(8), dp(8), dp(8), 0);
        EditText p = field(tr("person"), android.text.InputType.TYPE_CLASS_TEXT);
        EditText a = field(tr("amount"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText n = field(tr("note"), android.text.InputType.TYPE_CLASS_TEXT);
        f.addView(p); gap(f, 6); f.addView(a); gap(f, 6); f.addView(n);
        RadioGroup rg = new RadioGroup(this); int idOwed = View.generateViewId(), idOwe = View.generateViewId();
        RadioButton r1 = new RadioButton(this); r1.setText(tr("owed")); r1.setTextColor(GREEN); r1.setId(idOwed);
        RadioButton r2 = new RadioButton(this); r2.setText(tr("owe")); r2.setTextColor(RED); r2.setId(idOwe);
        rg.addView(r1); rg.addView(r2); rg.check(idOwe); f.addView(rg);
        new AlertDialog.Builder(this).setTitle(tr("addDebt")).setView(f).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                try {
                    String person = p.getText().toString().trim();
                    double amt = Double.parseDouble(a.getText().toString().trim());
                    if (person.isEmpty() || amt <= 0) throw new IllegalArgumentException();
                    ContentValues cv = new ContentValues();
                    cv.put("account_key", activeAccountKey); cv.put("person", person);
                    cv.put("amount", amt);
                    cv.put("type", rg.getCheckedRadioButtonId() == idOwed ? "owed" : "owe");
                    cv.put("note", n.getText().toString().trim());
                    db.getWritableDatabase().insert("debts", null, cv); render();
                } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
            }).show();
    }

    private void payDebtDialog(int id, String person, double currentAmt, String type) {
        EditText payEt = field(tr("amount"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        new AlertDialog.Builder(this).setTitle(tr("payDebt") + " • " + person).setView(payEt).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                try {
                    double paid = Double.parseDouble(payEt.getText().toString().trim());
                    if (paid <= 0) throw new IllegalArgumentException();
                    double rem = currentAmt - paid;
                    if (rem <= 0) {
                        db.getWritableDatabase().delete("debts", "id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey});
                    } else {
                        ContentValues cv = new ContentValues(); cv.put("amount", rem);
                        db.getWritableDatabase().update("debts", cv, "id=? AND account_key=?", new String[]{String.valueOf(id), activeAccountKey});
                    }
                    ContentValues tx = new ContentValues();
                    tx.put("account_key", activeAccountKey);
                    tx.put("name", person + " (" + tr("debts") + ")");
                    tx.put("amount", Math.min(paid, currentAmt));
                    tx.put("type", "owed".equals(type) ? "income" : "expense");
                    tx.put("date", today()); tx.put("category", "other");
                    db.getWritableDatabase().insert("\"transactions\"", null, tx);
                    render();
                } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
            }).show();
    }

    private void debtPayoffDialog() {
        double totalOwe = debtSum("owe");
        LinearLayout box = vertical(); box.setPadding(dp(8), dp(8), dp(8), 0);
        box.addView(txt(tr("owe") + ": " + money(totalOwe), 13, RED, true));
        gap(box, 6);

        EditText debtEt = field(tr("amount"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (totalOwe > 0) debtEt.setText(String.valueOf(totalOwe));
        EditText dailyEt = field(tr("dailyPayPlan"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (dailyDebtPlan() > 0) dailyEt.setText(String.valueOf(dailyDebtPlan()));
        box.addView(debtEt); gap(box, 6); box.addView(dailyEt); gap(box, 8);

        TextView res = txt("", 13, GOLD, true);
        box.addView(res);
        Button calcBtn = button(tr("debtCalc"), companyColor(activeCompany));
        box.addView(calcBtn);

        calcBtn.setOnClickListener(v -> {
            try {
                double dAmt = Double.parseDouble(debtEt.getText().toString().trim());
                double perDay = Double.parseDouble(dailyEt.getText().toString().trim());
                if (dAmt <= 0 || perDay <= 0) throw new IllegalArgumentException();
                int days = (int) Math.ceil(dAmt / perDay);
                double weeks = days / 7.0;
                double months = days / 30.0;
                double dailyNet = sum("income", "daily") - sum("expense", "daily");
                double left = dailyNet - perDay;
                res.setText(
                    tr("daysToClear") + ": " + days + " ڕۆژ"
                    + " (" + new DecimalFormat("#,##0.#").format(weeks) + " هەفتە / "
                    + new DecimalFormat("#,##0.#").format(months) + " مانگ)\n"
                    + tr("leftAfterDebt") + ": " + money(left)
                );
            } catch (Exception ex) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); }
        });

        new AlertDialog.Builder(this).setTitle(tr("debtCalc")).setView(box).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                try {
                    double perDay = Double.parseDouble(dailyEt.getText().toString().trim());
                    if (perDay < 0) throw new IllegalArgumentException();
                    prefs.edit().putLong("debt_plan_" + activeAccountKey, Double.doubleToRawLongBits(perDay)).apply();
                    render();
                } catch (Exception ignored) {}
            }).show();
    }

    private void settingsPage() {
        title(tr("settings"), activeCompany + " • ID: " + activeDriverId);

        LinearLayout profile = vertical(); profile.addView(txt(tr("profile"), 16, companyAccent(activeCompany), true));
        EditText driver = field(tr("driver"), android.text.InputType.TYPE_CLASS_TEXT); driver.setText(prefs.getString("driver_" + activeAccountKey, ""));
        EditText phone = field(tr("phoneNumber"), android.text.InputType.TYPE_CLASS_PHONE); phone.setText(prefs.getString("phone_" + activeAccountKey, ""));
        EditText comm = field(tr("commission"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); comm.setText(String.valueOf(commissionPct()));
        EditText debtPlan = field(tr("dailyPayPlan"), android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); debtPlan.setText(String.valueOf(dailyDebtPlan()));
        profile.addView(driver); gap(profile, 5); profile.addView(phone); gap(profile, 5); profile.addView(comm); gap(profile, 5); profile.addView(debtPlan); gap(profile, 6);
        Button save = button(tr("save"), companyColor(activeCompany)); profile.addView(save);
        card(content, profile);
        save.setOnClickListener(v -> {
            double cVal = 0; try { cVal = Math.max(0, Math.min(100, Double.parseDouble(comm.getText().toString().trim()))); } catch (Exception ignored) {}
            double pVal = 0; try { pVal = Math.max(0, Double.parseDouble(debtPlan.getText().toString().trim())); } catch (Exception ignored) {}
            prefs.edit().putString("driver_" + activeAccountKey, driver.getText().toString().trim())
                .putString("phone_" + activeAccountKey, phone.getText().toString().trim())
                .putLong("comm_" + activeAccountKey, Double.doubleToRawLongBits(cVal))
                .putLong("debt_plan_" + activeAccountKey, Double.doubleToRawLongBits(pVal)).apply();
            Toast.makeText(this, tr("saved"), Toast.LENGTH_SHORT).show();
        });

        Button chgPass = button(tr("changePassword"), SURFACE2); content.addView(chgPass);
        chgPass.setOnClickListener(v -> changePasswordDialog()); gap(content, 6);

        LinearLayout language = vertical(); language.addView(txt(tr("language"), 15, companyAccent(activeCompany), true));
        Spinner sp = new Spinner(this);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"کوردی", "English", "العربية"}));
        sp.setSelection(lang.equals("ku") ? 0 : (lang.equals("en") ? 1 : 2));
        language.addView(sp);
        Button apply = button(tr("save"), SURFACE2); language.addView(apply);
        apply.setOnClickListener(v -> { lang = new String[]{"ku", "en", "ar"}[sp.getSelectedItemPosition()]; prefs.edit().putString("language", lang).putBoolean("lang_chosen", true).apply(); build(); });
        card(content, language);

        LinearLayout dbBox = vertical(); dbBox.addView(txt("🗄️ SQLite Backup & Restore", 15, companyAccent(activeCompany), true));
        Button backupBtn = button(tr("backup"), SURFACE2); Button restoreBtn = button(tr("restore"), SURFACE2);
        dbBox.addView(backupBtn); gap(dbBox, 6); dbBox.addView(restoreBtn);
        card(content, dbBox);
        backupBtn.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/octet-stream"); i.addCategory(Intent.CATEGORY_OPENABLE); i.putExtra(Intent.EXTRA_TITLE, "bk_wallet_backup_" + today().replace("/", "-") + ".db"); startActivityForResult(i, EXPORT_DB); });
        restoreBtn.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i, IMPORT_DB); });

        Button wipeBtn = button(tr("wipeAll"), RED); content.addView(wipeBtn); gap(content, 8);
        wipeBtn.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(tr("wipeAll")).setMessage(tr("wipeConfirm")).setNegativeButton(tr("no"), null)
            .setPositiveButton(tr("yes"), (d, w) -> {
                SQLiteDatabase wdb = db.getWritableDatabase();
                wdb.delete("\"transactions\"", "account_key=?", new String[]{activeAccountKey});
                wdb.delete("debts", "account_key=?", new String[]{activeAccountKey});
                wdb.delete("shift_logs", "account_key=?", new String[]{activeAccountKey});
                prefs.edit().remove("trips_" + activeAccountKey + "_" + today()).apply();
                render(); Toast.makeText(this, tr("wiped"), Toast.LENGTH_SHORT).show();
            }).show());

        Button logout = button(tr("logout"), SURFACE2); content.addView(logout);
        logout.setOnClickListener(v -> { prefs.edit().remove("session_company").remove("session_driver_id").remove("session_account_key").apply(); activeDriverId = ""; activeAccountKey = ""; showAuthScreen(false); });

        gap(content, 10);
        TextView credit = txt(tr("creator"), 11, MUTED, true); credit.setGravity(Gravity.CENTER); content.addView(credit);
    }

    private void changePasswordDialog() {
        LinearLayout box = vertical(); box.setPadding(dp(8), dp(8), dp(8), 0);
        EditText oldP = field(tr("oldPassword"), android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText newP = field(tr("newPassword"), android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(oldP); gap(box, 6); box.addView(newP);
        new AlertDialog.Builder(this).setTitle(tr("changePassword")).setView(box).setNegativeButton(tr("cancel"), null)
            .setPositiveButton(tr("save"), (d, w) -> {
                String oHash = hash(oldP.getText().toString().trim());
                String nPass = newP.getText().toString().trim();
                if (nPass.length() < 4) { Toast.makeText(this, tr("bad"), Toast.LENGTH_SHORT).show(); return; }
                try (Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM driver_accounts WHERE account_key=? AND password_hash=?", new String[]{activeAccountKey, oHash})) {
                    if (!c.moveToFirst()) { Toast.makeText(this, tr("invalidAuth"), Toast.LENGTH_SHORT).show(); return; }
                }
                ContentValues cv = new ContentValues(); cv.put("password_hash", hash(nPass));
                db.getWritableDatabase().update("driver_accounts", cv, "account_key=?", new String[]{activeAccountKey});
                Toast.makeText(this, tr("saved"), Toast.LENGTH_SHORT).show();
            }).show();
    }

    private String hash(String value) {
        try { byte[] b = MessageDigest.getInstance("SHA-256").digest(value.getBytes("UTF-8")); StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format(Locale.US, "%02x", x)); return s.toString(); }
        catch (Exception e) { return value; }
    }

    @Override
    public void onBackPressed() { if (!page.equals("home")) { page = "home"; render(); } else super.onBackPressed(); }

    static class DB extends SQLiteOpenHelper {
        static final String DB_NAME = "bk_wallet.db";
        DB(Context c) { super(c, DB_NAME, null, 6); }
        @Override public void onCreate(SQLiteDatabase d) {
            d.execSQL("CREATE TABLE IF NOT EXISTS driver_accounts(id INTEGER PRIMARY KEY AUTOINCREMENT, account_key TEXT NOT NULL UNIQUE, company TEXT NOT NULL, driver_id TEXT NOT NULL, password_hash TEXT NOT NULL)");
            d.execSQL("CREATE TABLE IF NOT EXISTS \"transactions\"(id INTEGER PRIMARY KEY AUTOINCREMENT, account_key TEXT NOT NULL DEFAULT '', name TEXT NOT NULL, amount REAL NOT NULL, type TEXT NOT NULL, date TEXT NOT NULL, category TEXT, receipt_uri TEXT)");
            d.execSQL("CREATE TABLE IF NOT EXISTS debts(id INTEGER PRIMARY KEY AUTOINCREMENT, account_key TEXT NOT NULL DEFAULT '', person TEXT NOT NULL, amount REAL NOT NULL, type TEXT NOT NULL, note TEXT)");
            d.execSQL("CREATE TABLE IF NOT EXISTS shift_logs(id INTEGER PRIMARY KEY AUTOINCREMENT, account_key TEXT NOT NULL DEFAULT '', date TEXT NOT NULL, orders_count INTEGER NOT NULL DEFAULT 0, fuel_liters REAL NOT NULL DEFAULT 0, fuel_cost REAL NOT NULL DEFAULT 0, income REAL NOT NULL DEFAULT 0, note TEXT)");
        }
        @Override public void onUpgrade(SQLiteDatabase d, int old, int now) {
            onCreate(d);
            addColumnIfMissing(d, "transactions", "account_key", "TEXT NOT NULL DEFAULT ''");
            addColumnIfMissing(d, "transactions", "category", "TEXT");
            addColumnIfMissing(d, "transactions", "receipt_uri", "TEXT");
            addColumnIfMissing(d, "debts", "account_key", "TEXT NOT NULL DEFAULT ''");
        }
        private void addColumnIfMissing(SQLiteDatabase d, String table, String column, String type) {
            boolean exists = false;
            try (Cursor c = d.rawQuery("PRAGMA table_info(\"" + table + "\")", null)) {
                int idx = c.getColumnIndex("name");
                while (c.moveToNext()) if (c.getString(idx).equalsIgnoreCase(column)) { exists = true; break; }
            }
            if (!exists) d.execSQL("ALTER TABLE \"" + table + "\" ADD COLUMN " + column + " " + type);
        }
    }
}
