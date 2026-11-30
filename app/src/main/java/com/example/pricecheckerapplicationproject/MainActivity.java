package com.example.pricecheckerapplicationproject;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.text.method.DigitsKeyListener;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int TAB_HOME = 0;
    private static final int TAB_SEARCH = 1;
    private static final int TAB_SAVED = 2;
    private static final int TAB_ALERTS = 3;
    private static final int TAB_PROFILE = 4;
    private static final int TAB_ADMIN = 5;
    private static final int TAB_ADMIN_USERS = 6;
    private static final int TAB_ADMIN_CATALOG = 7;
    private static final String PREFS = "price_checker_demo";
    private static final String ACCOUNT_EMAIL_KEY = "account_email";
    private static final String ACCESS_TOKEN_KEY = "backend_access_token";
    private static final String TAG = "PriceChecker";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService accountExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService productExecutor = Executors.newFixedThreadPool(2);
    private final List<PriceProduct> carouselProducts = new ArrayList<>();

    private SharedPreferences preferences;
    private BackendApiClient backendApi;
    private SecureTokenStore tokenStore;
    private String accessToken;
    private List<BackendApiClient.Account> adminAccounts = new ArrayList<>();
    private List<CatalogProduct> adminCatalogProducts = new ArrayList<>();
    private BackendApiClient.AdminStats adminDashboardStats;
    private boolean loadingAdminAccounts;
    private boolean loadingAdminCatalog;
    private boolean loadingAdminDashboardStats;
    private boolean adminDashboardStatsLoaded;
    private String adminAccountsError;
    private String adminCatalogError;
    private String adminDashboardStatsError;
    private BackendApiClient.RetailerShop retailerShop;
    private List<BackendApiClient.RetailerPrice> retailerPrices = new ArrayList<>();
    private List<CatalogProduct> retailerCatalog = new ArrayList<>();
    private boolean loadingRetailerDashboard;
    private boolean retailerDashboardLoaded;
    private String retailerDashboardError;
    private String adminUserQuery = "";
    private String adminRoleFilter = "ALL";
    private String loginError;
    private boolean loadingProductCatalog = true;
    private String productCatalogError;
    private UserRole signedInRole;
    private LinearLayout shell;
    private FrameLayout contentFrame;
    private int activeTab = TAB_HOME;
    private int carouselIndex;
    private int chartRange = 30;
    private float touchStartX;
    private boolean darkMode;
    private boolean activityResumed;
    private boolean restoringBackendSession;
    private boolean adminAccountsLoaded;
    private boolean adminCatalogLoaded;
    private List<PriceProduct> savedProducts = new ArrayList<>();
    private boolean savedProductsLoaded;
    private boolean loadingSavedProducts;
    private String savedProductsError;
    private List<BackendApiClient.PriceAlert> priceAlerts = new ArrayList<>();
    private boolean priceAlertsLoaded;
    private boolean loadingPriceAlerts;
    private String priceAlertsError;
    private final Set<String> pendingSavedProductIds = new HashSet<>();
    private volatile String productFeedStatus = "Not checked";
    private boolean refreshingProducts;
    private String searchText = "";
    private long productSearchGeneration;
    private PriceProduct selectedProduct;
    private ImageView carouselImage;
    private TextView carouselName;
    private TextView carouselCategory;
    private LinearLayout carouselDots;
    private Runnable carouselTask;
    private ImageView deviceImage;
    private TextView deviceName;
    private Runnable deviceCycleTask;
    private Animator deviceTransitionAnimator;
    private int deviceIndex;
    private int deviceAnimationGeneration;
    private boolean deviceTransitionRunning;
    private static final String[][] DASHBOARD_DEVICES = {
            {"iPhone 16 Pro", "https://images.unsplash.com/photo-1726587912121-ea21fcc57ff8?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"MacBook Pro", "https://images.unsplash.com/photo-1511385348-a52b4a160dc2?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Studio headphones", "https://images.unsplash.com/photo-1613040809024-b4ef7ba99bc3?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Apple Watch", "https://images.unsplash.com/photo-1617043786394-f977fa12eddf?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Digital camera", "https://images.unsplash.com/photo-1678599694227-549a5420f352?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"PlayStation 5", "https://images.unsplash.com/photo-1606144042614-b2417e99c4e3?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"JBL Bluetooth speaker", "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Kindle e-reader", "https://images.unsplash.com/photo-1676107779594-7a23bd99e07c?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Desktop gaming setup", "https://images.unsplash.com/photo-1587831990711-23ca6441447b?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Wireless keyboard", "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Triple-camera smartphone", "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"},
            {"Wireless mouse", "https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&crop=entropy&w=960&h=720&q=85"}
    };

    private final int background = 0xFFF3F5FA;
    private final int surface = 0xFFFFFFFF;
    private final int ink = 0xFF152033;
    private final int secondary = 0xFF728096;
    private final int accent = 0xFF315DF5;
    private final int accentSoft = 0xFFE9EEFF;
    private final int mint = 0xFF0D9B77;
    private final int line = 0xFFE8ECF2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        backendApi = new BackendApiClient(BuildConfig.API_BASE_URL);
        tokenStore = new SecureTokenStore(this);
        preferences.edit().remove(ACCOUNT_EMAIL_KEY).apply();
        try {
            accessToken = tokenStore.read();
        } catch (IllegalStateException exception) {
            Log.e(TAG, "Unable to restore the saved backend session.", exception);
            accessToken = null;
        }
        restoringBackendSession = !TextUtils.isEmpty(accessToken);

        darkMode = preferences.getBoolean("dark_mode", false);
        createShell();
        render();
        restoreBackendSession();
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        startCarousel();
        startDashboardAnimations();
    }

    @Override
    protected void onPause() {
        activityResumed = false;
        stopCarousel();
        stopDashboardAnimations();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopCarousel();
        stopDashboardAnimations();
        imageExecutor.shutdownNow();
        accountExecutor.shutdownNow();
        productExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (signedInRole == null) {
            return;
        } else if (selectedProduct != null) {
            selectedProduct = null;
            render();
        } else if (signedInRole == UserRole.ADMINISTRATOR && activeTab == TAB_ADMIN) {
            super.onBackPressed();
        } else if (activeTab != TAB_HOME) {
            activeTab = signedInRole == UserRole.ADMINISTRATOR ? TAB_ADMIN : TAB_HOME;
            render();
        } else {
            super.onBackPressed();
        }
    }

    private void createShell() {
        shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(colorBackground());
        contentFrame = new FrameLayout(this);
        shell.addView(contentFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        shell.addView(buildBottomNavigation(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(80)));
        setContentView(shell);
    }

    private void render() {
        stopDashboardAnimations();
        updateSystemBars();
        contentFrame.removeAllViews();
        View page;
        if (signedInRole == null) {
            page = buildAuthenticationGate();
        } else if (selectedProduct != null) {
            page = buildProductPage(selectedProduct);
        } else {
            switch (activeTab) {
                case TAB_ADMIN_USERS:
                    page = signedInRole != null && signedInRole.canManageAccounts()
                            ? buildAdminUsersPage() : buildHomePage();
                    break;
                case TAB_ADMIN_CATALOG:
                    page = signedInRole != null && signedInRole.canManageAccounts()
                            ? buildAdminCatalogPage() : buildHomePage();
                    break;
                case TAB_SEARCH:
                    page = buildSearchPage();
                    break;
                case TAB_SAVED:
                    page = buildSavedPage();
                    break;
                case TAB_ALERTS:
                    page = buildAlertsPage();
                    break;
                case TAB_PROFILE:
                    page = buildProfilePage();
                    break;
                case TAB_ADMIN:
                    page = signedInRole != null && signedInRole.canManageAccounts()
                            ? buildAdminPage() : buildHomePage();
                    break;
                default:
                    page = buildHomePage();
                    break;
            }
        }
        contentFrame.addView(page, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View navigation = buildBottomNavigation();
        navigation.setVisibility(signedInRole == null ? View.GONE : View.VISIBLE);
        if (shell.getChildCount() > 1) shell.removeViewAt(1);
        shell.addView(navigation, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(80)));
        startDashboardAnimations();
    }

    private View buildAuthenticationGate() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = pageColumn();
        page.setPadding(dp(24), dp(30), dp(24), dp(28));
        if (restoringBackendSession) {
            page.setGravity(Gravity.CENTER);
            TextView mark = text("EP", 27, Color.WHITE, Typeface.BOLD);
            mark.setGravity(Gravity.CENTER);
            mark.setBackground(rounded(accent, 22));
            page.addView(mark, new LinearLayout.LayoutParams(dp(76), dp(76)));
            page.addView(space(22));
            page.addView(text("Welcome back", 28, colorInk(), Typeface.BOLD));
            page.addView(space(7));
            page.addView(text("Checking your secure session…", 14,
                    colorSecondary(), Typeface.NORMAL));
            page.addView(space(20));
            ProgressBar progress = new ProgressBar(this);
            LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                    dp(36), dp(36));
            progressParams.gravity = Gravity.CENTER_HORIZONTAL;
            page.addView(progress, progressParams);
        } else {
            LinearLayout brandRow = horizontalRow();
            TextView mark = text("EP", 17, Color.WHITE, Typeface.BOLD);
            mark.setGravity(Gravity.CENTER);
            mark.setBackground(rounded(accent, 13));
            brandRow.addView(mark, new LinearLayout.LayoutParams(dp(42), dp(42)));
            LinearLayout brandCopy = new LinearLayout(this);
            brandCopy.setOrientation(LinearLayout.VERTICAL);
            brandCopy.setPadding(dp(10), 0, 0, 0);
            brandCopy.addView(text("ELECTROPRICE CHECK", 12, colorInk(), Typeface.BOLD));
            brandCopy.addView(text("Compare smarter", 11, colorSecondary(), Typeface.NORMAL));
            brandRow.addView(brandCopy);
            page.addView(brandRow);
            page.addView(space(17));
            page.addView(buildLoginHero(), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(214)));
            page.addView(space(16));

            LinearLayout loginCard = cardColumn();
            loginCard.setPadding(dp(19), dp(19), dp(19), dp(19));
            LinearLayout loginTitle = horizontalRow();
            LinearLayout titleCopy = new LinearLayout(this);
            titleCopy.setOrientation(LinearLayout.VERTICAL);
            titleCopy.addView(text("Welcome back", 21, colorInk(), Typeface.BOLD));
            titleCopy.addView(space(4));
            titleCopy.addView(text("Sign in to continue to your dashboard.", 12,
                    colorSecondary(), Typeface.NORMAL));
            loginTitle.addView(titleCopy, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView secure = pill("SECURE", darkMode ? 0xFF203A3A : 0xFFE7F7F2,
                    darkMode ? 0xFF82DCC9 : 0xFF138B76);
            loginTitle.addView(secure);
            loginCard.addView(loginTitle);
            loginCard.addView(space(19));
            loginCard.addView(text("EMAIL ADDRESS", 10, colorSecondary(), Typeface.BOLD));
            loginCard.addView(space(7));
            EditText email = loginField("you@example.com",
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            email.setImeOptions(EditorInfo.IME_ACTION_NEXT);
            loginCard.addView(email, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(51)));
            loginCard.addView(space(15));
            loginCard.addView(text("PASSWORD", 10, colorSecondary(), Typeface.BOLD));
            loginCard.addView(space(7));
            EditText password = loginField("Enter your password",
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            password.setImeOptions(EditorInfo.IME_ACTION_DONE);
            LinearLayout passwordRow = horizontalRow();
            passwordRow.setBackground(outlinedRounded(colorSurface(), 13, colorLine()));
            password.setBackgroundColor(Color.TRANSPARENT);
            passwordRow.addView(password, new LinearLayout.LayoutParams(
                    0, dp(51), 1));
            TextView visibility = text("SHOW", 10, accent, Typeface.BOLD);
            visibility.setGravity(Gravity.CENTER);
            visibility.setPadding(dp(10), 0, dp(14), 0);
            visibility.setContentDescription("Show password");
            passwordRow.addView(visibility, new LinearLayout.LayoutParams(
                    dp(58), dp(51)));
            boolean[] passwordVisible = {false};
            visibility.setOnClickListener(v -> {
                int cursor = password.getSelectionStart();
                passwordVisible[0] = !passwordVisible[0];
                password.setInputType(passwordVisible[0]
                        ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                password.setImeOptions(EditorInfo.IME_ACTION_DONE);
                password.setSelection(Math.max(0, cursor));
                visibility.setText(passwordVisible[0] ? "HIDE" : "SHOW");
                visibility.setContentDescription(passwordVisible[0] ? "Hide password" : "Show password");
            });
            loginCard.addView(passwordRow, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(51)));
            loginCard.addView(space(10));
            TextView error = text(loginError == null ? "" : loginError,
                    12, 0xFFCF3E55, Typeface.NORMAL);
            error.setVisibility(loginError == null ? View.GONE : View.VISIBLE);
            loginCard.addView(error);
            loginCard.addView(space(7));
            TextView logIn = primaryButton("Log in");
            logIn.setElevation(dp(2));
            loginCard.addView(logIn, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(51)));
            logIn.setOnClickListener(v -> authenticateFromLoginPage(email, password, error, logIn));
            password.setOnEditorActionListener((view, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    authenticateFromLoginPage(email, password, error, logIn);
                    return true;
                }
                return false;
            });
            page.addView(loginCard);
            page.addView(space(13));

            LinearLayout signupRow = horizontalRow();
            signupRow.setGravity(Gravity.CENTER);
            signupRow.addView(text("New to ElectroPrice? ", 13, colorSecondary(), Typeface.NORMAL));
            TextView createAccount = text("Create account", 13, accent, Typeface.BOLD);
            createAccount.setPadding(dp(3), dp(10), dp(3), dp(10));
            createAccount.setOnClickListener(v -> showAccountForm(true));
            signupRow.addView(createAccount);
            page.addView(signupRow);
            page.addView(space(18));
            LinearLayout trustRow = horizontalRow();
            trustRow.setGravity(Gravity.CENTER);
            trustRow.addView(pill("🔒  PRIVATE", darkMode ? 0xFF263143 : 0xFFF0F3F9,
                    colorSecondary()));
            trustRow.addView(spaceWidth(8));
            trustRow.addView(pill("✦  SMARTER SHOPPING", darkMode ? 0xFF263143 : 0xFFF0F3F9,
                    colorSecondary()));
            page.addView(trustRow);
        }
        scroll.addView(page);
        return scroll;
    }

    private View buildLoginHero() {
        FrameLayout hero = new FrameLayout(this);
        hero.setBackground(rounded(0xFF17243D, 23));
        hero.setClipToOutline(true);
        ImageView deviceImage = new ImageView(this);
        deviceImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        deviceImage.setAlpha(0.82f);
        hero.addView(deviceImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        loadPhoto(DASHBOARD_DEVICES[0][1], deviceImage);

        View shade = new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xE6101B30, 0xB8101B30, 0x33101B30}));
        hero.addView(shade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        copy.setPadding(dp(17), dp(15), dp(14), dp(15));
        TextView badge = pill("TECH THAT FITS YOUR LIFE",
                0x44FFFFFF, Color.WHITE);
        copy.addView(badge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(27)));
        copy.addView(space(12));
        copy.addView(text("Find your next\ngreat deal.", 22, Color.WHITE, Typeface.BOLD));
        copy.addView(space(6));
        copy.addView(text("Compare tech. Shop with confidence.", 10,
                0xFFE1E7F2, Typeface.NORMAL));
        hero.addView(copy, new FrameLayout.LayoutParams(
                dp(205), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START | Gravity.CENTER_VERTICAL));

        TextView priceBadge = pill("✦  GREAT DEALS",
                0xDDFFFFFF, 0xFF263552);
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(29), Gravity.TOP | Gravity.END);
        badgeParams.setMargins(0, dp(12), dp(12), 0);
        hero.addView(priceBadge, badgeParams);
        hero.setContentDescription("A featured smartphone with a message about finding great deals");
        return hero;
    }

    private EditText loginField(String hint, int inputType) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(14);
        field.setTextColor(colorInk());
        field.setHintTextColor(colorSecondary());
        field.setHint(hint);
        field.setInputType(inputType);
        field.setPadding(dp(14), 0, dp(14), 0);
        field.setBackground(outlinedRounded(colorSurface(), 13, colorLine()));
        return field;
    }

    private void authenticateFromLoginPage(
            EditText emailInput,
            EditText passwordInput,
            TextView error,
            TextView submit
    ) {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address.");
            return;
        }
        if (password.isEmpty()) {
            passwordInput.setError("Enter your password.");
            return;
        }

        submit.setEnabled(false);
        submit.setText("Signing in…");
        loginError = null;
        error.setVisibility(View.GONE);
        accountExecutor.execute(() -> {
            BackendApiClient.Session session = null;
            IOException failure = null;
            try {
                session = backendApi.login(email, password);
                tokenStore.save(session.accessToken);
            } catch (IOException exception) {
                failure = exception;
            } catch (RuntimeException exception) {
                failure = new IOException("Unable to complete the login request.", exception);
            }
            BackendApiClient.Session authenticatedSession = session;
            IOException operationFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (operationFailure != null) {
                    Log.e(TAG, "Backend login failed.", operationFailure);
                    loginError = accountErrorMessage(operationFailure);
                    error.setText(loginError);
                    error.setVisibility(View.VISIBLE);
                    submit.setEnabled(true);
                    submit.setText("Log in");
                    return;
                }
                accessToken = authenticatedSession.accessToken;
                signedInRole = authenticatedSession.account.role;
                restoringBackendSession = false;
                loginError = null;
                activeTab = signedInRole == UserRole.ADMINISTRATOR ? TAB_ADMIN : TAB_HOME;
                selectedProduct = null;
                clearUserProductCache();
                String accountEmail = authenticatedSession.account.email.toLowerCase(Locale.ROOT);
                preferences.edit().putString(ACCOUNT_EMAIL_KEY, accountEmail).apply();
                if (signedInRole != UserRole.ADMINISTRATOR) {
                    loadSavedProducts();
                    loadPriceAlerts();
                    loadProductCatalog();
                    loadHomeListings(false);
                }
                render();
                Toast.makeText(this, "Welcome, " + accountDisplayName(accountEmail) + "!",
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    private String accountDisplayName(String email) {
        if (TextUtils.isEmpty(email)) return "back";
        String name = email.substring(0, email.indexOf('@') < 0 ? email.length() : email.indexOf('@'))
                .replace('.', ' ').replace('_', ' ').replace('-', ' ').trim();
        if (name.isEmpty()) return "back";
        String[] parts = name.split("\\s+");
        StringBuilder displayName = new StringBuilder();
        for (String part : parts) {
            if (displayName.length() > 0) displayName.append(' ');
            displayName.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            if (part.length() > 1) displayName.append(part.substring(1));
        }
        return displayName.toString();
    }

    private void updateSystemBars() {
        getWindow().setStatusBarColor(colorBackground());
        getWindow().setNavigationBarColor(colorSurface());
        int systemUiFlags = darkMode ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(systemUiFlags);
        shell.setBackgroundColor(colorBackground());
    }

    private View buildBottomNavigation() {
        boolean administrator = signedInRole != null && signedInRole.canManageAccounts();
        boolean retailer = signedInRole == UserRole.RETAILER;
        String[] labels = administrator
                ? new String[]{"Dashboard", "Users", "Catalog", "Profile"}
                : retailer
                ? new String[]{"Dashboard", "Search", "Saved", "Alerts", "Profile"}
                : new String[]{"Home", "Search", "Saved", "Alerts", "Profile"};
        int[] tabs = administrator
                ? new int[]{TAB_ADMIN, TAB_ADMIN_USERS, TAB_ADMIN_CATALOG, TAB_PROFILE}
                : new int[]{TAB_HOME, TAB_SEARCH, TAB_SAVED, TAB_ALERTS, TAB_PROFILE};
        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(colorBackground());
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(5), dp(4), dp(5), dp(4));
        nav.setBackground(outlinedRounded(
                darkMode ? 0xFF1C2838 : 0xFFFBFCFF, 26, darkMode ? 0xFF26364B : 0xFFE5EAF4));
        nav.setElevation(dp(10));
        FrameLayout.LayoutParams navParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(70), Gravity.CENTER);
        navParams.leftMargin = dp(14);
        navParams.rightMargin = dp(14);
        navParams.topMargin = dp(2);
        navParams.bottomMargin = dp(6);
        container.addView(nav, navParams);

        for (int i = 0; i < labels.length; i++) {
            final             int tab = tabs[i];
            boolean selected = activeTab == tab && selectedProduct == null;
            int iconColor = selected ? Color.WHITE : navIconColor(tab);
            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(1), dp(3), dp(1), dp(3));
            item.setBackground(selected
                    ? navigationSelectedBackground()
                    : clickableBackground(Color.TRANSPARENT, 20));

            FrameLayout iconHolder = new FrameLayout(this);
            iconHolder.setBackground(rounded(
                    selected ? 0x2AFFFFFF : (darkMode ? 0xFF253143 : 0xFFF0F3F9), 15));
            NavIconView icon = new NavIconView(tab, iconColor);
            iconHolder.addView(icon, new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
            item.addView(iconHolder, new LinearLayout.LayoutParams(dp(34), dp(30)));

            TextView label = text(labels[i], 9, selected ? Color.WHITE : colorSecondary(),
                    selected ? Typeface.BOLD : Typeface.NORMAL);
            label.setSingleLine(true);
            label.setIncludeFontPadding(false);
            label.setGravity(Gravity.CENTER);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setPadding(0, dp(2), 0, 0);
            item.addView(label, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(14)));
            item.setContentDescription(labels[i] + (selected ? ", selected" : ""));
            item.setFocusable(true);
            item.setOnClickListener(v -> {
                selectedProduct = null;
                activeTab = tab;
                render();
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        return container;
    }

    private GradientDrawable navigationSelectedBackground() {
        GradientDrawable selected = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                darkMode ? new int[]{0xFF416FF7, 0xFF654EEA}
                        : new int[]{0xFF315DF5, 0xFF684DE8});
        selected.setCornerRadius(dp(20));
        return selected;
    }

    private int navIconColor(int tab) {
        switch (tab) {
            case TAB_HOME:
                return darkMode ? 0xFF8DAAFF : 0xFF315DF5;
            case TAB_SEARCH:
                return darkMode ? 0xFF6ED9C0 : 0xFF138B76;
            case TAB_SAVED:
                return darkMode ? 0xFFFF9DAF : 0xFFE45D79;
            case TAB_ALERTS:
                return darkMode ? 0xFFFFCA72 : 0xFFD58A13;
            case TAB_ADMIN:
                return darkMode ? 0xFFB7A1FF : 0xFF7956D8;
            case TAB_ADMIN_USERS:
                return darkMode ? 0xFF82DCC9 : 0xFF138B76;
            case TAB_ADMIN_CATALOG:
                return darkMode ? 0xFFFFCA72 : 0xFFD58A13;
            default:
                return darkMode ? 0xFF9DCEFF : 0xFF368AC8;
        }
    }

    private int navIconBackground(int tab) {
        switch (tab) {
            case TAB_HOME:
                return darkMode ? 0xFF263654 : 0xFFEDF1FF;
            case TAB_SEARCH:
                return darkMode ? 0xFF203A3A : 0xFFE7F7F2;
            case TAB_SAVED:
                return darkMode ? 0xFF402C38 : 0xFFFFEEF1;
            case TAB_ALERTS:
                return darkMode ? 0xFF403729 : 0xFFFFF5E5;
            case TAB_ADMIN:
                return darkMode ? 0xFF352F4A : 0xFFF1ECFF;
            case TAB_ADMIN_USERS:
                return darkMode ? 0xFF203A3A : 0xFFE7F7F2;
            case TAB_ADMIN_CATALOG:
                return darkMode ? 0xFF403729 : 0xFFFFF5E5;
            default:
                return darkMode ? 0xFF263847 : 0xFFEAF5FC;
        }
    }

    private final class NavIconView extends View {
        private final int tab;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        NavIconView(int tab, int color) {
            super(MainActivity.this);
            this.tab = tab;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.1f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float scale = Math.min(getWidth(), getHeight()) / 24f;
            canvas.save();
            canvas.translate((getWidth() - 24f * scale) / 2f, (getHeight() - 24f * scale) / 2f);
            canvas.scale(scale, scale);
            switch (tab) {
                case TAB_HOME:
                    drawHome(canvas);
                    break;
                case TAB_SEARCH:
                    drawSearch(canvas);
                    break;
                case TAB_SAVED:
                    drawSaved(canvas);
                    break;
                case TAB_ALERTS:
                    drawAlerts(canvas);
                    break;
                case TAB_ADMIN:
                    drawAdmin(canvas);
                    break;
                case TAB_ADMIN_USERS:
                case TAB_ADMIN_CATALOG:
                    drawAdmin(canvas);
                    break;
                default:
                    drawProfile(canvas);
                    break;
            }
            canvas.restore();
        }

        private void drawHome(Canvas canvas) {
            Path roof = new Path();
            roof.moveTo(3, 10.5f);
            roof.lineTo(12, 3.5f);
            roof.lineTo(21, 10.5f);
            canvas.drawPath(roof, paint);
            canvas.drawRoundRect(5.5f, 10, 18.5f, 21, 1.8f, 1.8f, paint);
            canvas.drawRoundRect(10, 15, 14, 21, 1, 1, paint);
        }

        private void drawSearch(Canvas canvas) {
            canvas.drawCircle(10.5f, 10.5f, 6.2f, paint);
            canvas.drawLine(15, 15, 20.5f, 20.5f, paint);
        }

        private void drawSaved(Canvas canvas) {
            Path bookmark = new Path();
            bookmark.moveTo(6, 4);
            bookmark.lineTo(18, 4);
            bookmark.quadTo(19, 4, 19, 5);
            bookmark.lineTo(19, 21);
            bookmark.lineTo(12, 16.8f);
            bookmark.lineTo(5, 21);
            bookmark.lineTo(5, 5);
            bookmark.quadTo(5, 4, 6, 4);
            canvas.drawPath(bookmark, paint);
        }

        private void drawAlerts(Canvas canvas) {
            Path bell = new Path();
            bell.moveTo(5, 17.5f);
            bell.cubicTo(7, 15.5f, 6.5f, 14, 6.8f, 10.5f);
            bell.cubicTo(7.1f, 4.5f, 16.9f, 4.5f, 17.2f, 10.5f);
            bell.cubicTo(17.5f, 14, 17, 15.5f, 19, 17.5f);
            canvas.drawPath(bell, paint);
            canvas.drawLine(5, 17.5f, 19, 17.5f, paint);
            canvas.drawArc(9, 17, 15, 22, 0, 180, false, paint);
        }

        private void drawProfile(Canvas canvas) {
            canvas.drawCircle(12, 8, 3.4f, paint);
            Path shoulders = new Path();
            shoulders.moveTo(4, 20);
            shoulders.cubicTo(4.5f, 15.7f, 8, 13.5f, 12, 13.5f);
            shoulders.cubicTo(16, 13.5f, 19.5f, 15.7f, 20, 20);
            canvas.drawPath(shoulders, paint);
        }

        private void drawAdmin(Canvas canvas) {
            Path shield = new Path();
            shield.moveTo(12, 3);
            shield.lineTo(20, 6);
            shield.lineTo(19, 13);
            shield.cubicTo(18.5f, 17, 15.5f, 19.5f, 12, 21);
            shield.cubicTo(8.5f, 19.5f, 5.5f, 17, 5, 13);
            shield.lineTo(4, 6);
            shield.close();
            canvas.drawPath(shield, paint);
            Path check = new Path();
            check.moveTo(8.5f, 12);
            check.lineTo(11, 14.5f);
            check.lineTo(15.8f, 9.5f);
            canvas.drawPath(check, paint);
        }
    }

    private View buildHomePage() {
        if (signedInRole == UserRole.RETAILER) return buildRetailerDashboardPage();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = pageColumn();
        carouselProducts.clear();
        carouselProducts.addAll(PriceCatalog.all());
        page.addView(buildBrandHeader());
        page.addView(space(22));

        TextView eyebrow = text("KIGALI, RWANDA  ·  RWF", 11, mint, Typeface.BOLD);
        page.addView(eyebrow);
        page.addView(space(7));
        String dashboardTitle;
        if (signedInRole == UserRole.ADMINISTRATOR) dashboardTitle = "Administrator dashboard";
        else if (signedInRole == UserRole.RETAILER) dashboardTitle = "Retailer dashboard";
        else if (signedInRole == UserRole.SHOPPER) dashboardTitle = "Your shopping dashboard";
        else dashboardTitle = "Buy tech smarter.";
        page.addView(text(dashboardTitle, 27, colorInk(), Typeface.BOLD));
        page.addView(text("Great devices. Clearer prices.", 15, colorSecondary(), Typeface.NORMAL));
        page.addView(space(15));
        page.addView(buildAnimatedDevices());
        page.addView(space(16));
        page.addView(buildSearchBox("Search current retailer listings"));
        page.addView(space(8));
        page.addView(buildQuickSearchChips());
        page.addView(space(8));
        TextView refreshListings = secondaryButton(
                refreshingProducts ? "↻  Checking listings…" : "↻  Refresh live listings");
        refreshListings.setEnabled(!refreshingProducts);
        refreshListings.setAlpha(refreshingProducts ? 0.65f : 1f);
        refreshListings.setOnClickListener(v -> loadHomeListings(true));
        page.addView(refreshListings);
        if (signedInRole == UserRole.RETAILER) {
            page.addView(space(14));
            page.addView(buildRoleDashboardCard(
                    "Retail tools",
                    "Search current marketplace listings to compare products for resale."));
        } else if (signedInRole == UserRole.SHOPPER) {
            page.addView(space(14));
            page.addView(buildRoleDashboardCard(
                    "Your personal dashboard",
                    "Your saved products and price alerts are private to your account on this phone."));
        } else if (signedInRole == UserRole.ADMINISTRATOR) {
            page.addView(space(14));
            page.addView(buildRoleDashboardCard(
                    "System administration",
                    "Manage user roles and check product-feed status from the Admin tab."));
        }
        if (PriceCatalog.all().isEmpty()) {
            page.addView(space(18));
            page.addView(emptyState("No live listings available",
                    "Searches use the secure backend and an approved retailer feed. "
                            + "Check the backend and feed configuration, then try again."));
        } else {
            page.addView(space(18));
            page.addView(buildCarousel());
            page.addView(space(24));

            LinearLayout section = horizontalRow();
            section.addView(text("Shop by category", 19, colorInk(), Typeface.BOLD),
                    new LinearLayout.LayoutParams(0, dp(28), 1));
            section.addView(text("EXPLORE", 10, accent, Typeface.BOLD));
            page.addView(section);
            page.addView(space(12));
            page.addView(buildCategoryStrip());
            page.addView(space(25));

            LinearLayout picksHeader = horizontalRow();
            picksHeader.addView(text("Latest listings", 19, colorInk(), Typeface.BOLD),
                    new LinearLayout.LayoutParams(0, dp(28), 1));
            TextView seeAll = text("See all", 13, accent, Typeface.BOLD);
            seeAll.setOnClickListener(v -> openSearch(""));
            picksHeader.addView(seeAll);
            page.addView(picksHeader);
            page.addView(space(12));
            for (int i = 0; i < Math.min(3, PriceCatalog.all().size()); i++) {
                page.addView(buildProductCard(PriceCatalog.all().get(i), true));
                page.addView(space(10));
            }
            page.addView(buildTrustNote());
        }
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private View buildRetailerDashboardPage() {
        if (!retailerDashboardLoaded && !loadingRetailerDashboard) loadRetailerDashboard();
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        page.addView(buildBrandHeader());
        page.addView(space(22));
        page.addView(text("RETAILER WORKSPACE", 10, mint, Typeface.BOLD));
        page.addView(space(6));
        page.addView(text("Your shop dashboard", 27, colorInk(), Typeface.BOLD));
        page.addView(text("Keep your shop details and local prices up to date.",
                14, colorSecondary(), Typeface.NORMAL));
        page.addView(space(18));

        if (loadingRetailerDashboard && !retailerDashboardLoaded) {
            page.addView(emptyState("Loading your shop",
                    "Fetching your saved shop details and prices."));
            ProgressBar progress = new ProgressBar(this);
            LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(dp(32), dp(32));
            progressParams.gravity = Gravity.CENTER_HORIZONTAL;
            page.addView(progress, progressParams);
            scroll.addView(page);
            return scroll;
        }
        if (retailerDashboardError != null) {
            page.addView(emptyState("Couldn't load your shop dashboard", retailerDashboardError));
            TextView retry = secondaryButton("Retry");
            retry.setOnClickListener(v -> {
                retailerDashboardError = null;
                loadRetailerDashboard();
            });
            page.addView(space(8));
            page.addView(retry);
        }

        LinearLayout shopCard = cardColumn();
        LinearLayout shopHeading = horizontalRow();
        shopHeading.addView(text("SHOP DETAILS", 10, colorSecondary(), Typeface.BOLD),
                new LinearLayout.LayoutParams(0, dp(22), 1));
        TextView editShop = secondaryButton(retailerShop != null && retailerShop.isConfigured()
                ? "Edit" : "Set up");
        editShop.setOnClickListener(v -> showRetailerShopDialog());
        shopHeading.addView(editShop);
        shopCard.addView(shopHeading);
        shopCard.addView(space(9));
        if (retailerShop != null && retailerShop.isConfigured()) {
            shopCard.addView(text(retailerShop.shopName, 19, colorInk(), Typeface.BOLD));
            shopCard.addView(space(5));
            shopCard.addView(text(retailerShop.address + ", " + retailerShop.city,
                    13, colorSecondary(), Typeface.NORMAL));
            shopCard.addView(space(4));
            shopCard.addView(text("Phone  " + retailerShop.phoneNumber,
                    13, colorSecondary(), Typeface.NORMAL));
        } else {
            shopCard.addView(text("Add your shop details to start publishing prices.",
                    13, colorSecondary(), Typeface.NORMAL));
        }
        page.addView(shopCard);
        page.addView(space(14));

        LinearLayout summary = cardColumn();
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.addView(text(String.valueOf(retailerPrices.size()) + "  listed products",
                14, colorInk(), Typeface.BOLD), new LinearLayout.LayoutParams(0, dp(30), 1));
        long available = retailerPrices.stream().filter(price -> price.inStock).count();
        summary.addView(pill(available + " in stock",
                darkMode ? 0xFF24403F : 0xFFD8F1EA,
                darkMode ? 0xFF91E5D2 : 0xFF138B76));
        page.addView(summary);
        page.addView(space(12));

        TextView addPrice = primaryButton("＋  Add or update a product price");
        addPrice.setEnabled(retailerShop != null && retailerShop.isConfigured()
                && !retailerCatalog.isEmpty());
        addPrice.setAlpha(addPrice.isEnabled() ? 1f : 0.55f);
        addPrice.setOnClickListener(v -> showRetailerPriceDialog(null));
        page.addView(addPrice);
        page.addView(space(16));
        page.addView(text("YOUR PRICES", 11, colorSecondary(), Typeface.BOLD));
        page.addView(space(10));
        if (retailerPrices.isEmpty()) {
            page.addView(emptyState("No prices published yet",
                    retailerShop == null || !retailerShop.isConfigured()
                            ? "Set up your shop, then add a product and its price in RWF."
                            : "Add a product price to make it discoverable to shoppers."));
        } else {
            for (BackendApiClient.RetailerPrice price : retailerPrices) {
                page.addView(buildRetailerPriceCard(price));
                page.addView(space(10));
            }
        }
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private View buildRetailerPriceCard(BackendApiClient.RetailerPrice price) {
        LinearLayout card = cardColumn();
        LinearLayout titleRow = horizontalRow();
        titleRow.addView(text(price.productName, 15, colorInk(), Typeface.BOLD),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        titleRow.addView(pill(price.inStock ? "IN STOCK" : "OUT OF STOCK",
                price.inStock ? (darkMode ? 0xFF24403F : 0xFFD8F1EA)
                        : (darkMode ? 0xFF403729 : 0xFFFFF1D8),
                price.inStock ? (darkMode ? 0xFF91E5D2 : 0xFF138B76)
                        : (darkMode ? 0xFFFFCA72 : 0xFF9A6811)));
        card.addView(titleRow);
        card.addView(space(7));
        card.addView(text(formatRwf(price.priceRwf), 18, accent, Typeface.BOLD));
        card.addView(space(10));
        LinearLayout actions = horizontalRow();
        TextView edit = secondaryButton("Update price");
        edit.setOnClickListener(v -> showRetailerPriceDialog(price));
        TextView remove = secondaryButton("Remove");
        remove.setTextColor(0xFFCF3E55);
        remove.setOnClickListener(v -> confirmRemoveRetailerPrice(price));
        actions.addView(edit, new LinearLayout.LayoutParams(0, dp(42), 1));
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        removeParams.leftMargin = dp(8);
        actions.addView(remove, removeParams);
        card.addView(actions);
        return card;
    }

    private void loadRetailerDashboard() {
        if (TextUtils.isEmpty(accessToken)) return;
        loadingRetailerDashboard = true;
        productExecutor.execute(() -> {
            BackendApiClient.RetailerShop shop = null;
            List<BackendApiClient.RetailerPrice> prices = null;
            List<CatalogProduct> catalog = null;
            IOException failure = null;
            try {
                shop = backendApi.retailerShop(accessToken);
                prices = backendApi.listRetailerPrices(accessToken);
                catalog = backendApi.listCatalogProducts("");
            } catch (IOException exception) {
                failure = exception;
            }
            BackendApiClient.RetailerShop loadedShop = shop;
            List<BackendApiClient.RetailerPrice> loadedPrices = prices;
            List<CatalogProduct> loadedCatalog = catalog;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                loadingRetailerDashboard = false;
                retailerDashboardLoaded = true;
                retailerDashboardError = loadFailure == null ? null : accountErrorMessage(loadFailure);
                if (loadFailure == null) {
                    retailerShop = loadedShop;
                    retailerPrices = loadedPrices;
                    retailerCatalog = loadedCatalog;
                } else {
                    Log.e(TAG, "Unable to load retailer shop data.", loadFailure);
                }
                if (activeTab == TAB_HOME && signedInRole == UserRole.RETAILER) render();
            });
        });
    }

    private void showRetailerShopDialog() {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(20), dp(8), dp(20), 0);
        EditText shopName = retailerField("Shop name",
                retailerShop == null ? "" : retailerShop.shopName, InputType.TYPE_CLASS_TEXT);
        EditText phone = retailerField("Contact phone",
                retailerShop == null ? "" : retailerShop.phoneNumber, InputType.TYPE_CLASS_PHONE);
        EditText address = retailerField("Street / area",
                retailerShop == null ? "" : retailerShop.address, InputType.TYPE_CLASS_TEXT);
        EditText city = retailerField("City",
                retailerShop == null ? "" : retailerShop.city, InputType.TYPE_CLASS_TEXT);
        fields.addView(shopName);
        fields.addView(phone);
        fields.addView(address);
        fields.addView(city);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Shop details")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save shop", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = shopName.getText().toString().trim();
                    String phoneValue = phone.getText().toString().trim();
                    String addressValue = address.getText().toString().trim();
                    String cityValue = city.getText().toString().trim();
                    if (name.isEmpty() || phoneValue.isEmpty() || addressValue.isEmpty()
                            || cityValue.isEmpty()) {
                        Toast.makeText(this, "Complete all shop details.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    dialog.dismiss();
                    saveRetailerShop(name, phoneValue, addressValue, cityValue);
                }));
        dialog.show();
    }

    private EditText retailerField(String hint, String value, int inputType) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(14);
        field.setTextColor(colorInk());
        field.setHintTextColor(colorSecondary());
        field.setHint(hint);
        field.setInputType(inputType);
        field.setText(value);
        return field;
    }

    private void saveRetailerShop(String name, String phone, String address, String city) {
        productExecutor.execute(() -> {
            BackendApiClient.RetailerShop result = null;
            IOException failure = null;
            try {
                result = backendApi.saveRetailerShop(accessToken, name, phone, address, city);
            } catch (IOException exception) {
                failure = exception;
            }
            BackendApiClient.RetailerShop saved = result;
            IOException saveFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (saveFailure != null) {
                    Log.e(TAG, "Unable to save retailer shop details.", saveFailure);
                    showInfoDialog("Couldn't save shop", accountErrorMessage(saveFailure));
                    return;
                }
                retailerShop = saved;
                Toast.makeText(this, "Shop details saved.", Toast.LENGTH_SHORT).show();
                render();
            });
        });
    }

    private void showRetailerPriceDialog(BackendApiClient.RetailerPrice editing) {
        if (retailerCatalog.isEmpty()) {
            showInfoDialog("Products unavailable", "The product catalog is empty or could not be loaded.");
            return;
        }
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(20), dp(8), dp(20), 0);
        List<CatalogProduct> enabledCatalog = new ArrayList<>();
        List<String> productNames = new ArrayList<>();
        for (CatalogProduct product : retailerCatalog) {
            if (!product.enabled) continue;
            enabledCatalog.add(product);
            productNames.add(product.name);
        }
        if (enabledCatalog.isEmpty()) {
            showInfoDialog("No products available", "Ask an administrator to enable catalog products.");
            return;
        }
        Spinner productSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, productNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        productSpinner.setAdapter(adapter);
        productSpinner.setEnabled(editing == null);
        if (editing != null) {
            for (int i = 0; i < enabledCatalog.size(); i++) {
                if (enabledCatalog.get(i).id.equals(editing.productId)) productSpinner.setSelection(i);
            }
        }
        EditText price = retailerField("Price in RWF", editing == null ? "" : String.valueOf(editing.priceRwf),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        CheckBox inStock = new CheckBox(this);
        inStock.setText("Available in stock");
        inStock.setTextColor(colorInk());
        inStock.setChecked(editing == null || editing.inStock);
        fields.addView(text("Product", 12, colorSecondary(), Typeface.BOLD));
        fields.addView(productSpinner);
        fields.addView(price);
        fields.addView(inStock);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editing == null ? "Publish a product price" : "Update product price")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(editing == null ? "Publish" : "Save price", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    double amount;
                    try {
                        amount = Double.parseDouble(price.getText().toString().trim());
                        if (!Double.isFinite(amount) || amount <= 0) throw new NumberFormatException();
                    } catch (NumberFormatException exception) {
                        price.setError("Enter a price greater than zero.");
                        return;
                    }
                    String productId = enabledCatalog.get(productSpinner.getSelectedItemPosition()).id;
                    dialog.dismiss();
                    saveRetailerPrice(editing == null ? null : editing.id,
                            productId, amount, inStock.isChecked());
                }));
        dialog.show();
    }

    private void saveRetailerPrice(String id, String productId, double amount, boolean inStock) {
        productExecutor.execute(() -> {
            IOException failure = null;
            try {
                backendApi.saveRetailerPrice(accessToken, id, productId, amount, inStock);
            } catch (IOException exception) {
                failure = exception;
            }
            IOException saveFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (saveFailure != null) {
                    Log.e(TAG, "Unable to save retailer product price.", saveFailure);
                    showInfoDialog("Couldn't save price", accountErrorMessage(saveFailure));
                    return;
                }
                retailerDashboardLoaded = false;
                loadRetailerDashboard();
                Toast.makeText(this, "Product price published.", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void confirmRemoveRetailerPrice(BackendApiClient.RetailerPrice price) {
        new AlertDialog.Builder(this)
                .setTitle("Remove published price?")
                .setMessage(price.productName + " will no longer appear in shop price listings.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (dialog, which) -> productExecutor.execute(() -> {
                    IOException failure = null;
                    try {
                        backendApi.removeRetailerPrice(accessToken, price.id);
                    } catch (IOException exception) {
                        failure = exception;
                    }
                    IOException removeFailure = failure;
                    handler.post(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (removeFailure != null) {
                            Log.e(TAG, "Unable to remove retailer product price.", removeFailure);
                            showInfoDialog("Couldn't remove price", accountErrorMessage(removeFailure));
                            return;
                        }
                        retailerDashboardLoaded = false;
                        loadRetailerDashboard();
                    });
                }))
                .show();
    }

    private View buildRoleDashboardCard(String title, String description) {
        LinearLayout card = cardColumn();
        card.addView(text(title, 15, colorInk(), Typeface.BOLD));
        card.addView(space(5));
        card.addView(text(description, 12, colorSecondary(), Typeface.NORMAL));
        return card;
    }

    private View buildBrandHeader() {
        LinearLayout row = horizontalRow();
        LinearLayout logo = new LinearLayout(this);
        logo.setGravity(Gravity.CENTER);
        GradientDrawable logoGradient = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{accent, 0xFF7455E8});
        logoGradient.setCornerRadius(dp(15));
        logo.setBackground(logoGradient);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_launcher_foreground);
        mark.setContentDescription("ElectroPrice Check logo");
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.addView(mark);
        row.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout name = new LinearLayout(this);
        name.setOrientation(LinearLayout.VERTICAL);
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setPadding(dp(10), 0, 0, 0);
        name.addView(text("ELECTROPRICE CHECK", 12, colorInk(), Typeface.BOLD));
        name.addView(text("Rwanda · Compare electronics prices", 10,
                colorSecondary(), Typeface.NORMAL));
        row.addView(name, new LinearLayout.LayoutParams(0, dp(44), 1));

        TextView country = pill("RWANDA", accentSoft, accent);
        country.setPadding(dp(12), dp(8), dp(12), dp(8));
        country.setContentDescription("Region: Rwanda");
        row.addView(country);
        return row;
    }

    private View buildSearchBox(String hint) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), dp(5), dp(6), dp(5));
        box.setBackground(outlinedRounded(colorSurface(), 16, colorLine()));

        TextView icon = text("⌕", 24, colorSecondary(), Typeface.NORMAL);
        box.addView(icon, new LinearLayout.LayoutParams(dp(30), dp(42)));
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setTextColor(colorInk());
        input.setHintTextColor(colorSecondary());
        input.setHint(hint);
        input.setPadding(dp(4), 0, dp(4), 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                openSearch(input.getText().toString());
                return true;
            }
            return false;
        });
        box.addView(input, new LinearLayout.LayoutParams(0, dp(46), 1));
        TextView submit = text("Search", 13, Color.WHITE, Typeface.BOLD);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(rounded(accent, 12));
        submit.setContentDescription("Search products");
        submit.setOnClickListener(v -> openSearch(input.getText().toString()));
        box.addView(submit, new LinearLayout.LayoutParams(dp(70), dp(42)));
        box.setOnClickListener(v -> {
            if (v == box) input.requestFocus();
        });
        return box;
    }

    private View buildCarousel() {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(rounded(0xFF1E2A44, 24));
        frame.setClipToOutline(true);
        frame.setElevation(dp(8));
        carouselImage = new ImageView(this);
        carouselImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        carouselImage.setBackground(rounded(0xFF263552, 24));
        frame.addView(carouselImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View gradient = new View(this);
        GradientDrawable shade = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xEE101B30, 0xAA14213A, 0x1114213A});
        gradient.setBackground(shade);
        frame.addView(gradient, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.BOTTOM);
        copy.setPadding(dp(20), dp(20), dp(20), dp(20));
        FrameLayout.LayoutParams copyParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.BOTTOM);

        TextView badge = text("LIVE MARKETPLACE PICKS", 10, 0xFFC9D8FF, Typeface.BOLD);
        copy.addView(badge);
        copy.addView(space(8));
        carouselName = text("", 23, Color.WHITE, Typeface.BOLD);
        copy.addView(carouselName);
        copy.addView(space(5));
        carouselCategory = text("", 13, 0xFFDCE4F3, Typeface.NORMAL);
        copy.addView(carouselCategory);
        copy.addView(space(14));

        LinearLayout footer = horizontalRow();
        TextView cta = text("Explore this listing", 13, Color.WHITE, Typeface.BOLD);
        footer.addView(cta, new LinearLayout.LayoutParams(0, dp(22), 1));
        carouselDots = new LinearLayout(this);
        carouselDots.setGravity(Gravity.CENTER_VERTICAL);
        footer.addView(carouselDots);
        copy.addView(footer);
        frame.addView(copy, copyParams);
        frame.setOnClickListener(v -> {
            if (!carouselProducts.isEmpty()) openProduct(carouselProducts.get(carouselIndex));
        });
        frame.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                touchStartX = event.getX();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float delta = event.getX() - touchStartX;
                if (Math.abs(delta) > dp(48)) {
                    showCarouselSlide(carouselIndex + (delta < 0 ? 1 : -1));
                } else {
                    v.performClick();
                }
                return true;
            }
            return true;
        });
        frame.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(236)));
        showCarouselSlide(carouselIndex);
        return frame;
    }

    private void showCarouselSlide(int requestedIndex) {
        if (carouselProducts.isEmpty() || carouselName == null) return;
        carouselIndex = (requestedIndex + carouselProducts.size()) % carouselProducts.size();
        PriceProduct product = carouselProducts.get(carouselIndex);
        carouselName.setText(product.name);
        carouselCategory.setText(product.live
                ? product.source + "  ·  Current marketplace listing"
                : product.category + "  ·  Demo marketplace insight");
        carouselName.setAlpha(0f);
        carouselName.animate().alpha(1f).setDuration(240).start();
        if (carouselImage != null) {
            carouselImage.setTag(product.imageUrl);
            carouselImage.setImageDrawable(null);
            loadPhoto(product.imageUrl, carouselImage);
        }
        if (carouselDots != null) {
            carouselDots.removeAllViews();
            for (int i = 0; i < carouselProducts.size(); i++) {
                View dot = new View(this);
                dot.setBackground(rounded(i == carouselIndex ? Color.WHITE : 0x66FFFFFF, 10));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        dp(i == carouselIndex ? 18 : 6), dp(6));
                params.leftMargin = dp(4);
                params.rightMargin = dp(2);
                carouselDots.addView(dot, params);
            }
        }
    }

    private void startCarousel() {
        stopCarousel();
        carouselTask = new Runnable() {
            @Override
            public void run() {
                if (carouselImage != null && activeTab == TAB_HOME && selectedProduct == null) {
                    showCarouselSlide(carouselIndex + 1);
                }
                handler.postDelayed(this, 5200);
            }
        };
        handler.postDelayed(carouselTask, 5200);
    }

    private void stopCarousel() {
        if (carouselTask != null) handler.removeCallbacks(carouselTask);
        carouselTask = null;
    }

    private View buildCategoryStrip() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout items = new LinearLayout(this);
        items.setOrientation(LinearLayout.HORIZONTAL);
        String[][] categories = {
                {"▣", "Phones"}, {"▱", "Laptops"}, {"◖", "Audio"}, {"▤", "Tablets"}
        };
        for (String[] category : categories) {
            LinearLayout tile = new LinearLayout(this);
            tile.setGravity(Gravity.CENTER);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setBackground(outlinedRounded(colorSurface(), 17, colorLine()));
            tile.setPadding(dp(14), dp(12), dp(14), dp(12));
            TextView icon = text(category[0], 24, accent, Typeface.NORMAL);
            tile.addView(icon);
            tile.addView(space(5));
            tile.addView(text(category[1], 12, colorInk(), Typeface.BOLD));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(91), dp(94));
            params.rightMargin = dp(10);
            items.addView(tile, params);
            tile.setOnClickListener(v -> openSearch(category[1]));
        }
        scroll.addView(items);
        return scroll;
    }

    private View buildSearchPage() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        page.addView(text("Find your next device", 27, colorInk(), Typeface.BOLD));
        page.addView(space(6));
        page.addView(text("Find local shop prices and current marketplace listings by product or model.",
                14, colorSecondary(), Typeface.NORMAL));
        page.addView(space(18));

        LinearLayout inputRow = horizontalRow();
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setTextColor(colorInk());
        input.setHintTextColor(colorSecondary());
        input.setHint("Try “iPhone 15 128GB black”");
        input.setPadding(dp(14), 0, dp(10), 0);
        input.setBackground(outlinedRounded(colorSurface(), 15, colorLine()));
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (!searchText.isEmpty()) input.setText(searchText);
        inputRow.addView(input, new LinearLayout.LayoutParams(0, dp(50), 1));
        TextView go = text("Search", 13, Color.WHITE, Typeface.BOLD);
        go.setGravity(Gravity.CENTER);
        go.setBackground(rounded(accent, 15));
        go.setForeground(rippleForeground(15));
        LinearLayout.LayoutParams goParams = new LinearLayout.LayoutParams(dp(82), dp(50));
        goParams.leftMargin = dp(8);
        inputRow.addView(go, goParams);
        page.addView(inputRow);

        TextView scan = text("▦   Enter a barcode", 13, accent, Typeface.BOLD);
        scan.setGravity(Gravity.CENTER_VERTICAL);
        scan.setPadding(dp(4), dp(12), 0, dp(7));
        scan.setContentDescription("Look up a product using its barcode number");
        scan.setOnClickListener(v -> showBarcodeDialog());
        page.addView(scan);
        page.addView(buildQuickSearchChips());
        page.addView(space(6));

        LinearLayout resultHolder = new LinearLayout(this);
        resultHolder.setOrientation(LinearLayout.VERTICAL);
        page.addView(resultHolder);

        View.OnClickListener submit = v -> {
            searchText = input.getText().toString().trim();
            showSearchResults(resultHolder, searchText);
        };
        go.setOnClickListener(submit);
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                submit.onClick(input);
                return true;
            }
            return false;
        });
        if (!searchText.isEmpty()) showSearchResults(resultHolder, searchText);
        else {
            resultHolder.addView(space(16));
            List<CatalogProduct> products = ProductCatalog.all();
            if (products.isEmpty()) {
                resultHolder.addView(emptyState("Product catalog is loading",
                        "The product catalog will appear here as soon as the backend responds."));
            } else {
                resultHolder.addView(text("POPULAR PRODUCTS", 10, colorSecondary(), Typeface.BOLD));
                resultHolder.addView(space(10));
                for (CatalogProduct product : products) {
                    resultHolder.addView(buildCatalogProductCard(product));
                    resultHolder.addView(space(10));
                }
            }
        }
        page.addView(space(20));
        scroll.addView(page);
        return scroll;
    }

    private void showSearchResults(LinearLayout holder, String query) {
        holder.removeAllViews();
        holder.addView(space(16));
        if (query.isEmpty()) {
            List<CatalogProduct> products = ProductCatalog.all();
            if (products.isEmpty()) {
                if (productCatalogError != null) {
                    holder.addView(emptyState("Couldn't load the product catalog", productCatalogError));
                    TextView retry = secondaryButton("Retry");
                    retry.setOnClickListener(v -> {
                        loadProductCatalog();
                        render();
                    });
                    holder.addView(space(10));
                    holder.addView(retry);
                } else {
                    holder.addView(emptyState(
                            loadingProductCatalog ? "Loading product catalog" : "Product catalog is empty",
                            loadingProductCatalog
                                    ? "Registered products will appear here when the backend responds."
                                    : "Products added by the administrator will appear here."));
                }
                return;
            }
            for (CatalogProduct product : products) {
                holder.addView(buildCatalogProductCard(product));
                holder.addView(space(10));
            }
            return;
        }
        long requestGeneration = ++productSearchGeneration;
        holder.addView(emptyState("Searching products…",
                "Checking local shops, the registered catalog, and live marketplace feeds."));
        ProgressBar progress = new ProgressBar(this);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                dp(32), dp(32));
        progressParams.gravity = Gravity.CENTER_HORIZONTAL;
        progressParams.topMargin = dp(12);
        holder.addView(progress, progressParams);
        productExecutor.execute(() -> {
            List<CatalogProduct> catalogResults = null;
            IOException catalogFailure = null;
            try {
                catalogResults = backendApi.listCatalogProducts(query);
            } catch (IOException exception) {
                catalogFailure = exception;
            }
            BackendApiClient.ProductSearch result = null;
            IOException failure = null;
            try {
                result = backendApi.searchProducts(query);
            } catch (IOException exception) {
                failure = exception;
            }
            List<BackendApiClient.RetailerPrice> shopResults = null;
            IOException shopFailure = null;
            try {
                shopResults = backendApi.searchRetailerPrices(query);
            } catch (IOException exception) {
                shopFailure = exception;
            }
            List<CatalogProduct> matchingProducts = catalogResults;
            IOException catalogSearchFailure = catalogFailure;
            BackendApiClient.ProductSearch searchResult = result;
            IOException searchFailure = failure;
            List<BackendApiClient.RetailerPrice> matchingShopPrices = shopResults;
            IOException shopSearchFailure = shopFailure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()
                        || requestGeneration != productSearchGeneration
                        || holder.getParent() == null) return;
                holder.removeAllViews();
                holder.addView(space(16));
                if (catalogSearchFailure != null) {
                    Log.e(TAG, "Unable to search the registered product catalog.", catalogSearchFailure);
                    holder.addView(emptyState("Couldn't reach the product catalog",
                            accountErrorMessage(catalogSearchFailure)));
                } else if (matchingProducts != null && !matchingProducts.isEmpty()) {
                    holder.addView(text("REGISTERED PRODUCTS", 10, colorSecondary(), Typeface.BOLD));
                    holder.addView(space(10));
                    for (CatalogProduct product : matchingProducts) {
                        holder.addView(buildCatalogProductCard(product));
                        holder.addView(space(10));
                    }
                }
                if (shopSearchFailure != null) {
                    Log.e(TAG, "Unable to search local retailer prices.", shopSearchFailure);
                    holder.addView(emptyState("Couldn't reach local shop prices",
                            accountErrorMessage(shopSearchFailure)));
                } else if (matchingShopPrices != null && !matchingShopPrices.isEmpty()) {
                    holder.addView(text("LOCAL SHOP PRICES", 10, colorSecondary(), Typeface.BOLD));
                    holder.addView(space(10));
                    for (BackendApiClient.RetailerPrice price : matchingShopPrices) {
                        holder.addView(buildPublicRetailerPriceCard(price));
                        holder.addView(space(10));
                    }
                }
                if (searchFailure != null) {
                    Log.e(TAG, "Unable to search live retailer listings.", searchFailure);
                    productFeedStatus = "Backend unavailable";
                    holder.addView(emptyState("Couldn't reach live listings",
                            accountErrorMessage(searchFailure)));
                    return;
                }
                productFeedStatus = "LIVE".equals(searchResult.status)
                        ? "Connected · " + searchResult.source
                        : searchResult.status;
                if (!"LIVE".equals(searchResult.status)) {
                    if (matchingShopPrices == null || matchingShopPrices.isEmpty()) {
                        holder.addView(emptyState("Retailer feed isn't configured",
                                searchResult.message.isEmpty()
                                        ? "Configure approved retailer credentials on the backend to search live offers."
                                        : searchResult.message));
                    }
                    return;
                }
                PriceCatalog.merge(searchResult.products);
                if (searchResult.products.isEmpty()) {
                    if (matchingShopPrices != null && !matchingShopPrices.isEmpty()) return;
                    holder.addView(emptyState("No live product results",
                            "No marketplace listings matched that search."));
                    return;
                }
                holder.addView(text(searchResult.products.size() + " LIVE LISTING"
                                + (searchResult.products.size() == 1 ? "" : "S"),
                        10, colorSecondary(), Typeface.BOLD));
                holder.addView(space(10));
                for (PriceProduct product : searchResult.products) {
                    holder.addView(buildProductCard(product, false));
                    holder.addView(space(10));
                }
            });
        });
    }

    private View buildPublicRetailerPriceCard(BackendApiClient.RetailerPrice price) {
        LinearLayout card = cardColumn();
        LinearLayout heading = horizontalRow();
        heading.addView(text(price.productName, 15, colorInk(), Typeface.BOLD),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        heading.addView(pill(price.inStock ? "IN STOCK" : "OUT OF STOCK",
                price.inStock ? (darkMode ? 0xFF24403F : 0xFFD8F1EA)
                        : (darkMode ? 0xFF403729 : 0xFFFFF1D8),
                price.inStock ? (darkMode ? 0xFF91E5D2 : 0xFF138B76)
                        : (darkMode ? 0xFFFFCA72 : 0xFF9A6811)));
        card.addView(heading);
        card.addView(space(7));
        card.addView(text(formatRwf(price.priceRwf), 18, accent, Typeface.BOLD));
        card.addView(space(5));
        card.addView(text(price.shopName + " · " + price.city, 12,
                colorSecondary(), Typeface.NORMAL));
        card.addView(text("Call " + price.phoneNumber + " · " + price.address, 11,
                colorSecondary(), Typeface.NORMAL));
        return card;
    }

    private View buildQuickSearchChips() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = horizontalRow();
        String[] searches = {"Phones", "Laptops", "Headphones", "Tablets", "Cameras"};
        for (String search : searches) {
            TextView chip = pill(search,
                    darkMode ? 0xFF202C3B : 0xFFE9F0FF,
                    darkMode ? 0xFFD8E4FF : accent);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(13), dp(10), dp(13), dp(10));
            chip.setBackground(clickableBackground(
                    darkMode ? 0xFF202C3B : 0xFFE9F0FF, 20));
            chip.setContentDescription("Search live listings for " + search);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
            params.rightMargin = dp(8);
            row.addView(chip, params);
            chip.setOnClickListener(v -> openSearch(search));
        }
        scroll.addView(row);
        return scroll;
    }

    private void loadHomeListings(boolean userInitiated) {
        refreshingProducts = true;
        if (userInitiated) {
            render();
        }
        productExecutor.execute(() -> {
            BackendApiClient.ProductSearch result = null;
            IOException failure = null;
            try {
                result = backendApi.searchProducts("electronics");
            } catch (IOException exception) {
                Log.e(TAG, "Unable to load current marketplace listings for the home page.", exception);
                failure = exception;
            }
            BackendApiClient.ProductSearch searchResult = result;
            IOException searchFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                refreshingProducts = false;
                if (searchFailure != null) {
                    productFeedStatus = "Backend unavailable";
                } else {
                    productFeedStatus = "LIVE".equals(searchResult.status)
                            ? "Connected · " + searchResult.source
                            : searchResult.status;
                    if ("LIVE".equals(searchResult.status) && !searchResult.products.isEmpty()) {
                        PriceCatalog.merge(searchResult.products);
                    }
                }
                if ((activeTab == TAB_HOME || activeTab == TAB_ADMIN) && selectedProduct == null) render();
                if (userInitiated) {
                    Toast.makeText(MainActivity.this,
                            searchFailure == null && "LIVE".equals(searchResult.status)
                                    ? "Marketplace listings refreshed."
                                    : "Couldn't refresh listings. Check the backend and feed settings.",
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void restoreBackendSession() {
        if (TextUtils.isEmpty(accessToken)) return;
        accountExecutor.execute(() -> {
            BackendApiClient.Account account;
            try {
                account = backendApi.currentAccount(accessToken);
            } catch (IOException exception) {
                Log.e(TAG, "Unable to restore the saved backend session.", exception);
                try {
                    tokenStore.clear();
                } catch (IllegalStateException clearFailure) {
                    Log.e(TAG, "Unable to clear the invalid backend session.", clearFailure);
                }
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    restoringBackendSession = false;
                    accessToken = null;
                    signedInRole = null;
                    clearUserProductCache();
                    preferences.edit().remove(ACCOUNT_EMAIL_KEY).apply();
                    render();
                });
                return;
            }
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                restoringBackendSession = false;
                signedInRole = account.role;
                if (signedInRole == UserRole.ADMINISTRATOR) {
                    activeTab = TAB_ADMIN;
                    selectedProduct = null;
                }
                preferences.edit().putString(ACCOUNT_EMAIL_KEY,
                        account.email.toLowerCase(Locale.ROOT)).apply();
                clearUserProductCache();
                if (signedInRole != UserRole.ADMINISTRATOR) {
                    loadSavedProducts();
                    loadPriceAlerts();
                    loadProductCatalog();
                    loadHomeListings(false);
                }
                render();
            });
        });
    }

    private void loadAdminAccounts() {
        if (TextUtils.isEmpty(accessToken)) return;
        loadingAdminAccounts = true;
        accountExecutor.execute(() -> {
            List<BackendApiClient.Account> accounts = null;
            IOException failure = null;
            try {
                accounts = backendApi.listAccounts(accessToken);
            } catch (IOException exception) {
                failure = exception;
            }
            List<BackendApiClient.Account> loadedAccounts = accounts;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                loadingAdminAccounts = false;
                adminAccountsLoaded = true;
                if (loadFailure != null) {
                    Log.e(TAG, "Unable to load administrator account list.", loadFailure);
                    adminAccountsError = accountErrorMessage(loadFailure);
                    Toast.makeText(this, accountErrorMessage(loadFailure), Toast.LENGTH_LONG).show();
                } else {
                    adminAccounts = loadedAccounts;
                    adminAccountsError = null;
                }
                if (isAdminTab()) render();
            });
        });
    }

    private void loadAdminDashboardStats() {
        if (loadingAdminDashboardStats || TextUtils.isEmpty(accessToken)) return;
        loadingAdminDashboardStats = true;
        accountExecutor.execute(() -> {
            BackendApiClient.AdminStats stats = null;
            IOException failure = null;
            try {
                stats = backendApi.adminDashboardStats(accessToken);
            } catch (IOException exception) {
                failure = exception;
            }
            BackendApiClient.AdminStats loadedStats = stats;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                loadingAdminDashboardStats = false;
                adminDashboardStatsLoaded = true;
                if (loadFailure != null) {
                    Log.e(TAG, "Unable to load administrator activity statistics.", loadFailure);
                    adminDashboardStatsError = accountErrorMessage(loadFailure);
                } else {
                    adminDashboardStats = loadedStats;
                    adminDashboardStatsError = null;
                }
                if (activeTab == TAB_ADMIN) render();
            });
        });
    }

    private void loadProductCatalog() {
        loadingProductCatalog = true;
        productExecutor.execute(() -> {
            List<CatalogProduct> products = null;
            IOException failure = null;
            try {
                products = backendApi.listCatalogProducts("");
            } catch (IOException exception) {
                failure = exception;
            }
            List<CatalogProduct> loadedProducts = products;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                loadingProductCatalog = false;
                if (loadFailure != null) {
                    Log.e(TAG, "Unable to load the registered product catalog.", loadFailure);
                    productCatalogError = accountErrorMessage(loadFailure);
                    if (activeTab == TAB_SEARCH) render();
                    return;
                }
                productCatalogError = null;
                ProductCatalog.replace(loadedProducts);
                if (activeTab == TAB_SEARCH || isAdminTab()) render();
            });
        });
    }

    private void loadAdminCatalog() {
        if (loadingAdminCatalog) return;
        loadingAdminCatalog = true;
        String requestToken = accessToken;
        productExecutor.execute(() -> {
            List<CatalogProduct> products = null;
            IOException failure = null;
            try {
                products = backendApi.listAdminCatalogProducts(requestToken);
            } catch (IOException exception) {
                failure = exception;
            }
            List<CatalogProduct> loadedProducts = products;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                loadingAdminCatalog = false;
                if (loadFailure != null) {
                    Log.e(TAG, "Unable to load the administrator product catalog.", loadFailure);
                    adminCatalogError = accountErrorMessage(loadFailure);
                    render();
                    Toast.makeText(this, accountErrorMessage(loadFailure), Toast.LENGTH_LONG).show();
                    return;
                }
                adminCatalogProducts = new ArrayList<>(loadedProducts);
                adminCatalogLoaded = true;
                adminCatalogError = null;
                render();
            });
        });
    }

    private void loadSavedProducts() {
        if (loadingSavedProducts || TextUtils.isEmpty(accessToken)) return;
        String requestToken = accessToken;
        loadingSavedProducts = true;
        productExecutor.execute(() -> {
            List<PriceProduct> products = null;
            IOException failure = null;
            try {
                products = backendApi.listSavedProducts(requestToken);
            } catch (IOException exception) {
                failure = exception;
            }
            List<PriceProduct> loadedProducts = products;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed() || !requestToken.equals(accessToken)) return;
                loadingSavedProducts = false;
                if (loadFailure != null) {
                    Log.e(TAG, "Unable to load saved products from the backend.", loadFailure);
                    savedProductsError = accountErrorMessage(loadFailure);
                } else {
                    savedProducts = new ArrayList<>(loadedProducts);
                    savedProductsLoaded = true;
                    savedProductsError = null;
                }
                if (activeTab == TAB_SAVED) render();
            });
        });
    }

    private void clearUserProductCache() {
        savedProducts = new ArrayList<>();
        savedProductsLoaded = false;
        loadingSavedProducts = false;
        savedProductsError = null;
        priceAlerts = new ArrayList<>();
        priceAlertsLoaded = false;
        loadingPriceAlerts = false;
        priceAlertsError = null;
        pendingSavedProductIds.clear();
        retailerShop = null;
        retailerPrices = new ArrayList<>();
        retailerCatalog = new ArrayList<>();
        retailerDashboardLoaded = false;
        loadingRetailerDashboard = false;
        retailerDashboardError = null;
    }

    private void loadPriceAlerts() {
        loadPriceAlerts(null);
    }

    private void loadPriceAlerts(Runnable afterLoad) {
        if (loadingPriceAlerts || TextUtils.isEmpty(accessToken)) return;
        String requestToken = accessToken;
        loadingPriceAlerts = true;
        productExecutor.execute(() -> {
            List<BackendApiClient.PriceAlert> alerts = null;
            IOException failure = null;
            try {
                alerts = backendApi.listPriceAlerts(requestToken);
            } catch (IOException exception) {
                failure = exception;
            }
            List<BackendApiClient.PriceAlert> loadedAlerts = alerts;
            IOException loadFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed() || !requestToken.equals(accessToken)) return;
                loadingPriceAlerts = false;
                if (loadFailure != null) {
                    Log.e(TAG, "Unable to load price targets from the backend.", loadFailure);
                    priceAlertsError = accountErrorMessage(loadFailure);
                } else {
                    priceAlerts = new ArrayList<>(loadedAlerts);
                    priceAlertsLoaded = true;
                    priceAlertsError = null;
                    if (afterLoad != null) afterLoad.run();
                }
                if (activeTab == TAB_ALERTS) render();
            });
        });
    }

    private Double priceAlertTarget(PriceProduct product) {
        for (BackendApiClient.PriceAlert alert : priceAlerts) {
            if (alert.product.id.equals(product.id)) return alert.targetPriceRwf;
        }
        return null;
    }

    private void removePriceAlert(PriceProduct product) {
        if (TextUtils.isEmpty(accessToken)) return;
        String requestToken = accessToken;
        productExecutor.execute(() -> {
            IOException failure = null;
            try {
                backendApi.removePriceAlert(requestToken, product.id);
            } catch (IOException exception) {
                failure = exception;
            }
            IOException removeFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed() || !requestToken.equals(accessToken)) return;
                if (removeFailure != null) {
                    Log.e(TAG, "Unable to remove the backend price target.", removeFailure);
                    Toast.makeText(this, accountErrorMessage(removeFailure), Toast.LENGTH_LONG).show();
                    return;
                }
                priceAlerts.removeIf(alert -> alert.product.id.equals(product.id));
                render();
            });
        });
    }

    private String accountErrorMessage(IOException exception) {
        if (exception instanceof BackendApiClient.ApiException) {
            return exception.getMessage();
        }
        return "The backend couldn't be reached. Check the server and network connection.";
    }

    private void showBarcodeDialog() {
        EditText field = new EditText(this);
        field.setHint("Enter the digits under the barcode");
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setSingleLine(true);
        field.setPadding(dp(14), dp(12), dp(14), dp(12));
        new AlertDialog.Builder(this)
                .setTitle("Barcode lookup")
                .setMessage("Camera scanning is not connected. Search marketplace listings by entering a barcode.")
                .setView(field)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Find product", (dialog, which) -> {
                    openSearch(field.getText().toString());
                })
                .show();
    }

    private View buildSavedPage() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        page.addView(text("Your watchlist", 27, colorInk(), Typeface.BOLD));
        page.addView(space(5));
        page.addView(text("Saved products are synced to your account.", 14, colorSecondary(), Typeface.NORMAL));
        page.addView(space(18));
        if (TextUtils.isEmpty(accessToken)) {
            page.addView(emptyState("Sign in to use your watchlist",
                    "Your saved products are private to your account and sync across your devices."));
            addProfileNavigationButton(page, "Sign in or create an account");
            TextView explore = primaryButton("Browse products");
            explore.setOnClickListener(v -> openSearch(""));
            page.addView(space(12));
            page.addView(explore);
        } else {
            if (!savedProductsLoaded && !loadingSavedProducts) loadSavedProducts();
            if (savedProductsError != null) {
                page.addView(emptyState("Couldn't load saved products", savedProductsError));
                TextView retry = secondaryButton("Retry");
                retry.setOnClickListener(v -> {
                    savedProductsError = null;
                    savedProductsLoaded = false;
                    loadSavedProducts();
                    render();
                });
                page.addView(space(10));
                page.addView(retry);
            } else if (loadingSavedProducts && !savedProductsLoaded) {
                page.addView(emptyState("Loading your watchlist", "Syncing saved products from your account."));
            } else if (savedProducts.isEmpty()) {
                page.addView(emptyState("Your shortlist starts here",
                        "Save a live marketplace listing and it will appear here on your devices."));
                TextView explore = primaryButton("Browse products");
                explore.setOnClickListener(v -> openSearch(""));
                page.addView(space(12));
                page.addView(explore);
            } else {
                for (PriceProduct product : savedProducts) {
                    page.addView(buildProductCard(product, true));
                    page.addView(space(11));
                }
            }
        }
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private View buildAlertsPage() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        page.addView(text("Price alerts", 27, colorInk(), Typeface.BOLD));
        page.addView(space(5));
        page.addView(text("Price targets are saved to your account.", 14, colorSecondary(), Typeface.NORMAL));
        page.addView(space(18));
        if (TextUtils.isEmpty(accessToken)) {
            page.addView(emptyState("Sign in to set price targets",
                    "Your targets are private to your account and sync across your devices."));
            addProfileNavigationButton(page, "Sign in or create an account");
        } else {
            if (!priceAlertsLoaded && !loadingPriceAlerts) loadPriceAlerts();
            if (priceAlertsError != null) {
                page.addView(emptyState("Couldn't load price targets", priceAlertsError));
                TextView retry = secondaryButton("Retry");
                retry.setOnClickListener(v -> {
                    priceAlertsError = null;
                    priceAlertsLoaded = false;
                    loadPriceAlerts();
                    render();
                });
                page.addView(space(10));
                page.addView(retry);
            } else if (loadingPriceAlerts && !priceAlertsLoaded) {
                page.addView(emptyState("Loading price targets", "Syncing targets from your account."));
            } else if (priceAlerts.isEmpty()) {
                page.addView(emptyState("No price targets yet",
                        "Set a target on a live listing to save it to your account."));
                TextView explore = primaryButton("Browse products");
                explore.setOnClickListener(v -> openSearch(""));
                page.addView(space(12));
                page.addView(explore);
            } else {
                for (BackendApiClient.PriceAlert alert : priceAlerts) {
                    LinearLayout card = cardColumn();
                    LinearLayout row = horizontalRow();
                    row.addView(text(alert.product.icon, 24, accent, Typeface.BOLD),
                            new LinearLayout.LayoutParams(dp(42), dp(42)));
                    LinearLayout copy = new LinearLayout(this);
                    copy.setOrientation(LinearLayout.VERTICAL);
                    copy.addView(text(alert.product.name, 14, colorInk(), Typeface.BOLD));
                    copy.addView(text("Target  " + formatRwf(alert.targetPriceRwf),
                            12, colorSecondary(), Typeface.NORMAL));
                    row.addView(copy, new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                    TextView remove = text("×", 22, colorSecondary(), Typeface.NORMAL);
                    remove.setGravity(Gravity.CENTER);
                    remove.setContentDescription("Remove price target");
                    row.addView(remove, new LinearLayout.LayoutParams(dp(34), dp(42)));
                    remove.setOnClickListener(v -> removePriceAlert(alert.product));
                    card.addView(row);
                    card.setOnClickListener(v -> openProduct(alert.product));
                    page.addView(card);
                    page.addView(space(10));
                }
            }
        }
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private void addProfileNavigationButton(LinearLayout page, String label) {
        TextView signIn = secondaryButton(label);
        signIn.setOnClickListener(v -> {
            activeTab = TAB_PROFILE;
            render();
        });
        page.addView(space(12));
        page.addView(signIn);
    }

    private View buildProfilePage() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        if (signedInRole == UserRole.ADMINISTRATOR) {
            addAdminHeader(page, "Administrator profile", "Account and application preferences.");
        } else {
            page.addView(text("Your settings", 27, colorInk(), Typeface.BOLD));
            page.addView(space(5));
            page.addView(text("A little more control over your price checks.", 14,
                    colorSecondary(), Typeface.NORMAL));
        }
        page.addView(space(20));

        LinearLayout account = cardColumn();
        LinearLayout accountRow = horizontalRow();
        String accountEmail = preferences.getString(ACCOUNT_EMAIL_KEY, null);
        boolean signedIn = !TextUtils.isEmpty(accountEmail);
        TextView avatar = text(signedIn ? accountEmail.substring(0, 1).toUpperCase(Locale.ROOT) : "?", 20,
                Color.WHITE, Typeface.BOLD);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(rounded(accent, 24));
        accountRow.addView(avatar, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout accountCopy = new LinearLayout(this);
        accountCopy.setOrientation(LinearLayout.VERTICAL);
        accountCopy.setPadding(dp(12), dp(3), 0, 0);
        accountCopy.addView(text(signedIn ? accountEmail : "Not signed in", 15, colorInk(), Typeface.BOLD));
        accountCopy.addView(text(signedIn && signedInRole != null
                        ? signedInRole.displayName + " · connected account"
                        : "Sign in to sync your account",
                12, colorSecondary(), Typeface.NORMAL));
        accountRow.addView(accountCopy);
        account.addView(accountRow);
        page.addView(account);
        page.addView(space(12));

        LinearLayout settings = cardColumn();
        settings.addView(settingRow("◐", "Dark appearance", darkMode ? "On" : "Off", () -> {
            darkMode = !darkMode;
            preferences.edit().putBoolean("dark_mode", darkMode).apply();
            render();
        }));
        settings.addView(divider());
        if (signedInRole != UserRole.ADMINISTRATOR) {
            settings.addView(settingRow("⌖", "Shopping destination", "Kigali, Rwanda", () ->
                    Toast.makeText(this, "Shopping destination is set to Kigali, Rwanda.",
                            Toast.LENGTH_SHORT).show()));
        }
        if (signedIn) {
            settings.addView(divider());
            settings.addView(settingRow("⌑", "Change password",
                    "Update your account password", this::showChangePasswordDialog));
        }
        if (signedInRole != UserRole.ADMINISTRATOR) {
            settings.addView(divider());
            settings.addView(settingRow("◈", "Price source", "Live feed not configured", () ->
                    showInfoDialog("Live prices unavailable",
                            "A retailer price feed is not configured. Live product listings and prices are unavailable.")));
        }
        page.addView(settings);
        page.addView(space(18));
        if (signedInRole != null && signedInRole.canManageAccounts()) {
            LinearLayout adminAccess = cardColumn();
            adminAccess.addView(text("Administrator access", 15, colorInk(), Typeface.BOLD));
            adminAccess.addView(space(5));
            adminAccess.addView(text("Manage account roles and view product-feed status.",
                    12, colorSecondary(), Typeface.NORMAL));
            adminAccess.setOnClickListener(v -> {
                activeTab = TAB_ADMIN;
                render();
            });
            page.addView(adminAccess);
            page.addView(space(12));
        }
        if (signedIn) {
            TextView signOut = secondaryButton("Sign out");
            signOut.setOnClickListener(v -> signOut());
            page.addView(signOut);
        }
        page.addView(space(20));
        page.addView(text("ACCOUNT", 10, colorSecondary(), Typeface.BOLD));
        page.addView(space(5));
        page.addView(text("Your account is securely managed by the Price Checker backend.", 12,
                colorSecondary(), Typeface.NORMAL));
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private View buildCatalogProductCard(CatalogProduct product) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setPadding(dp(14), dp(13), dp(13), dp(13));
        card.setBackground(outlinedRounded(colorSurface(), 18, colorLine()));
        card.setForeground(rippleForeground(18));

        FrameLayout thumbnail = new FrameLayout(this);
        thumbnail.setBackground(rounded(darkMode ? 0xFF202C3B : 0xFFEFF3FB, 14));
        thumbnail.setClipToOutline(true);
        TextView icon = text(catalogCategoryIcon(product.category), 23, accent, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        thumbnail.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (!TextUtils.isEmpty(product.imageUrl)) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setContentDescription(product.name);
            image.setTag(product.imageUrl);
            thumbnail.addView(image, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            loadPhoto(product.imageUrl, image);
        }
        card.addView(thumbnail, new LinearLayout.LayoutParams(dp(58), dp(58)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12), dp(2), dp(4), dp(2));
        TextView name = text(product.name, 13, colorInk(), Typeface.BOLD);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(name);
        copy.addView(space(4));
        copy.addView(text(product.categoryLabel() + " · " + product.brand
                        + (TextUtils.isEmpty(product.variant) ? "" : " · " + product.variant),
                11, colorSecondary(), Typeface.NORMAL));
        copy.addView(space(5));
        copy.addView(text("Live price pending", 12, mint, Typeface.BOLD));
        card.addView(copy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        card.setContentDescription(product.name + ", registered product. Live price pending.");
        card.setOnClickListener(v -> openSearch(product.name));
        return card;
    }

    private String catalogCategoryIcon(String category) {
        switch (category) {
            case "PHONE":
                return "▯";
            case "LAPTOP":
                return "▱";
            case "HEADPHONES":
                return "♫";
            case "TABLET":
                return "▯";
            case "CAMERA":
                return "◎";
            default:
                return "▣";
        }
    }

    private void showChangePasswordDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(12), dp(24), 0);

        EditText currentPasswordInput = passwordField("Current password");
        EditText newPasswordInput = passwordField("New password");
        EditText confirmationInput = passwordField("Confirm new password");
        form.addView(currentPasswordInput);
        form.addView(newPasswordInput);
        form.addView(confirmationInput);
        TextView passwordGuidance = text(
                "At least 8 characters, including uppercase and lowercase letters, a number, and a symbol.",
                12, colorSecondary(), Typeface.NORMAL);
        passwordGuidance.setPadding(0, dp(4), 0, dp(8));
        form.addView(passwordGuidance);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change password")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Update password", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String currentPasswordText = currentPasswordInput.getText().toString();
                    String newPasswordText = newPasswordInput.getText().toString();
                    String confirmationText = confirmationInput.getText().toString();
                    if (currentPasswordText.isEmpty()) {
                        currentPasswordInput.setError("Enter your current password.");
                        return;
                    }
                    String passwordError = PasswordPolicy.validationMessage(newPasswordText);
                    if (passwordError != null) {
                        newPasswordInput.setError(passwordError);
                        return;
                    }
                    if (!newPasswordText.equals(confirmationText)) {
                        confirmationInput.setError("Passwords do not match.");
                        return;
                    }

                    char[] currentPassword = currentPasswordText.toCharArray();
                    char[] newPassword = newPasswordText.toCharArray();
                    currentPasswordInput.setText("");
                    newPasswordInput.setText("");
                    confirmationInput.setText("");
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    accountExecutor.execute(() -> {
                        IOException failure = null;
                        try {
                            backendApi.changePassword(accessToken,
                                    new String(currentPassword), new String(newPassword));
                        } catch (IOException exception) {
                            failure = exception;
                        } finally {
                            java.util.Arrays.fill(currentPassword, '\0');
                            java.util.Arrays.fill(newPassword, '\0');
                        }
                        IOException operationFailure = failure;
                        handler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (operationFailure != null) {
                                Log.e(TAG, "Unable to change account password.", operationFailure);
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                Toast.makeText(this, accountErrorMessage(operationFailure),
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            dialog.dismiss();
                            Toast.makeText(this, "Your password was changed.",
                                    Toast.LENGTH_SHORT).show();
                        });
                    });
                }));
        dialog.show();
    }

    private EditText passwordField(String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return field;
    }

    private void showAccountForm(boolean createAccount) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(12), dp(24), 0);

        EditText emailInput = new EditText(this);
        emailInput.setSingleLine(true);
        emailInput.setHint("Email address");
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        form.addView(emailInput);

        EditText phoneInput = null;
        if (createAccount) {
            phoneInput = new EditText(this);
            phoneInput.setSingleLine(true);
            phoneInput.setHint("Phone number (optional, 10 digits)");
            phoneInput.setInputType(InputType.TYPE_CLASS_NUMBER);
            phoneInput.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
            phoneInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
            form.addView(phoneInput);
        }

        EditText passwordInput = new EditText(this);
        passwordInput.setSingleLine(true);
        passwordInput.setHint(createAccount ? "Strong password" : "Password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(passwordInput);
        if (createAccount) {
            TextView passwordGuidance = text(
                    "At least 8 characters, including uppercase and lowercase letters, a number, and a symbol.",
                    12, colorSecondary(), Typeface.NORMAL);
            passwordGuidance.setPadding(0, dp(4), 0, dp(8));
            form.addView(passwordGuidance);
        }

        EditText confirmPasswordInput = null;
        if (createAccount) {
            confirmPasswordInput = new EditText(this);
            confirmPasswordInput.setSingleLine(true);
            confirmPasswordInput.setHint("Confirm password");
            confirmPasswordInput.setInputType(
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            form.addView(confirmPasswordInput);
        }

        RadioGroup roleChoices = null;
        int retailerChoiceId = View.NO_ID;
        if (createAccount) {
            TextView roleLabel = text("Account role", 13, colorInk(), Typeface.BOLD);
            roleLabel.setPadding(0, dp(12), 0, dp(4));
            form.addView(roleLabel);
            roleChoices = new RadioGroup(this);
            roleChoices.setOrientation(LinearLayout.VERTICAL);
            RadioButton shopperChoice = new RadioButton(this);
            shopperChoice.setText(UserRole.SHOPPER.displayName);
            shopperChoice.setId(View.generateViewId());
            RadioButton retailerChoice = new RadioButton(this);
            retailerChoice.setText(UserRole.RETAILER.displayName);
            retailerChoiceId = View.generateViewId();
            retailerChoice.setId(retailerChoiceId);
            roleChoices.addView(shopperChoice);
            roleChoices.addView(retailerChoice);
            roleChoices.check(shopperChoice.getId());
            form.addView(roleChoices);
        }

        EditText confirmationField = confirmPasswordInput;
        EditText phoneField = phoneInput;
        RadioGroup roleSelection = roleChoices;
        int retailerRoleId = retailerChoiceId;
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(createAccount ? "Create account" : "Log in")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(createAccount ? "Create" : "Log in", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String email = emailInput.getText().toString().trim();
                    String passwordText = passwordInput.getText().toString();
                    String confirmationText = confirmationField == null ? "" :
                            confirmationField.getText().toString();
                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        emailInput.setError("Enter a valid email address");
                        return;
                    }
                    String phoneNumber = phoneField == null ? "" : phoneField.getText().toString();
                    if (!phoneNumber.isEmpty()
                            && !PhoneNumberPolicy.isValidOptionalNumber(phoneNumber)) {
                        phoneField.setError("Enter exactly 10 digits.");
                        return;
                    }
                    if (passwordText.isEmpty()) {
                        passwordInput.setError("Enter your password.");
                        return;
                    }
                    if (createAccount) {
                        String passwordError = PasswordPolicy.validationMessage(passwordText);
                        if (passwordError != null) {
                            passwordInput.setError(passwordError);
                            return;
                        }
                    }
                    if (createAccount && !passwordText.equals(confirmationText)) {
                        confirmationField.setError("Passwords do not match.");
                        return;
                    }

                    char[] password = passwordText.toCharArray();
                    UserRole requestedRole = roleSelection != null
                            && roleSelection.getCheckedRadioButtonId() == retailerRoleId
                            ? UserRole.RETAILER : UserRole.SHOPPER;
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    accountExecutor.execute(() -> {
                        BackendApiClient.Session session = null;
                        IOException failure = null;
                        try {
                            if (createAccount) {
                                session = backendApi.register(email, phoneNumber, passwordText,
                                        requestedRole);
                            } else {
                                session = backendApi.login(email, passwordText);
                            }
                            tokenStore.save(session.accessToken);
                        } catch (IOException exception) {
                            failure = exception;
                        } catch (RuntimeException exception) {
                            failure = new IOException("Unable to complete the account request.", exception);
                        } finally {
                            java.util.Arrays.fill(password, '\0');
                        }

                        BackendApiClient.Session authenticatedSession = session;
                        IOException operationFailure = failure;
                        handler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (operationFailure != null) {
                                Log.e(TAG, "Backend account operation failed.", operationFailure);
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                Toast.makeText(this, accountErrorMessage(operationFailure),
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            accessToken = authenticatedSession.accessToken;
                            signedInRole = authenticatedSession.account.role;
                            restoringBackendSession = false;
                            activeTab = signedInRole == UserRole.ADMINISTRATOR ? TAB_ADMIN : TAB_HOME;
                            if (signedInRole == UserRole.ADMINISTRATOR) selectedProduct = null;
                            clearUserProductCache();
                            preferences.edit().putString(ACCOUNT_EMAIL_KEY,
                                    authenticatedSession.account.email.toLowerCase(Locale.ROOT)).apply();
                            if (signedInRole != UserRole.ADMINISTRATOR) {
                                loadSavedProducts();
                                loadPriceAlerts();
                                loadProductCatalog();
                                loadHomeListings(false);
                            }
                            dialog.dismiss();
                            render();
                            Toast.makeText(this, "Welcome, "
                                            + accountDisplayName(authenticatedSession.account.email)
                                            + " · " + signedInRole.displayName + ".",
                                    Toast.LENGTH_LONG).show();
                        });
                    });
                }));
        dialog.show();
    }

    private void signOut() {
        new AlertDialog.Builder(this)
                .setTitle("Sign out?")
                .setMessage("You will be signed out of your Price Checker account on this phone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Sign out", (dialog, which) -> {
                    try {
                        tokenStore.clear();
                    } catch (IllegalStateException exception) {
                        Log.e(TAG, "Unable to clear the saved backend session.", exception);
                        Toast.makeText(this, "Unable to securely sign out.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    accessToken = null;
                    preferences.edit().remove(ACCOUNT_EMAIL_KEY).apply();
                    signedInRole = null;
                    restoringBackendSession = false;
                    clearUserProductCache();
                    activeTab = TAB_HOME;
                    render();
                })
                .show();
    }

    private boolean isAdminTab() {
        return activeTab == TAB_ADMIN || activeTab == TAB_ADMIN_USERS
                || activeTab == TAB_ADMIN_CATALOG;
    }

    private View buildAdminPage() {
        if (!adminAccountsLoaded && !loadingAdminAccounts) loadAdminAccounts();
        if (!adminCatalogLoaded && !loadingAdminCatalog) loadAdminCatalog();
        if (!adminDashboardStatsLoaded && !loadingAdminDashboardStats) loadAdminDashboardStats();
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        addAdminHeader(page, "Administrator dashboard",
                "Your overview of users, products, and marketplace activity.");
        page.addView(space(16));

        LinearLayout welcome = cardColumn();
        welcome.setBackground(outlinedRounded(
                darkMode ? 0xFF202C43 : 0xFFEEF2FF, 20,
                darkMode ? 0xFF33435F : 0xFFDCE4FF));
        welcome.addView(text("ADMIN CONTROL CENTER", 10,
                darkMode ? 0xFFB7C8FF : 0xFF4A5FC5, Typeface.BOLD));
        welcome.addView(space(6));
        welcome.addView(text("Everything in one place", 18, colorInk(), Typeface.BOLD));
        welcome.addView(space(4));
        welcome.addView(text("Choose a user group below to open its account list, or jump to your catalog.",
                12, colorSecondary(), Typeface.NORMAL));
        page.addView(welcome);
        page.addView(space(18));

        page.addView(text("USER ACCOUNTS", 11, colorSecondary(), Typeface.BOLD));
        page.addView(space(9));

        int shoppers = 0;
        int retailers = 0;
        int administrators = 0;
        for (BackendApiClient.Account account : adminAccounts) {
            if (account.role == UserRole.SHOPPER) shoppers++;
            else if (account.role == UserRole.RETAILER) retailers++;
            else if (account.role == UserRole.ADMINISTRATOR) administrators++;
        }
        boolean accountCountsUnavailable = loadingAdminAccounts && !adminAccountsLoaded;
        String userCount = accountCountsUnavailable
                ? "…" : String.valueOf(adminAccounts.size());
        String shopperCount = accountCountsUnavailable ? "…" : String.valueOf(shoppers);
        String retailerCount = accountCountsUnavailable ? "…" : String.valueOf(retailers);
        String administratorCount = accountCountsUnavailable ? "…" : String.valueOf(administrators);
        LinearLayout firstUserRow = horizontalRow();
        firstUserRow.addView(adminUserStatCard("Total users", userCount,
                        "View all accounts", "ALL", accent),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        firstUserRow.addView(spaceWidth(10));
        firstUserRow.addView(adminUserStatCard("Shoppers", shopperCount,
                        "Browse shopper accounts", "SHOPPER", 0xFF138B76),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(firstUserRow);
        page.addView(space(10));

        LinearLayout secondUserRow = horizontalRow();
        secondUserRow.addView(adminUserStatCard("Retailers", retailerCount,
                        "Browse retailer accounts", "RETAILER", 0xFFD58A13),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        secondUserRow.addView(spaceWidth(10));
        secondUserRow.addView(adminUserStatCard("Admins", administratorCount,
                        "Browse admin accounts", "ADMINISTRATOR", 0xFF7956D8),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(secondUserRow);
        page.addView(space(18));

        page.addView(text("PRODUCTS & MARKETPLACE", 11, colorSecondary(), Typeface.BOLD));
        page.addView(space(9));
        LinearLayout secondStats = horizontalRow();
        View catalogCard = adminStatCard("CATALOG",
                loadingAdminCatalog && !adminCatalogLoaded ? "…" : String.valueOf(adminCatalogProducts.size()));
        catalogCard.setForeground(rippleForeground(18));
        catalogCard.setContentDescription("Product catalog, "
                + (loadingAdminCatalog && !adminCatalogLoaded ? "loading"
                : adminCatalogProducts.size()) + ". Open catalog.");
        catalogCard.setFocusable(true);
        catalogCard.setOnClickListener(v -> {
            activeTab = TAB_ADMIN_CATALOG;
            render();
        });
        secondStats.addView(catalogCard,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        secondStats.addView(spaceWidth(10));
        String feedSource = adminDashboardStats == null ? productFeedStatus
                : adminDashboardStats.feedStatus;
        secondStats.addView(adminStatCard("FEED",
                feedSource.toUpperCase(Locale.ROOT).contains("AMAZON") ? "Amazon"
                        : feedSource.toUpperCase(Locale.ROOT).contains("EBAY") ? "eBay"
                        : feedSource.toUpperCase(Locale.ROOT).contains("NOT_CONFIGURED")
                        ? "Not set" : "Unavailable"),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(secondStats);
        page.addView(space(10));

        LinearLayout feedStatus = cardColumn();
        feedStatus.addView(text("Marketplace feed status", 14, colorInk(), Typeface.BOLD));
        feedStatus.addView(space(4));
        feedStatus.addView(text(adminDashboardStats == null
                        ? (adminDashboardStatsError == null ? productFeedStatus : adminDashboardStatsError)
                        : "Feed: " + adminDashboardStats.feedStatus
                        + " · Searches today: " + adminDashboardStats.searchesToday
                        + " · SerpApi calls: " + adminDashboardStats.serpApiCalls,
                12, colorSecondary(), Typeface.NORMAL));
        page.addView(feedStatus);
        page.addView(space(18));

        page.addView(text("ACTIVITY OVERVIEW", 11, colorSecondary(), Typeface.BOLD));
        page.addView(space(4));
        page.addView(text("A quick look at marketplace and customer engagement.",
                12, colorSecondary(), Typeface.NORMAL));
        page.addView(space(10));

        String searchesToday = adminDashboardStats == null ? "…"
                : String.valueOf(adminDashboardStats.searchesToday);
        LinearLayout searchActivity = cardColumn();
        searchActivity.setBackground(outlinedRounded(
                darkMode ? 0xFF1A2C38 : 0xFFEAF8F5, 20,
                darkMode ? 0xFF2C4A4D : 0xFFD1EEE5));
        LinearLayout searchHeader = horizontalRow();
        TextView searchIcon = text("⌕", 20,
                darkMode ? 0xFF6ED9C0 : 0xFF138B76, Typeface.BOLD);
        searchIcon.setGravity(Gravity.CENTER);
        searchIcon.setBackground(rounded(
                darkMode ? 0xFF24403F : 0xFFD8F1EA, 14));
        searchHeader.addView(searchIcon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout searchHeading = new LinearLayout(this);
        searchHeading.setOrientation(LinearLayout.VERTICAL);
        searchHeading.setPadding(dp(10), 0, 0, 0);
        searchHeading.addView(text("Marketplace searches", 13, colorInk(), Typeface.BOLD));
        searchHeading.addView(space(3));
        searchHeading.addView(text("Live searches completed today", 11,
                colorSecondary(), Typeface.NORMAL));
        searchHeader.addView(searchHeading, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView todayBadge = pill("TODAY",
                darkMode ? 0xFF24403F : 0xFFD8F1EA,
                darkMode ? 0xFF91E5D2 : 0xFF138B76);
        searchHeader.addView(todayBadge);
        searchActivity.addView(searchHeader);
        searchActivity.addView(space(12));
        searchActivity.addView(text(searchesToday, 31, colorInk(), Typeface.BOLD));
        String lastSearch = adminDashboardStats == null
                ? (loadingAdminDashboardStats ? "Loading recent activity…" : "Activity data unavailable.")
                : adminDashboardStats.lastSuccessfulSearchAt == null
                ? "No successful live search yet."
                : "Last successful search: " + adminDashboardStats.lastSuccessfulSearchAt;
        searchActivity.addView(space(4));
        searchActivity.addView(text(lastSearch, 11, colorSecondary(), Typeface.NORMAL));
        searchActivity.setContentDescription("Marketplace searches today: " + searchesToday
                + ". " + lastSearch);
        page.addView(searchActivity);
        page.addView(space(10));

        LinearLayout engagementRow = horizontalRow();
        engagementRow.addView(adminActivityCard(
                        "Saved products",
                        adminDashboardStats == null ? "…" : String.valueOf(adminDashboardStats.savedProducts),
                        "Saved by users",
                        "♡",
                        darkMode ? 0xFFFF9DAF : 0xFFE45D79),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        engagementRow.addView(spaceWidth(10));
        engagementRow.addView(adminActivityCard(
                        "Price targets",
                        adminDashboardStats == null ? "…" : String.valueOf(adminDashboardStats.alertsSet),
                        "Currently set",
                        "⌖",
                        darkMode ? 0xFFFFCA72 : 0xFFD58A13),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(engagementRow);
        page.addView(space(18));
        page.addView(text("QUICK ACTIONS", 11, colorSecondary(), Typeface.BOLD));
        page.addView(space(9));
        TextView usersButton = primaryButton("Manage all users");
        usersButton.setOnClickListener(v -> openAdminUsers("ALL"));
        page.addView(usersButton);
        page.addView(space(9));
        TextView catalogButton = secondaryButton("Edit product catalog");
        catalogButton.setOnClickListener(v -> {
            activeTab = TAB_ADMIN_CATALOG;
            render();
        });
        page.addView(catalogButton);
        page.addView(space(20));
        scroll.addView(page);
        return scroll;
    }

    private void addAdminHeader(LinearLayout page, String title, String subtitle) {
        LinearLayout row = horizontalRow();
        row.addView(text(title, 24, colorInk(), Typeface.BOLD),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView badge = pill("ADMIN", darkMode ? 0xFF352F4A : 0xFFF1ECFF,
                darkMode ? 0xFFD3C5FF : 0xFF6741C7);
        badge.setGravity(Gravity.CENTER);
        row.addView(badge);
        page.addView(row);
        page.addView(space(5));
        page.addView(text(subtitle, 13, colorSecondary(), Typeface.NORMAL));
    }

    private View adminStatCard(String label, String value) {
        LinearLayout card = cardColumn();
        card.setPadding(dp(10), dp(12), dp(10), dp(12));
        card.addView(text(label, 9, colorSecondary(), Typeface.BOLD));
        card.addView(space(4));
        card.addView(text(value, 16, colorInk(), Typeface.BOLD));
        return card;
    }

    private View adminActivityCard(String label, String value, String detail,
                                   String symbol, int tint) {
        LinearLayout card = cardColumn();
        card.setBackground(outlinedRounded(colorSurface(), 18, colorLine()));
        LinearLayout header = horizontalRow();
        TextView icon = text(symbol, 17, tint, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(rounded(
                darkMode ? 0xFF263143 : 0xFFF2F4FA, 12));
        header.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));
        card.addView(header);
        card.addView(space(10));
        card.addView(text(value, 24, colorInk(), Typeface.BOLD));
        card.addView(space(3));
        card.addView(text(label, 12, colorInk(), Typeface.BOLD));
        card.addView(space(4));
        card.addView(text(detail, 10, colorSecondary(), Typeface.NORMAL));
        card.setContentDescription(label + ": " + value + ". " + detail);
        return card;
    }

    private View spaceWidth(int widthDp) {
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(dp(widthDp), 1));
        return gap;
    }

    private View buildAdminUsersPage() {
        if (!adminAccountsLoaded && !loadingAdminAccounts) loadAdminAccounts();
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        addAdminHeader(page, "User accounts", "Search accounts, filter roles, and manage access.");
        page.addView(space(14));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(colorInk());
        search.setHintTextColor(colorSecondary());
        search.setHint("Search by email or phone");
        search.setPadding(dp(14), 0, dp(12), 0);
        search.setBackground(outlinedRounded(colorSurface(), 14, colorLine()));
        if (!adminUserQuery.isEmpty()) search.setText(adminUserQuery);
        page.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        page.addView(space(10));

        HorizontalScrollView filters = new HorizontalScrollView(this);
        filters.setHorizontalScrollBarEnabled(false);
        LinearLayout filterRow = horizontalRow();
        String[][] roles = {{"ALL", "All"}, {"SHOPPER", "Shoppers"},
                {"RETAILER", "Retailers"}, {"ADMINISTRATOR", "Admins"}};
        for (String[] role : roles) {
            TextView chip = pill(role[1],
                    adminRoleFilter.equals(role[0]) ? accent : colorSurface(),
                    adminRoleFilter.equals(role[0]) ? Color.WHITE : colorSecondary());
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(12), 0, dp(12), 0);
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
            chipParams.rightMargin = dp(7);
            filterRow.addView(chip, chipParams);
            chip.setOnClickListener(v -> {
                adminRoleFilter = role[0];
                render();
            });
        }
        filters.addView(filterRow);
        page.addView(filters);
        page.addView(space(12));
        LinearLayout accountHolder = new LinearLayout(this);
        accountHolder.setOrientation(LinearLayout.VERTICAL);
        page.addView(accountHolder);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                adminUserQuery = value.toString();
                populateAdminUsers(accountHolder);
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
        populateAdminUsers(accountHolder);
        page.addView(space(20));
        scroll.addView(page);
        return scroll;
    }

    private void populateAdminUsers(LinearLayout holder) {
        holder.removeAllViews();
        if (loadingAdminAccounts && !adminAccountsLoaded) {
            holder.addView(emptyState("Loading accounts", "Fetching user accounts."));
            return;
        }
        if (adminAccountsError != null) {
            holder.addView(emptyState("Couldn't load accounts", adminAccountsError));
            TextView retry = secondaryButton("Retry");
            retry.setOnClickListener(v -> {
                adminAccountsLoaded = false;
                adminAccountsError = null;
                loadAdminAccounts();
            });
            holder.addView(space(8));
            holder.addView(retry);
            return;
        }
        String query = adminUserQuery.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (BackendApiClient.Account account : adminAccounts) {
            if (!"ALL".equals(adminRoleFilter)
                    && !account.role.name().equals(adminRoleFilter)) continue;
            String searchable = account.email + " " + (account.phoneNumber == null ? "" : account.phoneNumber);
            if (!searchable.toLowerCase(Locale.ROOT).contains(query)) continue;
            shown++;
            LinearLayout card = cardColumn();
            card.addView(text(account.email, 14, colorInk(), Typeface.BOLD));
            String detail = account.role.displayName + " · " + account.status;
            if (!TextUtils.isEmpty(account.phoneNumber)) detail += " · " + account.phoneNumber;
            card.addView(text(detail, 11,
                    "SUSPENDED".equals(account.status) ? 0xFFCF3E55 : colorSecondary(),
                    Typeface.NORMAL));
            TextView manage = secondaryButton("Manage account");
            manage.setOnClickListener(v -> showAccountActions(account));
            card.addView(space(8));
            card.addView(manage);
            holder.addView(card);
            holder.addView(space(8));
        }
        if (shown == 0) {
            holder.addView(emptyState("No matching accounts", "Try another email or role filter."));
        }
    }

    private void showAccountActions(BackendApiClient.Account account) {
        String statusAction = "SUSPENDED".equals(account.status) ? "Restore account" : "Suspend account";
        String[] actions = {"Change role", statusAction, "Reset password", "Delete account"};
        new AlertDialog.Builder(this)
                .setTitle(account.email)
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) showRoleEditor(account);
                    else if (which == 1) changeAccountStatus(account);
                    else if (which == 2) showAdminPasswordReset(account);
                    else confirmDeleteAccount(account);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void changeAccountStatus(BackendApiClient.Account account) {
        boolean suspend = !"SUSPENDED".equals(account.status);
        new AlertDialog.Builder(this)
                .setTitle(suspend ? "Suspend account?" : "Restore account?")
                .setMessage(suspend
                        ? "This account will no longer be able to sign in."
                        : "This account will be able to sign in again.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(suspend ? "Suspend" : "Restore", (dialog, which) ->
                        updateAdminAccount(account, () -> backendApi.updateAccountStatus(
                                accessToken, account.email, suspend ? "SUSPENDED" : "ACTIVE"),
                                suspend ? "Account suspended." : "Account restored."))
                .show();
    }

    private void confirmDeleteAccount(BackendApiClient.Account account) {
        new AlertDialog.Builder(this)
                .setTitle("Delete account?")
                .setMessage("Permanently delete " + account.email + "? This cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) ->
                        accountExecutor.execute(() -> {
                            IOException failure = null;
                            try {
                                backendApi.deleteAccount(accessToken, account.email);
                            } catch (IOException exception) {
                                failure = exception;
                            }
                            IOException deleteFailure = failure;
                            handler.post(() -> {
                                if (deleteFailure != null) {
                                    Log.e(TAG, "Unable to delete backend account.", deleteFailure);
                                    Toast.makeText(this, accountErrorMessage(deleteFailure),
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }
                                adminAccounts.removeIf(item -> item.email.equalsIgnoreCase(account.email));
                                adminAccountsLoaded = true;
                                render();
                                Toast.makeText(this, "Account deleted.", Toast.LENGTH_SHORT).show();
                            });
                        }))
                .show();
    }

    private interface AdminAccountUpdate {
        BackendApiClient.Account execute() throws IOException;
    }

    private void updateAdminAccount(
            BackendApiClient.Account previous,
            AdminAccountUpdate update,
            String successMessage
    ) {
        accountExecutor.execute(() -> {
            BackendApiClient.Account updated = null;
            IOException failure = null;
            try {
                updated = update.execute();
            } catch (IOException exception) {
                failure = exception;
            }
            BackendApiClient.Account result = updated;
            IOException operationFailure = failure;
            handler.post(() -> {
                if (operationFailure != null) {
                    Log.e(TAG, "Unable to update backend account.", operationFailure);
                    Toast.makeText(this, accountErrorMessage(operationFailure), Toast.LENGTH_LONG).show();
                    return;
                }
                for (int i = 0; i < adminAccounts.size(); i++) {
                    if (adminAccounts.get(i).email.equalsIgnoreCase(previous.email)) {
                        adminAccounts.set(i, result);
                        break;
                    }
                }
                render();
                Toast.makeText(this, successMessage, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void showAdminPasswordReset(BackendApiClient.Account account) {
        EditText password = catalogField("New password (8+ chars, upper/lower/number/symbol)", false);
        new AlertDialog.Builder(this)
                .setTitle("Reset password")
                .setView(password)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset", (dialog, which) -> {
                    String newPassword = password.getText().toString();
                    String validation = PasswordPolicy.validationMessage(newPassword);
                    if (validation != null) {
                        Toast.makeText(this, validation, Toast.LENGTH_LONG).show();
                        return;
                    }
                    accountExecutor.execute(() -> {
                        IOException failure = null;
                        try {
                            backendApi.resetAccountPassword(accessToken, account.email, newPassword);
                        } catch (IOException exception) {
                            failure = exception;
                        }
                        IOException resetFailure = failure;
                        handler.post(() -> {
                            if (resetFailure != null) {
                                Log.e(TAG, "Unable to reset account password.", resetFailure);
                                Toast.makeText(this, accountErrorMessage(resetFailure),
                                        Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(this, "Password reset successfully.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .show();
    }

    private View buildAdminCatalogPage() {
        if (!adminCatalogLoaded && !loadingAdminCatalog) loadAdminCatalog();
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();
        addAdminHeader(page, "Product catalog", "Register, correct, or remove catalog entries.");
        page.addView(space(16));

        LinearLayout summary = cardColumn();
        summary.setBackground(outlinedRounded(
                darkMode ? 0xFF202C43 : 0xFFEEF2FF, 20,
                darkMode ? 0xFF33435F : 0xFFDCE4FF));
        summary.addView(text("CATALOG OVERVIEW", 10,
                darkMode ? 0xFFB7C8FF : 0xFF4A5FC5, Typeface.BOLD));
        summary.addView(space(7));
        summary.addView(text(String.valueOf(adminCatalogProducts.size()), 30,
                colorInk(), Typeface.BOLD));
        summary.addView(space(3));
        summary.addView(text(adminCatalogProducts.size() == 1
                        ? "registered product"
                        : "registered products",
                12, colorSecondary(), Typeface.NORMAL));
        page.addView(summary);
        page.addView(space(12));

        TextView addProduct = primaryButton("Register a product");
        addProduct.setOnClickListener(v -> showRegisterProductDialog(null));
        page.addView(addProduct);
        page.addView(space(16));
        if (adminCatalogError != null) {
            page.addView(emptyState("Couldn't load product catalog", adminCatalogError));
            TextView retry = secondaryButton("Retry");
            retry.setOnClickListener(v -> {
                adminCatalogError = null;
                loadAdminCatalog();
            });
            page.addView(space(8));
            page.addView(retry);
        } else if (loadingAdminCatalog && !adminCatalogLoaded) {
            page.addView(emptyState("Loading product catalog", "Fetching registered products."));
        } else if (adminCatalogProducts.isEmpty()) {
            page.addView(emptyState("No products registered", "Add products to make them discoverable."));
        } else {
            EditText catalogSearch = new EditText(this);
            catalogSearch.setSingleLine(true);
            catalogSearch.setTextSize(14);
            catalogSearch.setTextColor(colorInk());
            catalogSearch.setHintTextColor(colorSecondary());
            catalogSearch.setHint("Search catalog");
            catalogSearch.setPadding(dp(14), 0, dp(12), 0);
            catalogSearch.setBackground(outlinedRounded(colorSurface(), 14, colorLine()));
            page.addView(catalogSearch,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
            page.addView(space(10));

            LinearLayout catalogHolder = new LinearLayout(this);
            catalogHolder.setOrientation(LinearLayout.VERTICAL);
            page.addView(catalogHolder);

            catalogSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence value, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence value, int start, int before, int count) {
                    populateAdminCatalog(catalogHolder, value.toString());
                }

                @Override
                public void afterTextChanged(Editable value) {
                }
            });
            populateAdminCatalog(catalogHolder, "");
        }
        page.addView(space(20));
        scroll.addView(page);
        return scroll;
    }

    private void populateAdminCatalog(LinearLayout holder, String query) {
        holder.removeAllViews();
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (CatalogProduct product : adminCatalogProducts) {
            String searchable = (product.name + " " + product.brand + " " + product.model
                    + " " + (product.variant == null ? "" : product.variant)
                    + " " + product.categoryLabel()).toLowerCase(Locale.ROOT);
            if (!normalizedQuery.isEmpty() && !searchable.contains(normalizedQuery)) continue;
            shown++;
            LinearLayout card = cardColumn();
                card.setPadding(dp(12), dp(12), dp(12), dp(12));
                card.setForeground(rippleForeground(19));
                LinearLayout row = horizontalRow();
                FrameLayout thumbnail = new FrameLayout(this);
                thumbnail.setBackground(rounded(
                        darkMode ? 0xFF202C3B : 0xFFEFF3FB, 14));
                thumbnail.setClipToOutline(true);
                TextView icon = text(catalogCategoryIcon(product.category), 22,
                        accent, Typeface.BOLD);
                icon.setGravity(Gravity.CENTER);
                thumbnail.addView(icon, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                if (!TextUtils.isEmpty(product.imageUrl)) {
                    ImageView image = new ImageView(this);
                    image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    image.setTag(product.imageUrl);
                    thumbnail.addView(image, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
                    loadPhoto(product.imageUrl, image);
                }
                row.addView(thumbnail,
                        new LinearLayout.LayoutParams(dp(62), dp(62)));

                LinearLayout copy = new LinearLayout(this);
                copy.setOrientation(LinearLayout.VERTICAL);
                copy.setPadding(dp(12), dp(1), dp(4), dp(1));
                copy.addView(text(product.name, 14, colorInk(), Typeface.BOLD));
                copy.addView(space(4));
                String detail = product.brand + " " + product.model;
                if (!TextUtils.isEmpty(product.variant)) detail += " · " + product.variant;
                copy.addView(text(detail, 11, colorSecondary(), Typeface.NORMAL));
                copy.addView(space(6));
                copy.addView(pill(product.categoryLabel(),
                        darkMode ? 0xFF26364B : 0xFFEAF0FF,
                        darkMode ? 0xFFB7C8FF : 0xFF4A66C7));
                copy.addView(space(5));
                copy.addView(pill(product.enabled ? "Enabled" : "Disabled",
                        product.enabled
                                ? (darkMode ? 0xFF24403F : 0xFFD8F1EA)
                                : (darkMode ? 0xFF4A3540 : 0xFFFFE8EC),
                        product.enabled
                                ? (darkMode ? 0xFF91E5D2 : 0xFF138B76)
                                : (darkMode ? 0xFFFFA6B5 : 0xFFCF3E55)));
                row.addView(copy, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                card.addView(row);
                card.addView(space(10));
                LinearLayout actions = horizontalRow();
                TextView edit = secondaryButton("Edit");
                edit.setOnClickListener(v -> showRegisterProductDialog(product));
                TextView statusAction = secondaryButton(product.enabled ? "Disable" : "Enable");
                statusAction.setOnClickListener(v -> confirmCatalogStatusChange(product));
                statusAction.setTextColor(product.enabled ? 0xFFCF3E55 : 0xFF138B76);
                LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, dp(42), 1);
                actions.addView(edit, actionParams);
                LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(0, dp(42), 1);
                statusParams.leftMargin = dp(8);
                actions.addView(statusAction, statusParams);
                card.addView(actions);
                holder.addView(card);
                holder.addView(space(10));
        }
        if (shown == 0) {
            holder.addView(emptyState("No matching products",
                    "Try another product name, brand, model, or category."));
        }
    }

    private void confirmCatalogStatusChange(CatalogProduct product) {
        boolean disabling = product.enabled;
        new AlertDialog.Builder(this)
                .setTitle(disabling ? "Disable product?" : "Enable product?")
                .setMessage(disabling
                        ? product.name + " will remain saved but will no longer appear in shopper searches."
                        : product.name + " will become visible again in shopper searches.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(disabling ? "Disable" : "Enable", (dialog, which) ->
                        productExecutor.execute(() -> {
                            IOException failure = null;
                            CatalogProduct updated = null;
                            try {
                                updated = backendApi.setCatalogProductEnabled(
                                        accessToken, product.id, !disabling);
                            } catch (IOException exception) {
                                failure = exception;
                            }
                            IOException deleteFailure = failure;
                            CatalogProduct updatedProduct = updated;
                            handler.post(() -> {
                                if (deleteFailure != null) {
                                    Log.e(TAG, "Unable to change catalog product status.", deleteFailure);
                                    Toast.makeText(this, accountErrorMessage(deleteFailure),
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }
                                for (int i = 0; i < adminCatalogProducts.size(); i++) {
                                    if (adminCatalogProducts.get(i).id.equals(product.id)) {
                                        adminCatalogProducts.set(i, updatedProduct);
                                        break;
                                    }
                                }
                                render();
                                loadProductCatalog();
                                Toast.makeText(this,
                                        disabling ? "Product disabled." : "Product enabled.",
                                        Toast.LENGTH_SHORT).show();
                            });
                        }))
                .show();
    }

    private void showRegisterProductDialog(CatalogProduct editingProduct) {
        ScrollView formScroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(12), dp(24), dp(8));

        EditText nameInput = catalogField("Product name", false);
        EditText brandInput = catalogField("Brand", false);
        EditText modelInput = catalogField("Model", false);
        EditText variantInput = catalogField("Variant (optional, e.g. 128GB)", false);
        EditText barcodeInput = catalogField("Barcode (optional)", false);
        EditText imageInput = catalogField("Product image URL (optional)", false);
        EditText descriptionInput = catalogField("Description (optional)", true);
        Spinner categoryInput = new Spinner(this);
        String[] categoryLabels = {"Phones", "Laptops", "Headphones", "Tablets", "Cameras"};
        String[] categoryValues = {"PHONE", "LAPTOP", "HEADPHONES", "TABLET", "CAMERA"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, categoryLabels);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryInput.setAdapter(categoryAdapter);
        if (editingProduct != null) {
            nameInput.setText(editingProduct.name);
            brandInput.setText(editingProduct.brand);
            modelInput.setText(editingProduct.model);
            variantInput.setText(editingProduct.variant == null ? "" : editingProduct.variant);
            barcodeInput.setText(editingProduct.barcode == null ? "" : editingProduct.barcode);
            imageInput.setText(editingProduct.imageUrl == null ? "" : editingProduct.imageUrl);
            descriptionInput.setText(editingProduct.description == null ? "" : editingProduct.description);
            for (int i = 0; i < categoryValues.length; i++) {
                if (categoryValues[i].equals(editingProduct.category)) {
                    categoryInput.setSelection(i);
                    break;
                }
            }
        }
        form.addView(categoryInput);
        form.addView(nameInput);
        form.addView(brandInput);
        form.addView(modelInput);
        form.addView(variantInput);
        form.addView(barcodeInput);
        form.addView(imageInput);
        form.addView(descriptionInput);
        formScroll.addView(form);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editingProduct == null ? "Register product" : "Edit product")
                .setView(formScroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(editingProduct == null ? "Add to catalog" : "Save changes", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String name = nameInput.getText().toString().trim();
                    String brand = brandInput.getText().toString().trim();
                    String model = modelInput.getText().toString().trim();
                    if (name.isEmpty()) {
                        nameInput.setError("Enter the product name.");
                        return;
                    }
                    if (brand.isEmpty()) {
                        brandInput.setError("Enter the brand.");
                        return;
                    }
                    if (model.isEmpty()) {
                        modelInput.setError("Enter the model.");
                        return;
                    }

                    String category = categoryValues[categoryInput.getSelectedItemPosition()];
                    String variant = variantInput.getText().toString().trim();
                    String barcode = barcodeInput.getText().toString().trim();
                    String imageUrl = imageInput.getText().toString().trim();
                    String description = descriptionInput.getText().toString().trim();
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    accountExecutor.execute(() -> {
                        CatalogProduct saved = null;
                        IOException failure = null;
                        try {
                            if (editingProduct == null) {
                                saved = backendApi.registerCatalogProduct(accessToken, name, category,
                                        brand, model, variant, barcode, imageUrl, description);
                            } else {
                                saved = backendApi.updateCatalogProduct(accessToken, editingProduct.id,
                                        name, category, brand, model, variant, barcode, imageUrl, description);
                            }
                        } catch (IOException exception) {
                            failure = exception;
                        }
                        CatalogProduct savedProduct = saved;
                        IOException saveFailure = failure;
                        handler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (saveFailure != null) {
                                Log.e(TAG, "Unable to save catalog product.", saveFailure);
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                Toast.makeText(this, accountErrorMessage(saveFailure),
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            if (editingProduct == null) {
                                adminCatalogProducts.add(savedProduct);
                            } else {
                                for (int i = 0; i < adminCatalogProducts.size(); i++) {
                                    if (adminCatalogProducts.get(i).id.equals(editingProduct.id)) {
                                        adminCatalogProducts.set(i, savedProduct);
                                        break;
                                    }
                                }
                            }
                            adminCatalogLoaded = true;
                            adminCatalogError = null;
                            dialog.dismiss();
                            render();
                            loadProductCatalog();
                            Toast.makeText(this, editingProduct == null
                                            ? "Product added to the catalog."
                                            : "Product updated.",
                                    Toast.LENGTH_SHORT).show();
                        });
                    });
                }));
        dialog.show();
    }

    private EditText catalogField(String hint, boolean multiline) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setSingleLine(!multiline);
        if (multiline) {
            field.setMinLines(2);
            field.setGravity(Gravity.TOP | Gravity.START);
        }
        return field;
    }

    private void showRoleEditor(BackendApiClient.Account account) {
        UserRole[] roles = UserRole.values();
        String[] roleNames = new String[roles.length];
        int selectedIndex = 0;
        for (int i = 0; i < roles.length; i++) {
            roleNames[i] = roles[i].displayName;
            if (roles[i] == account.role) selectedIndex = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Assign role")
                .setSingleChoiceItems(roleNames, selectedIndex, (dialog, which) -> {
                    UserRole newRole = roles[which];
                    dialog.dismiss();
                    accountExecutor.execute(() -> {
                        BackendApiClient.Account updatedAccount = null;
                        IOException failure = null;
                        try {
                            updatedAccount = backendApi.updateRole(accessToken, account.email, newRole);
                        } catch (IOException exception) {
                            failure = exception;
                        }
                        BackendApiClient.Account result = updatedAccount;
                        IOException updateFailure = failure;
                        handler.post(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (updateFailure != null) {
                                Log.e(TAG, "Unable to update backend account role.", updateFailure);
                                Toast.makeText(this, accountErrorMessage(updateFailure),
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            for (int i = 0; i < adminAccounts.size(); i++) {
                                if (adminAccounts.get(i).email.equalsIgnoreCase(account.email)) {
                                    adminAccounts.set(i, result);
                                    break;
                                }
                            }
                            String currentEmail = preferences.getString(ACCOUNT_EMAIL_KEY, null);
                            if (account.email.equalsIgnoreCase(currentEmail)) {
                                signedInRole = result.role;
                                if (newRole != UserRole.ADMINISTRATOR && isAdminTab()) {
                                    activeTab = TAB_PROFILE;
                                }
                            }
                            render();
                            Toast.makeText(this,
                                    account.email + " is now " + newRole.displayName + ".",
                                    Toast.LENGTH_SHORT).show();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private View buildProductPage(PriceProduct product) {
        if (product.live) return buildLiveProductPage(product);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();

        LinearLayout header = horizontalRow();
        TextView back = text("BACK", 12, accent, Typeface.BOLD);
        back.setOnClickListener(v -> {
            selectedProduct = null;
            render();
        });
        header.addView(back, new LinearLayout.LayoutParams(0, dp(28), 1));
        TextView sample = pill("SAMPLE DATA", darkMode ? 0xFF293444 : 0xFFEDF1F7, colorSecondary());
        header.addView(sample);
        page.addView(header);
        page.addView(space(12));

        FrameLayout photo = new FrameLayout(this);
        photo.setBackground(rounded(darkMode ? 0xFF263552 : 0xFFE7ECF5, 23));
        photo.setClipToOutline(true);
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.addView(image, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        loadPhoto(product.imageUrl, image);
        View shade = new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x11000000, 0x990B1424}));
        photo.addView(shade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView category = pill(product.category.toUpperCase(Locale.ROOT), 0xBBFFFFFF, 0xFF263552);
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        badgeParams.setMargins(dp(14), dp(14), 0, 0);
        photo.addView(category, badgeParams);
        photo.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));
        page.addView(photo);
        page.addView(space(16));

        page.addView(text(product.name, 23, colorInk(), Typeface.BOLD));
        page.addView(space(4));
        page.addView(text("Matched to the closest demo catalog item", 12, colorSecondary(), Typeface.NORMAL));
        page.addView(space(15));

        LinearLayout priceCard = cardColumn();
        LinearLayout priceRow = horizontalRow();
        LinearLayout priceCopy = new LinearLayout(this);
        priceCopy.setOrientation(LinearLayout.VERTICAL);
        priceCopy.addView(text("LOWEST SAMPLE OFFER", 10, colorSecondary(), Typeface.BOLD));
        priceCopy.addView(space(3));
        priceCopy.addView(text(formatUsd(product.priceUsd), 27, colorInk(), Typeface.BOLD));
        priceCopy.addView(text(formatRwfEquivalent(product.priceUsd, "USD"),
                13, colorSecondary(), Typeface.NORMAL));
        priceCopy.addView(text("Amazon Marketplace · sample quote", 12, colorSecondary(), Typeface.NORMAL));
        priceRow.addView(priceCopy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView score = text(product.dealScore() + "\nDEAL", 12, Color.WHITE, Typeface.BOLD);
        score.setGravity(Gravity.CENTER);
        score.setBackground(rounded(product.dealScore() >= 75 ? mint : accent, 18));
        score.setContentDescription("Illustrative deal score " + product.dealScore() + " out of 100");
        priceRow.addView(score, new LinearLayout.LayoutParams(dp(68), dp(68)));
        priceCard.addView(priceRow);
        priceCard.addView(divider());
        priceCard.addView(text("Estimated delivered total", 12, colorSecondary(), Typeface.NORMAL));
        priceCard.addView(space(2));
        priceCard.addView(text(formatRwf(product.estimatedTotalRwf(PriceCatalog.SAMPLE_USD_TO_RWF)),
                22, colorInk(), Typeface.BOLD));
        priceCard.addView(text("Includes sample shipping + illustrative FX; import duties and local taxes are not included.",
                11, colorSecondary(), Typeface.NORMAL));
        page.addView(priceCard);
        page.addView(space(12));

        TextView searchLive = primaryButton("Search live offers");
        searchLive.setOnClickListener(v -> openSearch(product.name));
        page.addView(searchLive);
        page.addView(space(18));

        if (product.hasInflatedDiscountClaim()) {
            LinearLayout warning = cardColumn();
            warning.setBackground(outlinedRounded(darkMode ? 0xFF382A1B : 0xFFFFF8E8, 18,
                    darkMode ? 0xFF58462A : 0xFFFFE7B2));
            warning.addView(text("⚠  Discount needs context", 14, darkMode ? 0xFFFFD27A : 0xFF8C5A00, Typeface.BOLD));
            warning.addView(space(5));
            warning.addView(text("The claimed list price is noticeably above this item's illustrative usual price. Treat the advertised saving cautiously.",
                    12, darkMode ? 0xFFD8C9A6 : 0xFF715B35, Typeface.NORMAL));
            page.addView(warning);
            page.addView(space(13));
        }

        LinearLayout trendCard = cardColumn();
        LinearLayout trendHeader = horizontalRow();
        trendHeader.addView(text("Price history", 18, colorInk(), Typeface.BOLD),
                new LinearLayout.LayoutParams(0, dp(27), 1));
        trendHeader.addView(text("TREND", 10, accent, Typeface.BOLD));
        trendCard.addView(trendHeader);
        trendCard.addView(space(3));
        trendCard.addView(text("Illustrative movement · not live history", 11, colorSecondary(), Typeface.NORMAL));
        trendCard.addView(space(12));
        LinearLayout rangeRow = horizontalRow();
        for (int days : new int[]{7, 30, 90}) {
            final int range = days;
            TextView choice = pill(days + "D",
                    chartRange == days ? accent : (darkMode ? 0xFF202C3B : 0xFFF1F4F8),
                    chartRange == days ? Color.WHITE : colorSecondary());
            choice.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rangeParams = new LinearLayout.LayoutParams(dp(48), dp(32));
            rangeParams.rightMargin = dp(8);
            rangeRow.addView(choice, rangeParams);
            choice.setOnClickListener(v -> {
                chartRange = range;
                render();
            });
        }
        trendCard.addView(rangeRow);
        trendCard.addView(space(6));
        trendCard.addView(new PriceTrendChart(this, historyFor(product, chartRange), darkMode, accent),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(154)));
        trendCard.addView(space(4));
        LinearLayout lowHigh = horizontalRow();
        lowHigh.addView(text("Demo low  " + formatUsd(product.lowUsd), 11, colorSecondary(), Typeface.NORMAL),
                new LinearLayout.LayoutParams(0, dp(18), 1));
        lowHigh.addView(text("Usual avg  " + formatUsd(product.averageUsd), 11, colorSecondary(), Typeface.NORMAL));
        trendCard.addView(lowHigh);
        page.addView(trendCard);
        page.addView(space(13));

        LinearLayout forecast = cardColumn();
        forecast.setBackground(outlinedRounded(darkMode ? 0xFF162B31 : 0xFFEAF8F4, 18,
                darkMode ? 0xFF25463F : 0xFFCDEFE3));
        forecast.addView(text("BEST TIME TO BUY · DEMO INSIGHT", 10, mint, Typeface.BOLD));
        forecast.addView(space(6));
        forecast.addView(text(forecastMessage(product), 14, colorInk(), Typeface.BOLD));
        forecast.addView(space(3));
        forecast.addView(text("A simple trend signal from sample points, not a guarantee or live forecast.",
                11, colorSecondary(), Typeface.NORMAL));
        page.addView(forecast);
        page.addView(space(14));

        LinearLayout store = cardColumn();
        LinearLayout storeRow = horizontalRow();
        TextView storeLogo = text("a", 26, Color.WHITE, Typeface.BOLD);
        storeLogo.setGravity(Gravity.CENTER);
        storeLogo.setBackground(rounded(0xFF202B3C, 16));
        storeRow.addView(storeLogo, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout storeText = new LinearLayout(this);
        storeText.setOrientation(LinearLayout.VERTICAL);
        storeText.setPadding(dp(12), dp(4), 0, 0);
        storeText.addView(text("Amazon.com", 14, colorInk(), Typeface.BOLD));
        storeText.addView(text("Sample offer  ·  Seller ★ " + String.format(Locale.US, "%.1f", product.sellerRating),
                11, colorSecondary(), Typeface.NORMAL));
        storeRow.addView(storeText, new LinearLayout.LayoutParams(0, dp(48), 1));
        TextView shop = text("OPEN", 10, accent, Typeface.BOLD);
        shop.setGravity(Gravity.CENTER);
        shop.setContentDescription("Open Amazon product search");
        storeRow.addView(shop, new LinearLayout.LayoutParams(dp(36), dp(48)));
        store.addView(storeRow);
        store.addView(space(9));
        store.addView(text("Marketplace product prices and seller availability are demo examples, not current Amazon offers.",
                11, colorSecondary(), Typeface.NORMAL));
        store.setOnClickListener(v -> openAmazonSearch(product));
        page.addView(store);
        page.addView(space(22));

        TextView footer = text("Photos via Unsplash · Import estimate excludes duties and local taxes.",
                10, colorSecondary(), Typeface.NORMAL);
        page.addView(footer);
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private View buildLiveProductPage(PriceProduct product) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = pageColumn();

        TextView back = text("BACK", 12, accent, Typeface.BOLD);
        back.setOnClickListener(v -> {
            selectedProduct = null;
            render();
        });
        page.addView(back);
        page.addView(space(12));

        if (product.imageUrl != null) {
            FrameLayout photo = new FrameLayout(this);
            photo.setBackground(rounded(darkMode ? 0xFF263552 : 0xFFE7ECF5, 23));
            photo.setClipToOutline(true);
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.addView(image, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            loadPhoto(product.imageUrl, image);
            page.addView(photo, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));
            page.addView(space(16));
        }

        page.addView(text(product.name, 22, colorInk(), Typeface.BOLD));
        page.addView(space(12));
        LinearLayout listing = cardColumn();
        listing.addView(text("CURRENT MARKETPLACE LISTING", 10, colorSecondary(), Typeface.BOLD));
        listing.addView(space(7));
        listing.addView(text(formatMoney(product.priceUsd, product.currency),
                26, colorInk(), Typeface.BOLD));
        String priceRwfEquivalent = formatRwfEquivalent(product.priceUsd, product.currency);
        if (priceRwfEquivalent != null) {
            listing.addView(text(priceRwfEquivalent, 14, colorSecondary(), Typeface.NORMAL));
            listing.addView(text("Illustrative rate: 1 USD = "
                            + formatRwf(PriceCatalog.SAMPLE_USD_TO_RWF)
                            + "; actual exchange rates vary.",
                    11, colorSecondary(), Typeface.NORMAL));
        }
        listing.addView(space(4));
        listing.addView(text(product.source + " · " + safeListingText(product.condition, "Condition not supplied"),
                12, colorSecondary(), Typeface.NORMAL));
        if (product.seller != null) {
            listing.addView(space(4));
            listing.addView(text("Seller: " + product.seller, 12, colorSecondary(), Typeface.NORMAL));
        }
        if (product.shippingPrice != null && product.shippingCurrency != null) {
            listing.addView(space(8));
            String shippingRwfEquivalent = formatRwfEquivalent(
                    product.shippingPrice, product.shippingCurrency);
            listing.addView(text("Marketplace shipping: "
                    + formatMoney(product.shippingPrice, product.shippingCurrency)
                    + (shippingRwfEquivalent == null ? "" : " · " + shippingRwfEquivalent),
                    13, colorInk(), Typeface.NORMAL));
        } else {
            listing.addView(space(8));
            listing.addView(text("Marketplace shipping to Rwanda was not provided.",
                    12, colorSecondary(), Typeface.NORMAL));
        }
        listing.addView(space(8));
        listing.addView(text(product.lastCheckedAt == null
                        ? "Last checked time not supplied."
                        : "Checked " + product.lastCheckedAt,
                11, colorSecondary(), Typeface.NORMAL));
        page.addView(listing);
        page.addView(space(12));

        LinearLayout costNote = cardColumn();
        costNote.addView(text("Rwanda delivered cost not yet verified", 15,
                colorInk(), Typeface.BOLD));
        costNote.addView(space(5));
        costNote.addView(text("This is the marketplace listing price, not a Kigali checkout total. "
                        + "A trustworthy delivered estimate needs Rwanda-bound freight, product customs "
                        + "classification, applicable duties/taxes, and a current exchange rate. "
                        + "Those inputs are not configured, so the app will not invent a total.",
                12, colorSecondary(), Typeface.NORMAL));
        page.addView(costNote);
        page.addView(space(12));

        LinearLayout actions = horizontalRow();
        TextView watch = secondaryButton(isWatched(product) ? "✓  Saved" : "♡  Save");
        watch.setOnClickListener(v -> {
            toggleWatched(product);
            render();
        });
        TextView alert = primaryButton("Set price target");
        alert.setOnClickListener(v -> showAlertDialog(product));
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, dp(49), 1);
        actions.addView(watch, actionParams);
        LinearLayout.LayoutParams alertParams = new LinearLayout.LayoutParams(0, dp(49), 1);
        alertParams.leftMargin = dp(9);
        actions.addView(alert, alertParams);
        page.addView(actions);
        page.addView(space(12));

        TextView shop = primaryButton("Open listing");
        shop.setOnClickListener(v -> openListing(product));
        page.addView(shop);
        page.addView(space(14));
        page.addView(text("Prices and availability can change; confirm shipping, taxes, and final price with the seller before buying.",
                11, colorSecondary(), Typeface.NORMAL));
        page.addView(space(22));
        scroll.addView(page);
        return scroll;
    }

    private View buildProductCard(PriceProduct product, boolean showWatchAction) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setPadding(dp(14), dp(13), dp(13), dp(13));
        card.setBackground(outlinedRounded(colorSurface(), 18, colorLine()));
        card.setForeground(new RippleDrawable(
                ColorStateList.valueOf(darkMode ? 0x446F93FF : 0x33315DF5),
                null,
                rounded(Color.WHITE, 18)));
        card.setElevation(dp(2));

        FrameLayout thumbnail = new FrameLayout(this);
        thumbnail.setBackground(rounded(darkMode ? 0xFF202C3B : 0xFFEFF3FB, 14));
        thumbnail.setClipToOutline(true);
        TextView icon = text(product.icon, 24, accent, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        thumbnail.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (!TextUtils.isEmpty(product.imageUrl)) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setContentDescription(product.name);
            image.setTag(product.imageUrl);
            thumbnail.addView(image, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            loadPhoto(product.imageUrl, image);
        }
        card.addView(thumbnail, new LinearLayout.LayoutParams(dp(58), dp(58)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12), dp(2), dp(6), dp(2));
        TextView name = text(product.name, 13, colorInk(), Typeface.BOLD);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(name);
        copy.addView(space(4));
        copy.addView(text(product.category + "  ·  " + (product.live ? product.source + " live listing" : "demo offer"),
                11, colorSecondary(), Typeface.NORMAL));
        copy.addView(space(5));
        copy.addView(text(product.live ? formatMoney(product.priceUsd, product.currency)
                        : formatUsd(product.priceUsd) + "   " + product.dealScore() + " deal score",
                12, mint, Typeface.BOLD));
        String priceRwfEquivalent = formatRwfEquivalent(product.priceUsd,
                product.live ? product.currency : "USD");
        if (priceRwfEquivalent != null) {
            copy.addView(text(priceRwfEquivalent, 11, colorSecondary(), Typeface.NORMAL));
        }
        card.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (showWatchAction) {
            TextView save = text(isWatched(product) ? "♥" : "♡", 21,
                    isWatched(product) ? accent : colorSecondary(), Typeface.NORMAL);
            save.setGravity(Gravity.CENTER);
            save.setContentDescription(isWatched(product) ? "Remove from watchlist" : "Save to watchlist");
            save.setOnClickListener(v -> {
                toggleWatched(product);
                render();
            });
            card.addView(save, new LinearLayout.LayoutParams(dp(35), dp(44)));
        }
        card.setOnClickListener(v -> openProduct(product));
        card.setContentDescription(product.name + ", price "
                + formatMoney(product.priceUsd, product.currency));
        return card;
    }

    private View buildTrustNote() {
        LinearLayout note = new LinearLayout(this);
        note.setGravity(Gravity.CENTER_VERTICAL);
        note.setPadding(dp(13), dp(12), dp(13), dp(12));
        note.setBackground(rounded(darkMode ? 0xFF192635 : 0xFFEBF2FF, 15));
        TextView icon = text("i", 15, accent, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(rounded(colorSurface(), 14));
        note.addView(icon, new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView copy = text("Live listing prices · Rwanda delivery and tax totals need verification.",
                11, colorSecondary(), Typeface.NORMAL);
        copy.setPadding(dp(10), 0, 0, 0);
        note.addView(copy);
        return note;
    }

    private View emptyState(String title, String subtitle) {
        LinearLayout card = cardColumn();
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(22), dp(27), dp(22), dp(27));
        TextView symbol = text("⌕", 30, accent, Typeface.NORMAL);
        card.addView(symbol);
        card.addView(space(8));
        card.addView(text(title, 17, colorInk(), Typeface.BOLD));
        card.addView(space(5));
        TextView detail = text(subtitle, 13, colorSecondary(), Typeface.NORMAL);
        detail.setGravity(Gravity.CENTER);
        card.addView(detail);
        return card;
    }

    private View settingRow(String icon, String title, String value, Runnable action) {
        LinearLayout row = horizontalRow();
        row.setPadding(0, dp(13), 0, dp(13));
        TextView symbol = text(icon, 19, accent, Typeface.BOLD);
        row.addView(symbol, new LinearLayout.LayoutParams(dp(34), dp(36)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.addView(text(title, 14, colorInk(), Typeface.BOLD));
        copy.addView(text(value, 11, colorSecondary(), Typeface.NORMAL));
        row.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = text("", 22, colorSecondary(), Typeface.NORMAL);
        row.addView(arrow);
        row.setOnClickListener(v -> action.run());
        return row;
    }

    private View divider() {
        View divider = new View(this);
        divider.setBackgroundColor(colorLine());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        params.topMargin = dp(12);
        params.bottomMargin = dp(12);
        divider.setLayoutParams(params);
        return divider;
    }

    private LinearLayout pageColumn() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(20), dp(20), dp(8));
        page.setBackgroundColor(colorBackground());
        return page;
    }

    private void openAdminUsers(String roleFilter) {
        adminRoleFilter = roleFilter;
        adminUserQuery = "";
        activeTab = TAB_ADMIN_USERS;
        render();
    }

    private View adminUserStatCard(
            String label, String value, String description, String roleFilter, int accentColor
    ) {
        LinearLayout card = cardColumn();
        card.setBackground(outlinedRounded(colorSurface(), 18, colorLine()));
        card.setForeground(rippleForeground(18));
        card.setFocusable(true);
        TextView marker = text("●", 10, accentColor, Typeface.BOLD);
        card.addView(marker);
        card.addView(space(7));
        TextView count = text(value, 25, colorInk(), Typeface.BOLD);
        count.setContentDescription(label + ": " + value);
        card.addView(count);
        card.addView(space(3));
        card.addView(text(label, 13, colorInk(), Typeface.BOLD));
        card.addView(space(5));
        TextView action = text("View accounts", 10, accentColor, Typeface.BOLD);
        card.addView(action);
        card.setContentDescription(description + ", " + value + " accounts");
        card.setOnClickListener(v -> openAdminUsers(roleFilter));
        return card;
    }

    private View buildAnimatedDevices() {
        FrameLayout scene = new FrameLayout(this);
        scene.setBackground(rounded(0xFF202C47, 24));
        scene.setClipToOutline(true);
        scene.setContentDescription("Cute animated showcase of twelve electronic devices");
        scene.setFocusable(true);

        deviceImage = new ImageView(this);
        deviceImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        deviceImage.setContentDescription(DASHBOARD_DEVICES[deviceIndex][0]);
        scene.addView(deviceImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View imageScrim = new View(this);
        GradientDrawable scrim = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x000B1424, 0xAA0B1424});
        imageScrim.setBackground(scrim);
        FrameLayout.LayoutParams scrimParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(104), Gravity.BOTTOM);
        scene.addView(imageScrim, scrimParams);

        deviceName = text("", 17, Color.WHITE, Typeface.BOLD);
        deviceName.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams nameParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        nameParams.leftMargin = dp(16);
        nameParams.rightMargin = dp(16);
        nameParams.bottomMargin = dp(8);
        scene.addView(deviceName, nameParams);

        deviceIndex %= DASHBOARD_DEVICES.length;
        showDashboardDevice(deviceIndex);
        scene.setOnClickListener(v -> showNextDashboardDevice());
        scene.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
                return true;
            }
            return true;
        });

        scene.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(274)));
        return scene;
    }

    private void showDashboardDevice(int index) {
        if (deviceImage == null || deviceName == null) return;
        deviceIndex = (index + DASHBOARD_DEVICES.length) % DASHBOARD_DEVICES.length;
        String[] device = DASHBOARD_DEVICES[deviceIndex];
        deviceImage.setContentDescription(device[0]);
        deviceImage.setImageDrawable(null);
        deviceImage.setTag(device[1]);
        loadPhoto(device[1], deviceImage);
        deviceName.setText(device[0]);
    }

    private void showNextDashboardDevice() {
        if (deviceImage == null || deviceName == null || deviceTransitionRunning) return;
        deviceTransitionRunning = true;
        int generation = deviceAnimationGeneration;
        ObjectAnimator exit = ObjectAnimator.ofFloat(
                deviceImage, View.TRANSLATION_X, 0f, -dp(32));
        exit.setDuration(220);
        exit.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (generation != deviceAnimationGeneration) return;
                if (deviceImage == null || deviceName == null) {
                    deviceTransitionRunning = false;
                    return;
                }
                showDashboardDevice(deviceIndex + 1);
                deviceImage.setTranslationX(dp(32));
                deviceImage.setAlpha(0f);
                deviceName.setAlpha(0f);
                ObjectAnimator enter = ObjectAnimator.ofFloat(
                        deviceImage, View.TRANSLATION_X, dp(32), 0f);
                enter.setDuration(300);
                enter.addUpdateListener(value -> {
                    float fraction = (float) value.getAnimatedFraction();
                    if (deviceImage != null) deviceImage.setAlpha(fraction);
                    if (deviceName != null) deviceName.setAlpha(fraction);
                });
                enter.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (generation == deviceAnimationGeneration) {
                            deviceTransitionRunning = false;
                        }
                    }
                });
                deviceTransitionAnimator = enter;
                enter.start();
            }
        });
        deviceTransitionAnimator = exit;
        exit.start();
    }

    private void startDashboardAnimations() {
        stopDashboardAnimations();
        if (!activityResumed || deviceImage == null) return;
        deviceCycleTask = new Runnable() {
            @Override
            public void run() {
                if (!activityResumed || deviceImage == null) {
                    deviceCycleTask = null;
                    return;
                }
                showNextDashboardDevice();
                handler.postDelayed(this, 4000);
            }
        };
        handler.postDelayed(deviceCycleTask, 4000);
    }

    private void stopDashboardAnimations() {
        deviceAnimationGeneration++;
        if (deviceCycleTask != null) handler.removeCallbacks(deviceCycleTask);
        deviceCycleTask = null;
        if (deviceTransitionAnimator != null) {
            deviceTransitionAnimator.cancel();
            deviceTransitionAnimator = null;
        }
        deviceTransitionRunning = false;
        if (deviceImage != null) {
            deviceImage.setAlpha(1f);
            deviceImage.setTranslationX(0f);
        }
        if (deviceName != null) deviceName.setAlpha(1f);
    }

    private LinearLayout horizontalRow() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private LinearLayout cardColumn() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(outlinedRounded(colorSurface(), 19, colorLine()));
        return card;
    }

    private TextView text(String value, float size, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", style));
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setIncludeFontPadding(false);
        return view;
    }

    private TextView pill(String value, int fill, int foreground) {
        TextView view = text(value, 10, foreground, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), dp(6), dp(10), dp(6));
        view.setBackground(rounded(fill, 20));
        return view;
    }

    private TextView primaryButton(String value) {
        TextView button = text(value, 14, Color.WHITE, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(13), dp(13), dp(13), dp(13));
        button.setBackground(rounded(accent, 14));
        button.setForeground(rippleForeground(14));
        return button;
    }

    private TextView secondaryButton(String value) {
        TextView button = text(value, 13, accent, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        button.setBackground(outlinedRounded(colorSurface(), 14, colorLine()));
        button.setForeground(rippleForeground(14));
        return button;
    }

    private View space(int heightDp) {
        View space = new View(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return space;
    }

    private GradientDrawable rounded(int fill, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private GradientDrawable outlinedRounded(int fill, int radiusDp, int strokeColor) {
        GradientDrawable drawable = rounded(fill, radiusDp);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private Drawable clickableBackground(int fill, int radiusDp) {
        return new RippleDrawable(
                ColorStateList.valueOf(darkMode ? 0x446F93FF : 0x33315DF5),
                rounded(fill, radiusDp),
                rounded(Color.WHITE, radiusDp));
    }

    private Drawable rippleForeground(int radiusDp) {
        return new RippleDrawable(
                ColorStateList.valueOf(darkMode ? 0x446F93FF : 0x33315DF5),
                null,
                rounded(Color.WHITE, radiusDp));
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int colorBackground() {
        return darkMode ? 0xFF101722 : background;
    }

    private int colorSurface() {
        return darkMode ? 0xFF18212E : surface;
    }

    private int colorInk() {
        return darkMode ? 0xFFF2F5FA : ink;
    }

    private int colorSecondary() {
        return darkMode ? 0xFF9BA7B8 : secondary;
    }

    private int colorLine() {
        return darkMode ? 0xFF293444 : line;
    }

    private void openSearch(String query) {
        activeTab = TAB_SEARCH;
        selectedProduct = null;
        searchText = query == null ? "" : query.trim();
        render();
    }

    private void openProduct(PriceProduct product) {
        selectedProduct = product;
        render();
    }

    private void showAlertDialog(PriceProduct product) {
        if (TextUtils.isEmpty(accessToken)) {
            Toast.makeText(this, "Create an account or log in to set price alerts.",
                    Toast.LENGTH_SHORT).show();
            activeTab = TAB_PROFILE;
            render();
            return;
        }
        if (!priceAlertsLoaded) {
            if (!loadingPriceAlerts) loadPriceAlerts(() -> showAlertDialog(product));
            else Toast.makeText(this, "Loading your saved price targets. Try again shortly.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setSingleLine(true);
        input.setHint("e.g. 1,000,000");
        input.setTextColor(colorInk());
        input.setHintTextColor(colorSecondary());
        Double current = priceAlertTarget(product);
        if (current != null) input.setText(String.valueOf(Math.round(current)));
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        new AlertDialog.Builder(this)
                .setTitle("Set your RWF target")
                .setMessage("This target syncs with your account. Automatic price monitoring and notifications are not enabled yet.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setNeutralButton(current == null ? null : "Remove",
                        (dialog, which) -> removePriceAlert(product))
                .setPositiveButton("Save target", (dialog, which) -> {
                    String raw = input.getText().toString().replace(",", "").trim();
                    try {
                        double target = Double.parseDouble(raw);
                        if (target <= 0) throw new NumberFormatException("Target must be positive");
                        savePriceAlert(product, target);
                    } catch (NumberFormatException exception) {
                        Toast.makeText(this, "Enter a valid target price in RWF.", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void savePriceAlert(PriceProduct product, double targetPriceRwf) {
        String requestToken = accessToken;
        productExecutor.execute(() -> {
            BackendApiClient.PriceAlert savedAlert = null;
            IOException failure = null;
            try {
                savedAlert = backendApi.savePriceAlert(requestToken, product.id, targetPriceRwf);
            } catch (IOException exception) {
                failure = exception;
            }
            BackendApiClient.PriceAlert result = savedAlert;
            IOException saveFailure = failure;
            handler.post(() -> {
                if (isFinishing() || isDestroyed() || !requestToken.equals(accessToken)) return;
                if (saveFailure != null) {
                    Log.e(TAG, "Unable to save the backend price target.", saveFailure);
                    Toast.makeText(this, accountErrorMessage(saveFailure), Toast.LENGTH_LONG).show();
                    return;
                }
                priceAlerts.removeIf(alert -> alert.product.id.equals(product.id));
                priceAlerts.add(0, result);
                priceAlertsLoaded = true;
                priceAlertsError = null;
                Toast.makeText(this, "Price target saved to your account.", Toast.LENGTH_SHORT).show();
                render();
            });
        });
    }

    private void showInfoDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Got it", null)
                .show();
    }

    private void toggleWatched(PriceProduct product) {
        if (TextUtils.isEmpty(accessToken)) {
            Toast.makeText(this, "Create an account or log in to save products.",
                    Toast.LENGTH_SHORT).show();
            activeTab = TAB_PROFILE;
            render();
            return;
        }
        String requestToken = accessToken;
        String pendingKey = requestToken + ":" + product.id;
        if (!pendingSavedProductIds.add(pendingKey)) return;
        boolean shouldSave = !isWatched(product);
        productExecutor.execute(() -> {
            IOException failure = null;
            try {
                if (shouldSave) backendApi.saveProduct(requestToken, product.id);
                else backendApi.removeSavedProduct(requestToken, product.id);
            } catch (IOException exception) {
                failure = exception;
            }
            IOException saveFailure = failure;
            handler.post(() -> {
                pendingSavedProductIds.remove(pendingKey);
                if (isFinishing() || isDestroyed() || !requestToken.equals(accessToken)) return;
                if (saveFailure != null) {
                    Log.e(TAG, "Unable to update saved product on the backend.", saveFailure);
                    Toast.makeText(this, accountErrorMessage(saveFailure), Toast.LENGTH_LONG).show();
                    return;
                }
                if (shouldSave) {
                    if (!isWatched(product)) savedProducts.add(0, product);
                } else {
                    savedProducts.removeIf(saved -> saved.id.equals(product.id));
                }
                savedProductsLoaded = true;
                savedProductsError = null;
                Toast.makeText(this, shouldSave ? "Saved to your account." : "Removed from your saved products.",
                        Toast.LENGTH_SHORT).show();
                render();
            });
        });
    }

    private boolean isWatched(PriceProduct product) {
        for (PriceProduct saved : savedProducts) {
            if (saved.id.equals(product.id)) return true;
        }
        return false;
    }

    private List<PriceProduct> watchedProducts() {
        return new ArrayList<>(savedProducts);
    }

    private double[] historyFor(PriceProduct product, int days) {
        int count = days == 7 ? Math.min(7, product.history.length)
                : days == 90 ? product.history.length : Math.min(10, product.history.length);
        double[] values = new double[count];
        System.arraycopy(product.history, product.history.length - count, values, 0, count);
        return values;
    }

    private String forecastMessage(PriceProduct product) {
        if (product.history.length < 4) return "There is not enough sample history to estimate a trend.";
        int start = product.history.length - 4;
        double weeklyChange = (product.history[product.history.length - 1] - product.history[start]) / 3.0;
        if (weeklyChange >= -0.5) return "The recent sample trend is fairly flat; compare again before deciding.";
        double target = product.lowUsd * 1.03;
        double weeks = (product.priceUsd - target) / Math.abs(weeklyChange);
        if (weeks > 0.5 && weeks < 8) {
            return "The sample trend points lower; a similar move could take about "
                    + Math.max(1, Math.round(weeks)) + " weeks.";
        }
        return "The sample trend is moving down, but there is no reliable near-term buy signal.";
    }

    private String formatUsd(double value) {
        return String.format(Locale.US, "$%,.2f", value);
    }

    private String formatMoney(double value, String currency) {
        if ("USD".equalsIgnoreCase(currency)) return formatUsd(value) + " USD";
        return String.format(Locale.US, "%,.2f %s", value, currency);
    }

    private String formatRwfEquivalent(double value, String currency) {
        if (!"USD".equalsIgnoreCase(currency)) return null;
        return "≈ " + formatRwf(value * PriceCatalog.SAMPLE_USD_TO_RWF) + " (estimate)";
    }

    private String safeListingText(String value, String fallback) {
        return TextUtils.isEmpty(value) ? fallback : value;
    }

    private String formatRwf(double value) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setMaximumFractionDigits(0);
        format.setMinimumFractionDigits(0);
        return format.format(value) + " RWF";
    }

    private void openAmazonSearch(PriceProduct product) {
        try {
            String query = URLEncoder.encode(product.name, StandardCharsets.UTF_8.name());
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.amazon.com/s?k=" + query));
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No browser is available to open Amazon.", Toast.LENGTH_SHORT).show();
        } catch (UnsupportedEncodingException exception) {
            Toast.makeText(this, "Could not create the Amazon search link.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openListing(PriceProduct product) {
        if (TextUtils.isEmpty(product.itemUrl)) {
            Toast.makeText(this, "This listing doesn't include a product link.", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = Uri.parse(product.itemUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            Toast.makeText(this, "The listing link is not secure and can't be opened.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No browser is available to open this listing.", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadPhoto(String imageUrl, ImageView target) {
        if (imageUrl == null || target == null) return;
        target.setTag(imageUrl);
        imageExecutor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(imageUrl).openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(7000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", "PriceCheckerDemo/1.0");
                connection.connect();
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    android.util.Log.w("PriceChecker", "Product photo request failed: HTTP " + connection.getResponseCode());
                    return;
                }
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = 2;
                Bitmap bitmap;
                try (BufferedInputStream stream = new BufferedInputStream(connection.getInputStream())) {
                    bitmap = BitmapFactory.decodeStream(stream, null, options);
                }
                if (bitmap == null) {
                    android.util.Log.w("PriceChecker", "Product photo could not be decoded.");
                    return;
                }
                runOnUiThread(() -> {
                    Object tag = target.getTag();
                    if (tag != null && imageUrl.equals(tag)) target.setImageBitmap(bitmap);
                });
            } catch (IOException exception) {
                android.util.Log.w("PriceChecker", "Product photo is unavailable; using the local color fallback.", exception);
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }
}
