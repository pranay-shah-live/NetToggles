package com.antidev.fivegtile.agent;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.annotation.SuppressLint;
import android.app.UiAutomation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.SparseArray;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;

/**
 * Screen reading and control. The live screen tree comes from UiAutomation, connected on first use and dropped after a
 * minute without use, so no accessibility service stays on. Elements are acted on directly (click, set text); a touch
 * is injected only when an element doesn't take the action.
 */
@SuppressLint({"PrivateApi", "BlockedPrivateApi", "NewApi", "SoonBlockedPrivateApi"})
final class Ui {
    private static UiAutomation automation;
    private static HandlerThread thread;
    /** When each window last changed. */
    private static final Map<Integer, Long> changes = new ConcurrentHashMap<>();
    private static final Map<String, Element> elements = new LinkedHashMap<>();

    private static final class Element {
        final AccessibilityNodeInfo node;
        final Rect bounds = new Rect();
        final int display;

        Element(AccessibilityNodeInfo node, int display) {
            this.node = node;
            this.display = display;
            node.getBoundsInScreen(bounds);
        }
    }

    private Ui() {}

    static Object run(String op, JSONObject a) throws Throwable {
        int display = a.optBoolean("hidden") ? VScreen.start() : a.optInt("display", 0);
        switch (op) {
            case "tree":
                return tree(display, a.optString("filter"), a.optInt("max", 300));
            case "tap":
                return tap(a, display);
            case "swipe":
                swipe(display, (float) a.getDouble("x1"), (float) a.getDouble("y1"), (float) a.getDouble("x2"),
                        (float) a.getDouble("y2"), a.optInt("ms", 300));
                settle(display);
                return "Swiped.";
            case "scroll":
                return scroll(a, display);
            case "type":
                return type(a, display);
            case "key":
                return key(a.getString("key"), display, a.optBoolean("long"));
            case "wait":
                return waitFor(a, display);
            case "screenshot":
                return screenshot(a, display);
            case "front":
                return front(display);
            case "global": {
                String action = a.getString("action");
                int code = java.util.Arrays.asList("", "back", "home", "recents", "notifications", "quick_settings", "power_dialog",
                        "split_screen", "lock_screen", "screenshot").indexOf(action);
                if (code < 1) {
                    throw new Agent.Fail("Unknown action " + action);
                }
                if (display > 0) {
                    return key(action, display, false);
                }
                if (!connect().performGlobalAction(code)) {
                    throw new Agent.Fail("Android refused " + action);
                }
                settle(display);
                return "Done: " + action;
            }
            case "vscreen": {
                String action = a.optString("action", "start");
                if (action.equals("stop")) {
                    VScreen.stop();
                    return "Hidden screen off.";
                }
                if (action.equals("status")) {
                    return VScreen.id() < 0 ? "Hidden screen off." : "Hidden screen on (display " + VScreen.id() + ").";
                }
                return "Hidden screen on (display " + VScreen.start() + ").";
            }
            case "whatsapp_send":
                return whatsappSend(a, display);
            default:
                return Phone.UNKNOWN;
        }
    }

    // ---------------------------------------------------------------- connection

    private static synchronized UiAutomation connect() throws Exception {
        if (automation != null) {
            return automation;
        }
        thread = new HandlerThread("ui");
        thread.start();
        Object connection = Class.forName("android.app.UiAutomationConnection").getDeclaredConstructor().newInstance();
        UiAutomation ua = UiAutomation.class
                .getDeclaredConstructor(Looper.class, Class.forName("android.app.IUiAutomationConnection"))
                .newInstance(thread.getLooper(), connection);
        // don't switch off the accessibility services the user has on
        UiAutomation.class.getMethod("connect", int.class).invoke(ua, UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);
        AccessibilityServiceInfo info = ua.getServiceInfo();
        info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                | AccessibilityEvent.TYPE_VIEW_SCROLLED;
        ua.setServiceInfo(info);
        ua.setOnAccessibilityEventListener(e -> changes.put(e.getWindowId(), SystemClock.uptimeMillis()));
        automation = ua;
        return ua;
    }

