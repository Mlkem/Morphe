package ca.mlkem.amazon;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.*;
import android.text.InputType;
import android.view.View;

import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.*;
import org.json.*;

/** Read-only points helper. The member controls sign-in, shopping and checkout in the website. */
public final class ReviewActivity extends Activity {
    private ReferralVisit visit;
    private boolean walmart, resumed, inspecting;
    private TextView banner;
    private Button activation, retry, browser;
    private CheckBox nativeShopping;
    // The exact retailer destination stays in memory for an explicit retry.
    private String nativeTarget, webFallback;
    private boolean loadingWalmartOffer;
    private long offerStarted;
    private String offerError;
    private WalmartHandoff handoff;
    private FrameLayout frame;
    private final List<WebView> tabs = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String script, summary = "";
    private JSONObject snapshot, liveRules, lastCart, lastAmazonReview;
    private WebView committedView;
    private String failedUrl;
    private String rate = "";
    private OrderLog orders;
    private int generation;
    private final Runnable tick = new Runnable() {
        public void run() {
            WebView view = current();
            if (pendingHandoff() && view != null) {
                String next = failedUrl == null ? handoff.autoContinue(view.getUrl(), SystemClock.elapsedRealtime()) : null;
                if (next != null) view.loadUrl(next);
                draw();
            }
            if (loadingWalmartOffer) draw();
            inspect();
            if (resumed) handler.postDelayed(this, 2200);
        }
    };
    static void open(Activity from) { from.startActivity(new Intent(from, ReviewActivity.class)); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        walmart = "ca.walmart.ecommerceapp".equals(getPackageName());
        visit = new ReferralVisit(walmart);
        orders = new OrderLog(this,walmart);
        try (InputStream in = getAssets().open("mlkem_aeroplan_review.js");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))) {
            StringBuilder source = new StringBuilder();
            for (String line; (line = reader.readLine()) != null;) source.append(line).append('\n');
            script = source.toString();
        } catch (IOException e) { script = null; }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setFitsSystemWindows(true);
        LinearLayout bar = new LinearLayout(this); root.addView(bar);
        activation = action(bar, "Activate", v -> {
            if (pendingHandoff()) {
                String recovery = handoff.recoveryLink();
                if (recovery != null && (handoff.currentClick() != null || !handoff.canContinue())) {
                    openReferralInBrowser(recovery);
                    return;
                }
                String next = handoff.continueVisit();
                if (next != null) { current().loadUrl(next); draw(); }
                else new AlertDialog.Builder(this).setTitle("Open the eStore in your browser?")
                    .setMessage("Start a new Walmart referral there and finish shopping in that browser.")
                    .setNegativeButton("Stay here", null).setPositiveButton("Open eStore", (d,w) -> openReferralInBrowser(visit.offer)).show();
                return;
            }
            if (offerStalled(SystemClock.elapsedRealtime())) {
                openReferralInBrowser(visit.offer);
                return;
            }
            if (current() == null || visit.arrived == 0) startOffer();
            else new AlertDialog.Builder(this).setTitle("Start a new referral?")
                .setMessage("Items already in your cart may need to be added again.")
                .setNegativeButton("Keep shopping",null).setPositiveButton("Activate", (d,w)->startOffer()).show();
        });
        action(bar,"Review",v -> review()); action(bar,"Orders",v -> orders());
        nativeShopping = new CheckBox(this);
        nativeShopping.setText("Shop in the Walmart app after activation");
        nativeShopping.setChecked(true);
        nativeShopping.setSaveEnabled(false);
        nativeShopping.setOnCheckedChangeListener((button, checked) -> {
            if (!checked && nativeTarget != null) {
                String url = webFallback;
                nativeTarget = webFallback = null;
                if (url != null) current().loadUrl(url);
                draw();
            }
        });
        root.addView(nativeShopping);
        banner = new TextView(this); banner.setTextSize(14); banner.setTextColor(Color.WHITE);
        banner.setPadding(dp(12),dp(8),dp(12),dp(8)); banner.setOnClickListener(v -> review());
        if (!walmart) root.addView(banner);
        retry = new Button(this);
        retry.setAllCaps(false); retry.setText("Retry referral in Walmart");
        retry.setOnClickListener(v -> {
            if (nativeTarget != null) { openNativeTarget(); return; }
            if (offerStalled(SystemClock.elapsedRealtime())) { startOffer(); return; }
            if (!pendingHandoff() || current() == null) return;
            String target = handoff.retry(SystemClock.elapsedRealtime());
            if (target != null) { failedUrl = null; summary = ""; current().loadUrl(target); draw(); }
        });
        root.addView(retry);
        browser = new Button(this); browser.setText("Continue referral in browser"); browser.setAllCaps(false);
        browser.setOnClickListener(v -> {
            if (pendingHandoff() && handoff.recoveryLink() != null) openReferralInBrowser(handoff.recoveryLink());
        });
        root.addView(browser);
        frame = new FrameLayout(this);
        View shoppingPage = walmart ? new WalmartStatusOverlay(this, frame, banner) : frame;
        root.addView(shoppingPage, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        startOffer();
    }
    private Button action(LinearLayout bar, String name, View.OnClickListener click) {
        Button b=new Button(this); b.setText(name); b.setAllCaps(false); b.setOnClickListener(click);
        bar.addView(b,new LinearLayout.LayoutParams(0,-2,1)); return b;
    }
    private int dp(int value) { return Math.round(getResources().getDisplayMetrics().density*value); }
    private void startOffer() {
        if (walmart) WalmartNativeStatus.state = WalmartNativeStatus.State.WAITING;
        destroyTabs(); visit = new ReferralVisit(walmart); handoff = walmart ? new WalmartHandoff() : null; liveRules=null; lastCart=null; lastAmazonReview=null; rate="";
        nativeTarget = webFallback = null;
        nativeShopping.setVisibility(walmart ? View.VISIBLE : View.GONE);
        failedUrl = null; committedView = null;
        loadingWalmartOffer = walmart; offerStarted = SystemClock.elapsedRealtime(); offerError = null;
        WebView view = newTab(); view.loadUrl(visit.offer); draw();
    }
    private boolean offerStalled(long now) {
        return loadingWalmartOffer && (offerError != null || now - offerStarted >= WalmartHandoff.GRACE_MS);
    }
    private boolean pendingHandoff() { return handoff != null && visit.sawRedirect && visit.arrived == 0; }
    private void observe(String url) {
        if (pendingHandoff() && visit.offerPage(url)) {
            visit.sawRedirect = false;
            handoff = new WalmartHandoff();
        }
        if (loadingWalmartOffer && SessionRules.isHttps(url) && !visit.offerPage(url)) loadingWalmartOffer = false;
        if (pendingHandoff() && visit.store(url)) visit.expectWalmartPublisher(handoff.publisher());
        visit.observe(url,System.currentTimeMillis());
        if (pendingHandoff()) handoff.observe(url, SystemClock.elapsedRealtime());
        if (visit.arrived != 0) handoff = null;
    }
    private boolean routeToWalmart(String url) {
        if (!walmart || !nativeShopping.isChecked()) return false;
        if (isFinishing()) return true;
        if (!pendingHandoff() || !handoff.expectsDestination(url)) return false;
        String target = NativeWalmart.destination(url);
        if (target == null) return false;
        // Redirects can appear in multiple WebView callbacks. Launch once.
        if (nativeTarget != null) return true;
        nativeTarget = target;
        webFallback = WalmartHandoff.store(target) ? target : WalmartHandoff.browserDestination(url);
        if (webFallback == null) webFallback = handoff.recoveryLink();
        openNativeTarget();
        return true;
    }
    private void openNativeTarget() {
        if (isFinishing() || nativeTarget == null) return;
        if (NativeWalmart.open(this, nativeTarget)) {
            Toast.makeText(this, "Aeroplan referral sent to the Walmart app", Toast.LENGTH_SHORT).show();
            finish();
        } else draw();
    }
    private WebView current() { return tabs.isEmpty() ? null : tabs.get(tabs.size()-1); }
    private void invalidatePage() { generation++; inspecting=false; summary=""; snapshot=null; }
    private WebView newTab() {
        invalidatePage();
        WebView view = new WebView(this);
        WebSettings s=view.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSupportMultipleWindows(true); s.setJavaScriptCanOpenWindowsAutomatically(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,true);
        view.setSaveEnabled(false);
        view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        view.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r) {
                if (!r.isForMainFrame()) return false;
                String url = r.getUrl().toString();
                if (v == current() && routeToWalmart(url)) return true;
                if (SessionRules.isHttps(url)) {
                    if (v == current() && walmart && visit.sawOffer && visit.arrived == 0 && WalmartHandoff.portalRoute(url, true)) {
                        observe(url);
                        draw();
                    } else if (v == current() && pendingHandoff() && WalmartHandoff.rakuten(url)) {
                        handoff.observe(url, SystemClock.elapsedRealtime());
                        draw();
                    }
                    return false;
                }
                if (v == current() && pendingHandoff()) {
                    String next = WalmartHandoff.browserDestination(url);
                    if (next != null) v.loadUrl(next);
                    else if (handoff.currentClick() != null && (url.startsWith("intent:") || url.startsWith("walmart:"))) {
                        handoff.recordFailure("Rakuten tried to open an app without a Walmart web address.");
                        draw();
                    }
                }
                return true;
            }
            @Override public void onPageStarted(WebView v,String url,Bitmap icon) {
                if (v!=current()) return;
                if (routeToWalmart(url)) { v.stopLoading(); return; }
                invalidatePage(); committedView=null; failedUrl=null;
                if (!visit.store(url)) observe(url);
                else if (pendingHandoff()) handoff.observe(url, SystemClock.elapsedRealtime());
                draw();
            }
            @Override public void doUpdateVisitedHistory(WebView v,String url,boolean reload) {
                if (v==current() && !routeToWalmart(url)) { invalidatePage(); if (!visit.store(url) || committedView==v) observe(url); draw(); }
            }
            @Override public void onPageFinished(WebView v,String url) {
                if (v==current() && url.equals(v.getUrl()) && !url.equals(failedUrl)) {
                    if (routeToWalmart(url)) return;
                    if (visit.offerPage(url)) loadingWalmartOffer = false;
                    committedView=v; observe(url); draw(); inspect();
                }
            }
            private void fail(WebView v,String url) {
                if (v!=current()) return;
                failedUrl=url; committedView=null; invalidatePage();
                if (visit.arrived!=0) visit.interrupted=true;
                summary="Page could not be verified"; draw();
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError error) {
                if (!r.isForMainFrame() || v != current()) return;
                String url = r.getUrl().toString();
                int code = error.getErrorCode();
                if (pendingHandoff() || (loadingWalmartOffer && visit.offerPage(url))) {
                    String reason;
                    if (code == ERROR_HOST_LOOKUP) reason = "Android couldn’t resolve the host.";
                    else if (code == ERROR_TIMEOUT) reason = "The connection timed out.";
                    else if (String.valueOf(error.getDescription()).contains("ERR_BLOCKED_BY_CLIENT")) reason = "The request was blocked.";
                    else reason = "Android reported a connection error (" + code + ").";
                    rememberFailure(url, reason);
                }
                fail(v,url);
                if (pendingHandoff() && (code == ERROR_HOST_LOOKUP || code == ERROR_CONNECT || code == ERROR_TIMEOUT)) {
                    String next = handoff.relayFailed(url);
                    if (next != null) { v.loadUrl(next); draw(); }
                }
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse response) {
                if (!r.isForMainFrame() || v != current()) return;
                String url = r.getUrl().toString();
                rememberFailure(url, "HTTP " + response.getStatusCode() + ".");
                fail(v,url);
            }
            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e) {
                h.cancel();
                if (v == current() && pendingHandoff() && (e.getUrl().equals(handoff.currentClick()) || e.getUrl().equals(v.getUrl()))) {
                    handoff.recordFailure("Android couldn’t verify the secure connection.");
                    fail(v,e.getUrl());
                } else if (e.getUrl().equals(v.getUrl())) {
                    if (v == current()) rememberFailure(e.getUrl(), "Android couldn’t verify the secure connection.");
                    fail(v,e.getUrl());
                }
            }
        });
        view.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onCreateWindow(WebView parent,boolean dialog,boolean gesture,Message result) {
                if (!gesture || parent!=current() || tabs.size()>=4) return false;
                WebView child=newTab();
                ((WebView.WebViewTransport)result.obj).setWebView(child); result.sendToTarget(); return true;
            }
            @Override public void onCloseWindow(WebView window) { if (window==current() && tabs.size()>1) closeTab(); }
        });
        tabs.add(view); frame.removeAllViews(); frame.addView(view); return view;
    }
    private void rememberFailure(String url, String reason) {
        if (pendingHandoff()) {
            handoff.observe(url, SystemClock.elapsedRealtime());
            handoff.recordFailure(reason);
        } else if (loadingWalmartOffer && visit.offerPage(url)) offerError = reason;
    }
    private void draw() {
        long now = SystemClock.elapsedRealtime();
        boolean pending = pendingHandoff();
        String problem = pending ? handoff.problem(now) : null;
        String recovery = pending ? handoff.recoveryLink() : null;
        boolean canContinue = pending && handoff.canContinue() && handoff.currentClick() == null;
        activation.setText(!pending ? (offerStalled(now) ? "Restart in browser" : "Activate") : canContinue ? "Continue" : recovery != null ? "Browser" : "Restart in browser");
        retry.setText(loadingWalmartOffer ? "Retry eStore" : "Retry referral in Walmart");
        retry.setVisibility(offerStalled(now) || (problem != null && recovery != null) ? View.VISIBLE : View.GONE);
        browser.setVisibility(canContinue && recovery != null && problem != null ? View.VISIBLE : View.GONE);
        banner.setBackgroundColor(visit.replaced || visit.interrupted || visit.publisherUnclear() || problem != null || offerStalled(now) ? 0xff883b2b : visit.arrived>0 && visit.sawRedirect ? 0xff165544 : 0xff38475a);
        String host=current()==null ? "" : SessionRules.host(current().getUrl());
        String hint = "";
        if (offerStalled(now)) {
            hint = "\neStore offer · " + (now - offerStarted) / 1000 + " s · "
                    + (offerError == null ? "Still loading." : offerError);
        }
        if (pending) {
            host = ""; // Diagnostics show stages, never referral URLs or query values.
            hint = "\n" + handoff.progress(now);
            if (problem != null) hint += "\n" + problem;
            if (canContinue) hint += " Tap Continue to follow the supplied link.";
            else if (recovery != null) hint += " Browser continues the same referral outside this window.";
            else hint += " Restart in browser starts a fresh eStore visit.";
        }
        if (nativeTarget != null) {
            retry.setText("Retry in Walmart app"); retry.setVisibility(View.VISIBLE);
            hint = "\nWalmart couldn’t open the shopping link. Retry, or turn off native shopping to use the web review.";
        }
        banner.setText(visit.status(System.currentTimeMillis()) + hint + (rate.isEmpty()?"":" · "+rate) + (host.isEmpty()?"":"\n"+host) + (summary.isEmpty()?"":"\n"+summary));
    }
    private void inspect() {
        WebView v=current();
        if (v==null || committedView!=v || !resumed || isFinishing() || nativeTarget!=null) return;
        String url=v.getUrl();
        boolean offer = visit.offerPage(url);
        if (!visit.store(url) && !offer) return;
        visit.observe(url,System.currentTimeMillis());
        if (script==null) { summary="Cart review unavailable · check the official offer"; draw(); return; }
        if (inspecting) return;
        inspecting=true; final int turn=generation;
        final long referralAt = visit.amazonReferralTime(System.currentTimeMillis());
        String query = offer ? OfferTerms.SCRIPT :
            script+"("+JSONObject.quote(visit.slug)+","+(liveRules==null?"null":liveRules.toString())+","+referralAt+")";
        v.evaluateJavascript(query, result -> {
            if (turn!=generation || v!=current()) return;
            inspecting=false;
            if (!url.equals(v.getUrl()) || !resumed) return;
            try {
                if (offer) {
                    liveRules = new JSONObject(result);
                    rate = liveRules.optString("rate");
                    draw();
                    return;
                }
                snapshot=new JSONObject(result);
                if (!walmart) snapshot.put("referralAt",referralAt);
                switch(snapshot.optString("kind")) {
                    case "order":
                        String id=snapshot.optString("id");
                        if (orders.valid(id)) { orders.save(id,false,walmart ? null : amazonOrderEvidence()); summary="Order saved on this device"; }
                        else summary="Order number unavailable · save it in Orders";
                        break;
                    case "product": summary=label(snapshot)+" · "+snapshot.optString("group"); break;
                    case "cart": case "checkout":
                        JSONArray rows=snapshot.getJSONArray("rows");
                        if ("cart".equals(snapshot.optString("kind"))) {
                            lastCart=rows.length()==0 ? null : snapshot;
                        } else if (rows.length()==0 && lastCart!=null) {
                            snapshot=new JSONObject(lastCart.toString());
                            snapshot.put("kind","checkout"); snapshot.put("previousCart",true); snapshot.put("whole",false);
                            rows=snapshot.getJSONArray("rows");
                        }
                        int flags=0,unknown=0,before=0,unknownTiming=0;
                        for (int i=0;i<rows.length();i++) {
                            JSONObject row=rows.getJSONObject(i);
                            String state=row.optString("state");
                            if (!walmart) {
                                String timing=cartTiming(snapshot,row);
                                if ("before".equals(timing)) before++;
                                if ("unknown".equals(timing)) unknownTiming++;
                            }
                            if ("flag".equals(state)) flags++;
                            if ("unknown".equals(state)) unknown++;
                        }
                        if (!walmart) {
                            lastAmazonReview = rows.length()==0 ? null : new JSONObject()
                                .put("lines",rows.length()).put("flags",flags).put("unknown",unknown)
                                .put("whole",snapshot.optBoolean("whole")).put("previousCart",snapshot.optBoolean("previousCart"));
                        }
                        summary=rows.length()==0 ? "Cart contents unavailable · tap Review" :
                            (snapshot.optBoolean("previousCart")?"Last cart review · ":"")+flags+" flagged · "+unknown+" unknown · "+rows.length()+" lines reviewed"+
                                (snapshot.optBoolean("whole")?"":" · coverage unverified")
                                + (walmart ? "" : " · "+before+" added before referral · "+unknownTiming+" timing unknown");
                        break;
                    default: summary="";
                }
            } catch (Exception e) { snapshot=null; summary="Review unavailable · check the current offer"; }
            draw();
        });
    }
    private String cartTiming(JSONObject cart, JSONObject row) {
        long current = visit.amazonReferralTime(System.currentTimeMillis());
        return current > 0 && current == cart.optLong("referralAt") ? row.optString("timing","unknown") : "unknown";
    }
    private String label(JSONObject row) {
        switch(row.optString("state")) {
            case "flag": return "May not earn";
            case "listed": return "Category listed by the eStore";
            case "review": return "Check offer conditions";
            default: return "Eligibility unknown";
        }
    }
    private void review() {
        StringBuilder message=new StringBuilder(visit.status(System.currentTimeMillis()));
        message.append("\n\nOnly Aeroplan can confirm credit. Activate before adding items and finish in this window.");
        if (snapshot!=null && snapshot.has("rows")) {
            Map<String,List<String>> groups=new LinkedHashMap<>();
            JSONArray rows=snapshot.optJSONArray("rows");
            for (int i=0;rows!=null && i<rows.length();i++) {
                JSONObject row=rows.optJSONObject(i); if(row==null) continue;
                String key=label(row)+" · "+row.optString("group");
                if (!groups.containsKey(key)) groups.put(key,new ArrayList<>());
                String title = row.optString("title");
                if (!walmart) {
                    String timing = cartTiming(snapshot,row);
                    title += " · " + ("before".equals(timing) ? "Added before referral" :
                        "after".equals(timing) ? "Added after referral" : "Timing unknown");
                }
                groups.get(key).add(title);
            }
            for (Map.Entry<String,List<String>> g:groups.entrySet()) {
                message.append("\n\n").append(g.getKey()).append(" (").append(g.getValue().size()).append(")");
                for (String item:g.getValue()) message.append("\n• ").append(item);
            }
            if (snapshot.optBoolean("previousCart")) message.append("\n\nCheckout hides its items. These are from your last cart review. Return to the cart to verify changes.");
            else if (!snapshot.optBoolean("whole")) message.append("\n\nSome cart lines may be missing. Expand the full item list before checkout.");
        } else if (!summary.isEmpty()) message.append("\n\n").append(summary);
        else message.append("\n\nOpen a product, cart or checkout page to review the retailer’s categories.");
        message.append("\n\nThe helper compares categories with explicit lists on the current offer and dated November warnings. Coupons, pre-existing items and other conditions may affect credit.");
        new AlertDialog.Builder(this).setTitle(visit.merchant+" cart review").setMessage(message)
            .setPositiveButton("Close",null).setNeutralButton("Offer terms",(d,w)->external(visit.offer)).show();
    }

    private void openReferralInBrowser(String url) {
        Intent open = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            // Prefer the default handler for generic web addresses when Android exposes it.
            Intent probe = new Intent(Intent.ACTION_VIEW, Uri.parse("https://browser.invalid/")).addCategory(Intent.CATEGORY_BROWSABLE);
            android.content.pm.ResolveInfo browser = getPackageManager().resolveActivity(probe, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            if (browser != null && browser.activityInfo != null && !"android".equals(browser.activityInfo.packageName))
                open.setPackage(browser.activityInfo.packageName);
            startActivity(open);
            finish();
        } catch (ActivityNotFoundException | SecurityException e) {
            if (open.getPackage() != null) {
                try { open.setPackage(null); startActivity(open); finish(); return; }
                catch (ActivityNotFoundException | SecurityException ignored) { }
            }
            notice("Couldn’t open a browser. You can retry the referral here.");
        }
    }

    private void external(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch(ActivityNotFoundException e) { Toast.makeText(this,"Open the official eStore in your browser.",Toast.LENGTH_LONG).show(); }
    }
    private void orders() {
        try {
            JSONArray list=orders.read(); String[] names=new String[list.length()];
            for(int i=0;i<names.length;i++) {
                JSONObject row=list.getJSONObject(i);
                names[i]=row.getString("id")+" · "+DateFormat.getDateInstance().format(new Date(row.getLong("time")))+"\n"+
                    (row.optBoolean("matched")?"History match marked by you":"Saved · points unconfirmed");
            }
            AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Recent "+visit.merchant+" orders");
            if (names.length==0) b.setMessage("Order references from supported confirmation pages appear here. You can also save one yourself.");
            else b.setItems(names,(d,w)->orderDetail(list.optJSONObject(w)));
            b.setPositiveButton("Done",null).setNeutralButton("Add order",(d,w)->addOrder())
                .setNegativeButton("eStore history",(d,w)->external(ReferralVisit.PORTAL+"/en-CA/order-history")).show();
        } catch(Exception e){ notice("Could not read the local order history."); }
    }
    private JSONObject amazonOrderEvidence() throws org.json.JSONException {
        JSONObject evidence = new JSONObject().put("referral",visit.status(System.currentTimeMillis()));
        if (lastAmazonReview != null) evidence.put("cart",lastAmazonReview);
        lastAmazonReview=null;
        lastCart=null;
        return evidence;
    }
    private String amazonOrderSummary(JSONObject row) {
        StringBuilder result = new StringBuilder("Amazon.ca · ").append(row.optString("id"))
            .append("\nSaved on this device · ").append(DateFormat.getDateTimeInstance().format(new Date(row.optLong("time"))))
            .append(row.optBoolean("matched") ? "\nHistory match marked by you" : "\nPoints unconfirmed");
        JSONObject evidence = row.optJSONObject("review");
        if (evidence == null) return result.append("\nReferral details unavailable").toString();
        result.append("\nAt confirmation · ").append(evidence.optString("referral"));
        JSONObject cart = evidence.optJSONObject("cart");
        if (cart == null) return result.append("\nCart review unavailable").toString();
        return result.append("\nLast reviewed basket · ").append(cart.optInt("lines")).append(" lines · ")
            .append(cart.optInt("flags")).append(" flagged · ").append(cart.optInt("unknown")).append(" unknown · ")
            .append(cart.optBoolean("whole") ? "all displayed quantities accounted for" : "coverage unverified").toString();
    }
    private void orderDetail(JSONObject row) {
        String id=row.optString("id");
        String hint="Compare this reference with your official eStore history. Mark a match only if the same order appears there.";
        AlertDialog.Builder detail = new AlertDialog.Builder(this).setTitle(id);
        if (walmart) detail.setMessage(hint);
        else {
            String report=amazonOrderSummary(row);
            LinearLayout body=new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            int pad=(int)(20*getResources().getDisplayMetrics().density);
            body.setPadding(pad,0,pad,0);
            TextView text=new TextView(this);
            text.setText(report+"\n\n"+hint);
            body.addView(text);
            Button copy=new Button(this);
            copy.setText("Copy this order summary");
            copy.setOnClickListener(v->{
                android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
                if (clipboard!=null) clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Amazon order summary",report));
            });
            body.addView(copy);
            detail.setView(body);
        }
        detail
            .setPositiveButton("I found this order",(d,w)->save(id,true))
            .setNeutralButton("eStore history",(d,w)->external(ReferralVisit.PORTAL+"/en-CA/order-history"))
            .setNegativeButton("Clear all…",(d,w)->new AlertDialog.Builder(this).setTitle("Clear all saved orders?")
                .setNegativeButton("Cancel",null).setPositiveButton("Clear",(x,y)->{orders.clear();orders();}).show()).show();
    }
    private void addOrder() {
        EditText id=new EditText(this); id.setSingleLine(); id.setSaveEnabled(false);
        id.setInputType(InputType.TYPE_CLASS_TEXT); id.setHint(walmart?"Walmart order number":"123-1234567-1234567");
        new AlertDialog.Builder(this).setTitle("Save order number").setView(id).setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->save(id.getText().toString().trim(),false)).show();
    }
    private void save(String id,boolean matched) {
        if (!orders.valid(id)) {notice("Check the order number format.");return;}
        try {orders.save(id,matched);orders();} catch(Exception e){notice("Could not save this order.");}
    }
    private void notice(String message) {Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void closeTab() {
        invalidatePage(); WebView v=tabs.remove(tabs.size()-1);frame.removeAllViews();v.stopLoading();v.destroy();
        if(current()!=null){frame.addView(current()); committedView=current();} draw();
    }
    private void destroyTabs() {
        invalidatePage(); if(frame!=null)frame.removeAllViews();
        for(WebView v:tabs){v.stopLoading();v.destroy();} tabs.clear();
    }
    @Override public void onBackPressed() {
        WebView v=current(); if(v!=null && v.canGoBack())v.goBack();else if(tabs.size()>1)closeTab();else super.onBackPressed();
    }
    @Override protected void onResume(){super.onResume();resumed=true;handler.post(tick);}
    @Override protected void onPause(){resumed=false;handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){destroyTabs();super.onDestroy();}
}