    static synchronized void release() {
        if (automation == null) {
            return;
        }
        elements.clear();
        changes.clear();
        UiAutomation ua = automation;
        automation = null;
        Env.quietly(() -> UiAutomation.class.getMethod("disconnect").invoke(ua));
        thread.quitSafely();
    }

    /** Waits until that screen has been quiet for a moment, at most 0.6 s: an animation never blocks it. */
    private static void settle(int display) throws Exception {
        UiAutomation ua = connect();
        long end = SystemClock.uptimeMillis() + 600;
        SystemClock.sleep(60);
        Set<Integer> elsewhere = new HashSet<>(); // what moves on the other screen doesn't matter
        SparseArray<List<AccessibilityWindowInfo>> all = ua.getWindowsOnAllDisplays();
        for (int i = 0; i < all.size(); i++) {
            for (AccessibilityWindowInfo w : all.valueAt(i)) {
                if (all.keyAt(i) != display) {
                    elsewhere.add(w.getId());
                }
            }
        }
        while (SystemClock.uptimeMillis() < end) {
            long last = 0;
            for (Map.Entry<Integer, Long> e : changes.entrySet()) {
                last = elsewhere.contains(e.getKey()) ? last : Math.max(last, e.getValue());
            }
            if (SystemClock.uptimeMillis() - last >= 100) {
                return;
            }
            SystemClock.sleep(20);
        }
    }

    /** Waits until the app (or anything, for null) is open on the hidden screen, so the next step has something to act on. */
    static void awaitApp(int display, String app) throws Exception {
        long end = SystemClock.uptimeMillis() + 4000;
        while (SystemClock.uptimeMillis() < end) {
            for (AccessibilityNodeInfo root : roots(display)) {
                if (root.getChildCount() > 0 && (app == null || app.contentEquals(text(root.getPackageName())))) {
                    settle(display);
                    return;
                }
            }
            SystemClock.sleep(40);
        }
    }

    // ---------------------------------------------------------------- reading

    private interface Visitor {
        /** Returns true to stop. */
        boolean visit(AccessibilityNodeInfo node);
    }

    private static boolean walk(AccessibilityNodeInfo node, Visitor visitor) {
        if (node == null || !node.isVisibleToUser()) {
            return false;
        }
        if (visitor.visit(node)) {
            return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            if (walk(node.getChild(i), visitor)) {
                return true;
            }
        }
        return false;
    }

    private static List<AccessibilityNodeInfo> roots(int display) throws Exception {
        UiAutomation ua = connect();
        Env.quietly(() -> UiAutomation.class.getMethod("clearCache").invoke(ua));
        List<AccessibilityNodeInfo> roots = new ArrayList<>();
        SparseArray<List<AccessibilityWindowInfo>> all = ua.getWindowsOnAllDisplays();
        List<AccessibilityWindowInfo> windows = all.get(display);
        if (windows != null) {
            for (AccessibilityWindowInfo w : windows) {
                AccessibilityNodeInfo root = w.getRoot();
                if (root != null) {
                    roots.add(root);
                }
            }
        }
        if (roots.isEmpty() && display == 0 && ua.getRootInActiveWindow() != null) {
            roots.add(ua.getRootInActiveWindow());
        }
        return roots;
    }

    private static String text(CharSequence s) {
        return s == null ? "" : s.toString();
    }

    private static String shortId(AccessibilityNodeInfo n) {
        String id = text(n.getViewIdResourceName());
        return id.substring(id.indexOf('/') + 1);
    }

    private static synchronized String tree(int display, String filter, int max) throws Exception {
        elements.clear();
        StringBuilder out = new StringBuilder();
        String needle = filter.toLowerCase(Locale.ROOT);
        for (AccessibilityNodeInfo root : roots(display)) {
            String pkg = text(root.getPackageName());
            int before = elements.size();
            int mark = out.length();
            out.append("== ").append(pkg).append('\n');
            walk(root, n -> {
                String t = text(n.getText());
                String d = text(n.getContentDescription());
                String id = shortId(n);
                boolean acts = n.isClickable() || n.isScrollable() || n.isEditable() || n.isCheckable();
                if (t.isEmpty() && d.isEmpty() && !acts) {
                    return false;
                }
                if (!needle.isEmpty() && !(t + "\n" + d + "\n" + id).toLowerCase(Locale.ROOT).contains(needle)) {
                    return false;
                }
                Element e = new Element(n, display);
                String key = "e" + (elements.size() + 1);
                elements.put(key, e);
                String type = text(n.getClassName());
                out.append('[').append(key).append("] ").append(type.substring(type.lastIndexOf('.') + 1));
                if (!t.isEmpty()) {
                    out.append(" \"").append(t.replace('\n', ' ')).append('"');
                }
                if (!d.isEmpty() && !d.equals(t)) {
                    out.append(" desc=\"").append(d.replace('\n', ' ')).append('"');
                }
                if (!id.isEmpty()) {
                    out.append(" id=").append(id);
                }
                out.append(" @").append(e.bounds.centerX()).append(',').append(e.bounds.centerY());
                if (n.isClickable()) {
                    out.append(" clickable");
                }
                if (n.isEditable()) {
                    out.append(" editable");
                }
                if (n.isScrollable()) {
                    out.append(" scrollable");
                }
                if (n.isCheckable()) {
                    out.append(n.isChecked() ? " on" : " off");
                }
                out.append('\n');
                return elements.size() >= max;
            });
            if (elements.size() == before) {
                out.setLength(mark);
            }
            if (elements.size() >= max) {
                break;
            }
        }
        return elements.isEmpty() ? "No matching elements." : out.toString().trim();
    }

    /** By element id from the last tree, resource id, or text (exact match first, then containing). */
    private static Element find(JSONObject a, int display) throws Exception {
        String key = a.optString("element");
        if (!key.isEmpty()) {
            Element e = elements.get(key);
            if (e == null) {
                throw new Agent.Fail("Element " + key + " isn't in the latest screen tree. Read the screen again.");
            }
            return e;
        }
        String res = a.optString("res");
        String needle = a.optString("text").toLowerCase(Locale.ROOT);
        if (res.isEmpty() && needle.isEmpty()) {
            return null;
        }
        AccessibilityNodeInfo[] hit = new AccessibilityNodeInfo[2];
        for (AccessibilityNodeInfo root : roots(display)) {
            boolean exact = walk(root, n -> {
                if (!res.isEmpty()) {
                    if (shortId(n).equals(res.substring(res.indexOf('/') + 1))) {
                        hit[0] = n;
                        return true;
                    }
                    return false;
                }
                String t = text(n.getText()).toLowerCase(Locale.ROOT);
                String d = text(n.getContentDescription()).toLowerCase(Locale.ROOT);
                if (t.equals(needle) || d.equals(needle)) {
                    hit[0] = n;
                    return true;
                }
                if (hit[1] == null && (t.contains(needle) || d.contains(needle))) {
                    hit[1] = n;
                }
                return false;
            });
            if (exact) {
                break;
            }
        }
        AccessibilityNodeInfo node = hit[0] != null ? hit[0] : hit[1];
        return node == null ? null : new Element(node, display);
    }

    private static Element await(JSONObject a, int display, long timeout) throws Exception {
        long end = SystemClock.uptimeMillis() + timeout;
        while (true) {
            Element e = find(a, display);
            if (e != null) {
                return e;
            }
            if (SystemClock.uptimeMillis() > end) {
                throw new Agent.Fail("\"" + a.optString("text", "") + a.optString("res", "") + "\" never appeared. In front: " + front(display));
            }
            SystemClock.sleep(100);
        }
    }

    private static String waitFor(JSONObject a, int display) throws Exception {
        long timeout = Math.min(30_000, a.optLong("timeout_ms", 5000));
        if (a.optString("text").isEmpty() && a.optString("res").isEmpty()) {
            settle(display);
            return "The screen is idle.";
        }
        if (!a.optBoolean("gone")) {
            await(a, display, timeout);
            return "Found.";
        }
        long end = SystemClock.uptimeMillis() + timeout;
        while (find(a, display) != null) {
            if (SystemClock.uptimeMillis() > end) {
                throw new Agent.Fail("Still on screen after " + timeout + " ms.");
            }
            SystemClock.sleep(100);
        }
        return "Gone.";
    }

    static String front() throws Exception {
        return front(0);
    }

    static String front(int display) throws Exception {
        android.app.ActivityManager am = Env.service(Context.ACTIVITY_SERVICE);
        java.lang.reflect.Field on = android.app.TaskInfo.class.getField("displayId");
        for (android.app.ActivityManager.RunningTaskInfo t : am.getRunningTasks(50)) {
            if (on.getInt(t) == display && t.topActivity != null) {
                return t.topActivity.flattenToShortString();
            }
        }
        return "nothing";
    }

    // ---------------------------------------------------------------- acting

    private static String tap(JSONObject a, int display) throws Exception {
        boolean longPress = a.optBoolean("long");
        Element e = a.has("text") || a.has("res") ? await(a, display, a.optLong("timeout_ms", 5000)) : find(a, display);
        if (e == null) {
            touch(display, (float) a.getDouble("x"), (float) a.getDouble("y"), longPress);
            settle(display);
            return "Tapped.";
        }
        boolean direct = click(e, longPress);
        settle(display);
        return direct ? "Pressed directly." : "Tapped.";
    }

    /** Presses the element (or the clickable one around it) without a touch; false if it needed a touch. */
    private static boolean click(Element e, boolean longPress) throws Exception {
        int action = longPress ? AccessibilityNodeInfo.ACTION_LONG_CLICK : AccessibilityNodeInfo.ACTION_CLICK;
        for (AccessibilityNodeInfo n = e.node; n != null; n = n.getParent()) {
            if (longPress ? n.isLongClickable() : n.isClickable()) {
                if (n.performAction(action)) {
                    return true;
                }
                break;
            }
        }
        touch(e.display, e.bounds.exactCenterX(), e.bounds.exactCenterY(), longPress);
        return false;
    }

    private static String scroll(JSONObject a, int display) throws Exception {
        String direction = a.getString("direction");
        boolean forward = direction.equals("down") || direction.equals("right");
        if (!forward && !direction.equals("up") && !direction.equals("left")) {
            throw new Agent.Fail("direction must be up, down, left or right");
        }
        Element e = find(a, display);
        AccessibilityNodeInfo[] target = new AccessibilityNodeInfo[1];
        if (e != null) {
            for (AccessibilityNodeInfo n = e.node; n != null && target[0] == null; n = n.getParent()) {
                target[0] = n.isScrollable() ? n : null;
            }
        } else {
            int[] best = {0};
            for (AccessibilityNodeInfo root : roots(display)) {
                walk(root, n -> {
                    Rect r = new Rect();
                    n.getBoundsInScreen(r);
                    if (n.isScrollable() && r.width() * r.height() > best[0]) {
                        best[0] = r.width() * r.height();
                        target[0] = n;
                    }
                    return false;
                });
            }
        }
        AccessibilityNodeInfo.AccessibilityAction wanted = direction.equals("down") ? AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN
                : direction.equals("up") ? AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_UP
                : direction.equals("left") ? AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT
                : AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT;
        if (target[0] != null) {
            boolean vertical = direction.equals("up") || direction.equals("down");
            if (target[0].performAction(wanted.getId()) || vertical && target[0].performAction(forward
                    ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) {
                settle(display);
                return "Scrolled " + direction + ".";
            }
        }
        Rect r = new Rect();
        if (target[0] != null) {
            target[0].getBoundsInScreen(r);
        } else {
            DisplayMetrics m = new DisplayMetrics();
            ((android.hardware.display.DisplayManager) Env.service(Context.DISPLAY_SERVICE)).getDisplay(display).getRealMetrics(m);
            r.set(0, 0, m.widthPixels, m.heightPixels);
        }
        int dx = direction.equals("right") ? r.width() / 4 : direction.equals("left") ? -r.width() / 4 : 0;
        int dy = direction.equals("down") ? r.height() / 4 : direction.equals("up") ? -r.height() / 4 : 0;
        swipe(display, r.centerX() + dx, r.centerY() + dy, r.centerX() - dx, r.centerY() - dy, 250);
        settle(display);
        return "Swiped " + direction + ".";
    }

    private static String type(JSONObject a, int display) throws Exception {
        String value = a.getString("value");
        Element e = find(a, display);
        AccessibilityNodeInfo[] field = {e == null ? null : e.node};
        // a field just tapped may still be opening
        for (int n = 0; e == null && field[0] == null && n < 20; n++) {
            SystemClock.sleep(n == 0 ? 0 : 75);
            for (AccessibilityNodeInfo root : roots(display)) {
                AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
                if (focused != null && focused.isEditable()) {
                    field[0] = focused;
                    break;
                }
            }
        }
        if (field[0] == null) {
            throw new Agent.Fail("No text field has focus. Tap one first or pass element, text or res.");
        }
        if (a.optBoolean("append") && !field[0].isShowingHintText()) {
            value = text(field[0].getText()) + value;
        }
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
        if (!field[0].performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            throw new Agent.Fail("That field doesn't accept text.");
        }
        if (a.optBoolean("submit")) {
            field[0].performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            if (!field[0].performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId())) {
                key("ENTER", display, false);
            }
        }
        settle(display);
        return "Typed.";
    }

    static String key(String name, int display, boolean longPress) throws Exception {
        String n = name.trim().toUpperCase(Locale.ROOT).replaceFirst("^KEYCODE_", "");
        n = n.equals("RECENTS") ? "APP_SWITCH" : n;
        int code = n.matches("\\d+") ? Integer.parseInt(n) : KeyEvent.keyCodeFromString("KEYCODE_" + n);
        if (code == KeyEvent.KEYCODE_UNKNOWN) {
            throw new Agent.Fail("Unknown key " + name);
        }
        long now = SystemClock.uptimeMillis();
        inject(keyEvent(now, KeyEvent.ACTION_DOWN, code, 0, 0), display);
        if (longPress) {
            SystemClock.sleep(600);
            inject(keyEvent(now, KeyEvent.ACTION_DOWN, code, 1, KeyEvent.FLAG_LONG_PRESS), display);
        }
        inject(keyEvent(now, KeyEvent.ACTION_UP, code, 0, 0), display);
        return "Pressed " + n + ".";
    }

    private static KeyEvent keyEvent(long down, int action, int code, int repeat, int flags) {
        return new KeyEvent(down, SystemClock.uptimeMillis(), action, code, repeat, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                flags | KeyEvent.FLAG_FROM_SYSTEM, InputDevice.SOURCE_KEYBOARD);
    }

    private static void touch(int display, float x, float y, boolean longPress) throws Exception {
        long down = SystemClock.uptimeMillis();
        motion(display, MotionEvent.ACTION_DOWN, x, y, down);
        SystemClock.sleep(longPress ? 700 : 40);
        motion(display, MotionEvent.ACTION_UP, x, y, down);
    }

    private static void swipe(int display, float x1, float y1, float x2, float y2, int ms) throws Exception {
        long down = SystemClock.uptimeMillis();
        motion(display, MotionEvent.ACTION_DOWN, x1, y1, down);
        int steps = Math.max(2, ms / 12);
        for (int i = 1; i <= steps; i++) {
            SystemClock.sleep(12);
            float f = (float) i / steps;
            motion(display, MotionEvent.ACTION_MOVE, x1 + (x2 - x1) * f, y1 + (y2 - y1) * f, down);
        }
        motion(display, MotionEvent.ACTION_UP, x2, y2, down);
    }

    private static void motion(int display, int action, float x, float y, long down) throws Exception {
        MotionEvent.PointerProperties p = new MotionEvent.PointerProperties();
        p.toolType = MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords c = new MotionEvent.PointerCoords();
        c.x = x;
        c.y = y;
        c.size = 1;
        c.pressure = action == MotionEvent.ACTION_UP ? 0 : 1;
        inject(MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 1, new MotionEvent.PointerProperties[] {p},
                new MotionEvent.PointerCoords[] {c}, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0), display);
    }

    private static void inject(InputEvent event, int display) throws Exception {
        if (display > 0) {
            InputEvent.class.getMethod("setDisplayId", int.class).invoke(event, display);
        }
        InputManager im = Env.service(Context.INPUT_SERVICE);
        Object ok = InputManager.class.getMethod("injectInputEvent", InputEvent.class, int.class).invoke(im, event, 0);
        if (!Boolean.TRUE.equals(ok)) {
            throw new Agent.Fail(display > 0 ? "Nothing on the hidden screen takes input. Open an app there first." : "Android didn't accept the input.");
        }
    }

    // ---------------------------------------------------------------- pictures

    private static JSONObject screenshot(JSONObject a, int display) throws Exception {
        Bitmap shot = display > 0 && display == VScreen.id() ? VScreen.screenshot() : connect().takeScreenshot();
        if (shot == null) {
            throw new Agent.Fail("Android returned no picture (is the screen off?).");
        }
        int full = shot.getWidth();
        int width = Math.min(full, a.optInt("max_width", 1080));
        Bitmap soft = shot.getConfig() == Bitmap.Config.HARDWARE ? shot.copy(Bitmap.Config.ARGB_8888, false) : shot;
        Bitmap small = width == full ? soft : Bitmap.createScaledBitmap(soft, width, soft.getHeight() * width / full, true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        small.compress(Bitmap.CompressFormat.JPEG, a.optInt("quality", 70), out);
        return new JSONObject().put("jpeg", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)).put("scale", (double) full / width);
    }

    // ---------------------------------------------------------------- WhatsApp

    /** Opens the exact chat by number with the text filled in, then presses Send: no chat list, no searching. */
    private static String whatsappSend(JSONObject a, int display) throws Exception {
        String number = a.getString("number").replaceAll("\\D", "");
        String message = a.getString("message");
        Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                "https://wa.me/" + number + "?text=" + android.net.Uri.encode(message))).setPackage("com.whatsapp");
        Env.start(i, display);
        Element entry = await(new JSONObject().put("res", "entry"), display, 8000);
        long end = SystemClock.uptimeMillis() + 4000;
        while (!text(entry.node.getText()).trim().equals(message.trim())) {
            if (SystemClock.uptimeMillis() > end) {
                throw new Agent.Fail("The message box doesn't hold this message. Nothing was sent.");
            }
            SystemClock.sleep(100);
            entry = await(new JSONObject().put("res", "entry"), display, 1000);
        }
        click(await(new JSONObject().put("res", "send"), display, 3000), false);
        end = SystemClock.uptimeMillis() + 4000;
        while (SystemClock.uptimeMillis() < end) {
            Element after = find(new JSONObject().put("res", "entry"), display);
            if (after != null && !text(after.node.getText()).trim().equals(message.trim())) {
                return "Sent.";
            }
            SystemClock.sleep(100);
        }
        throw new Agent.Fail("Pressed Send, but the message is still in the box. Check the chat.");
    }
}
