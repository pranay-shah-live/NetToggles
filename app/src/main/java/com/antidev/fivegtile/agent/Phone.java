package com.antidev.fivegtile.agent;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.Location;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.telecom.TelecomManager;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

/** Phone functions that need no screen: each is a direct Android API call or one shell command. */
@SuppressLint({"MissingPermission", "PrivateApi", "NewApi", "BlockedPrivateApi", "SoonBlockedPrivateApi"})
final class Phone {
    static final Object UNKNOWN = new Object();
    private static final Uri DATA = Uri.parse("content://com.android.contacts/data");

    // the same network masks as NetToggle's 5G switch
    private static final String MASK_4G = "01001101001110000111";
    private static final String MASK_5G = "11001101001110000111";

    private Phone() {}

    static Object run(String op, JSONObject a) throws Throwable {
        switch (op) {
            case "status":
                return status();
            case "torch":
                return torch(a);
            case "volume":
                return volume(a);
            case "ringer":
                return ringer(a);
            case "mic_mute":
                audio().setMicrophoneMute(a.getBoolean("on"));
                return "Microphone " + (audio().isMicrophoneMute() ? "muted." : "on.");
            case "media":
                return media(a);
            case "notifications":
                return notifications(a);
            case "notification_action":
                return notificationAction(a);
            case "call":
                return call(a);
            case "whatsapp_call":
                return whatsappCall(a);
            case "sms_send":
                return smsSend(a);
            case "sms_list":
                return Env.query(Uri.parse("content://sms"), new String[] {"address", "body", "date", "type", "read"},
                        a.has("from") ? "address LIKE ?" : null, a.has("from") ? new String[] {"%" + a.getString("from") + "%"} : null,
                        "date DESC", a.optInt("limit", 20));
            case "contacts":
                return contacts(a);
            case "call_log":
                return Env.query(Uri.parse("content://call_log/calls"), new String[] {"name", "number", "date", "duration", "type"},
                        null, null, "date DESC", a.optInt("limit", 20));
            case "calendar":
                return calendar(a);
            case "calendar_add":
                return calendarAdd(a);
            case "clipboard":
                return clipboard(a);
            case "location":
                return location();
            case "apps":
                return apps(a);
            case "launch":
                return launch(a);
            case "intent": {
                Intent i = Env.intent(a);
                if (a.optBoolean("broadcast")) {
                    throw new Agent.Fail("Use shell 'am broadcast' for broadcasts.");
                }
                int display = display(a);
                Env.start(i, display);
                if (display > 0) {
                    Ui.awaitApp(display, i.getPackage());
                }
                return "Opened.";
            }
            case "share":
                return share(a);
            case "setting":
                if (a.has("value")) {
                    Env.putSetting(a.getString("table"), a.getString("key"), a.getString("value"));
                }
                return Env.setting(a.getString("table"), a.getString("key"));
            case "toggle":
                return toggle(a);
            case "sims":
                return sims();
            case "sim":
                return sim(a);
            default:
                return UNKNOWN;
        }
    }

    private static int display(JSONObject a) throws Exception {
        return a.optBoolean("hidden") ? VScreen.start() : a.optInt("display", 0);
    }

    // ---------------------------------------------------------------- state

    private static JSONObject status() throws Exception {
        BatteryManager battery = Env.service(Context.BATTERY_SERVICE);
        PowerManager power = Env.service(Context.POWER_SERVICE);
        return new JSONObject()
                .put("battery", battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
                .put("charging", battery.isCharging())
                .put("screen_on", power.isInteractive())
                .put("in_front", Ui.front())
                .put("wifi", "1".equals(Env.setting("global", "wifi_on")) || "2".equals(Env.setting("global", "wifi_on")))
                .put("bluetooth", "1".equals(Env.setting("global", "bluetooth_on")))
                .put("mobile_data", "1".equals(Env.setting("global", "mobile_data")))
                .put("airplane", "1".equals(Env.setting("global", "airplane_mode_on")))
                .put("battery_saver", power.isPowerSaveMode())
                .put("dnd", !"0".equals(Env.setting("global", "zen_mode")))
                .put("torch", torchOn())
                .put("ringer", ringerName())
                .put("hidden_screen", VScreen.id());
    }

    // ---------------------------------------------------------------- torch

    private static HandlerThread torchThread;
    private static volatile Boolean torchState;
    private static volatile boolean held;
    private static CountDownLatch torchKnown = new CountDownLatch(1);

    static boolean torchHeld() {
        return held;
    }

    private static CameraManager camera() throws Exception {
        CameraManager cm = Env.service(Context.CAMERA_SERVICE);
        synchronized (Phone.class) {
            if (torchThread == null) {
                torchThread = new HandlerThread("torch");
                torchThread.start();
                String id = torchId(cm);
                cm.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override
                    public void onTorchModeChanged(String camera, boolean on) {
                        if (camera.equals(id)) {
                            torchState = on;
                            held = held && on; // switched off elsewhere: nothing left to hold
                            torchKnown.countDown();
                        }
                    }
                }, new Handler(torchThread.getLooper()));
            }
        }
        return cm;
    }

    private static String torchId(CameraManager cm) throws Exception {
        for (String id : cm.getCameraIdList()) {
            if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                return id;
            }
        }
        throw new Agent.Fail("No torch on this phone.");
    }

    private static boolean torchOn() throws Exception {
        camera();
        torchKnown.await(1, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(torchState);
    }

    private static String torch(JSONObject a) throws Exception {
        CameraManager cm = camera();
        boolean now = torchOn();
        String want = a.optString("state", "toggle");
        if (want.equals("status")) {
            return now ? "Torch is on." : "Torch is off.";
        }
        boolean on = want.equals("toggle") ? !now : want.equals("on");
        cm.setTorchMode(torchId(cm), on);
        held = on;
        for (int i = 0; i < 50 && !Boolean.valueOf(on).equals(torchState); i++) {
            Thread.sleep(10);
        }
        if (!Boolean.valueOf(on).equals(torchState)) {
            throw new Agent.Fail("Android didn't confirm the torch change.");
        }
        return on ? "Torch is on." : "Torch is off.";
    }

    // ---------------------------------------------------------------- sound

    private static AudioManager audioManager;

    /** Built on our own context: the cached one would call as package "android" and be refused. */
    private static synchronized AudioManager audio() throws Exception {
        if (audioManager == null) {
            java.lang.reflect.Constructor<AudioManager> c = AudioManager.class.getDeclaredConstructor(Context.class);
            c.setAccessible(true);
            audioManager = c.newInstance(Env.context);
        }
        return audioManager;
    }

    private static int stream(String name) {
        int i = Arrays.asList("call", "system", "ring", "media", "alarm", "notification").indexOf(name);
        if (i < 0) {
            throw new Agent.Fail("Unknown volume " + name);
        }
        return i;
    }

    private static JSONObject volume(JSONObject a) throws Exception {
        AudioManager am = audio();
        if (a.has("percent")) {
            int s = stream(a.optString("stream", "media"));
            int min = am.getStreamMinVolume(s);
            int max = am.getStreamMaxVolume(s);
            int percent = Math.max(0, Math.min(100, a.getInt("percent")));
            am.setStreamVolume(s, min + Math.round((max - min) * percent / 100f), 0);
        }
        JSONObject out = new JSONObject();
        for (String name : new String[] {"media", "ring", "notification", "alarm", "call"}) {
            int s = stream(name);
            out.put(name, am.getStreamVolume(s) + "/" + am.getStreamMaxVolume(s));
        }
        return out;
    }

    private static String ringerName() throws Exception {
        return new String[] {"silent", "vibrate", "normal"}[audio().getRingerMode()];
    }

    private static String ringer(JSONObject a) throws Exception {
        if (a.has("mode")) {
            int mode = Arrays.asList("silent", "vibrate", "normal").indexOf(a.getString("mode"));
            if (mode < 0) {
                throw new Agent.Fail("mode must be silent, vibrate or normal");
            }
            audio().setRingerMode(mode);
        }
        return ringerName();
    }

    // ---------------------------------------------------------------- media

    private static Object media(JSONObject a) throws Exception {
        MediaSessionManager manager = Env.service(Context.MEDIA_SESSION_SERVICE);
        List<MediaController> sessions = manager.getActiveSessions(null);
        String app = a.optString("package");
        MediaController target = null;
        for (MediaController c : sessions) {
            if (app.isEmpty() || c.getPackageName().equals(app)) {
                target = target == null || !playing(target) && playing(c) ? c : target;
            }
        }
        String action = a.optString("action", "status");
        if (action.equals("status")) {
            JSONArray out = new JSONArray();
            for (MediaController c : sessions) {
                MediaMetadata m = c.getMetadata();
                out.put(new JSONObject().put("app", c.getPackageName()).put("playing", playing(c))
                        .put("title", m == null ? null : m.getString(MediaMetadata.METADATA_KEY_TITLE))
                        .put("artist", m == null ? null : m.getString(MediaMetadata.METADATA_KEY_ARTIST)));
            }
            return out;
        }
        if (action.equals("search")) {
            String query = a.getString("query");
            if (target != null && target.getPlaybackState() != null
                    && (target.getPlaybackState().getActions() & PlaybackState.ACTION_PLAY_FROM_SEARCH) != 0) {
                target.getTransportControls().playFromSearch(query, null);
            } else {
                Intent i = new Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH").putExtra("query", query)
                        .putExtra("android.intent.extra.focus", "vnd.android.cursor.item/*");
                if (!app.isEmpty()) {
                    i.setPackage(app);
                }
                Env.start(i, display(a));
            }
            for (int n = 0; n < 60; n++) {
                Thread.sleep(100);
                for (MediaController c : manager.getActiveSessions(null)) {
                    if ((app.isEmpty() || c.getPackageName().equals(app)) && playing(c) && c.getMetadata() != null) {
                        return "Playing " + c.getMetadata().getString(MediaMetadata.METADATA_KEY_TITLE) + ".";
                    }
                }
            }
            throw new Agent.Fail("The search was sent, but nothing started playing.");
        }
        if (target == null) {
            throw new Agent.Fail("No app has media open.");
        }
        MediaController.TransportControls t = target.getTransportControls();
        switch (action) {
            case "play":
                t.play();
                break;
            case "pause":
                t.pause();
                break;
            case "toggle":
                if (playing(target)) {
                    t.pause();
                } else {
                    t.play();
                }
                break;
            case "next":
                t.skipToNext();
                break;
            case "previous":
                t.skipToPrevious();
                break;
            case "stop":
                t.stop();
                break;
            case "seek":
                t.seekTo(a.getLong("seconds") * 1000);
                break;
            default:
                throw new Agent.Fail("Unknown media action " + action);
        }
        return "Sent " + action + " to " + target.getPackageName() + ".";
    }

    private static boolean playing(MediaController c) {
        return c.getPlaybackState() != null && c.getPlaybackState().getState() == PlaybackState.STATE_PLAYING;
    }

    // ---------------------------------------------------------------- notifications

    private static final class Listener extends NotificationListenerService {
        final CountDownLatch connected = new CountDownLatch(1);

        @Override
        public void onListenerConnected() {
            connected.countDown();
        }
    }

    private static Listener listener;

    /** Registered on demand and dropped with the screen connection, so notifications don't wake the engine. */
    private static synchronized Listener listener() throws Exception {
        if (listener == null) {
            Listener l = new Listener();
            NotificationListenerService.class.getMethod("registerAsSystemService", Context.class, ComponentName.class, int.class)
                    .invoke(l, Env.context, new ComponentName(Env.SHELL, "NetToggleAgent"), -1);
            if (!l.connected.await(3, TimeUnit.SECONDS)) {
                unregister(l);
                throw new Agent.Fail("Android didn't open the notification list.");
            }
            listener = l;
        }
        return listener;
    }

    private static void unregister(Listener l) {
        Env.quietly(() -> NotificationListenerService.class.getMethod("unregisterAsSystemService").invoke(l));
    }

    static synchronized void release() {
        if (listener != null) {
            unregister(listener);
            listener = null;
        }
    }

    private static JSONArray notifications(JSONObject a) throws Exception {
        JSONArray out = new JSONArray();
        String app = a.optString("package");
        for (StatusBarNotification s : listener().getActiveNotifications()) {
            Notification n = s.getNotification();
            boolean summary = (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0;
            if (!app.isEmpty() && !s.getPackageName().equals(app) || !a.optBoolean("all") && (summary || s.isOngoing())) {
                continue;
            }
            CharSequence big = n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
            CharSequence text = big != null ? big : n.extras.getCharSequence(Notification.EXTRA_TEXT);
            JSONArray actions = new JSONArray();
            boolean reply = false;
            if (n.actions != null) {
                for (Notification.Action x : n.actions) {
                    actions.put(String.valueOf(x.title));
                    reply |= replyInput(x) != null;
                }
            }
            out.put(new JSONObject().put("key", s.getKey()).put("app", s.getPackageName()).put("time", s.getPostTime())
                    .put("title", String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE, "")))
                    .put("text", text == null ? "" : text.toString()).put("actions", actions).put("can_reply", reply));
        }
        return out;
    }

    private static RemoteInput replyInput(Notification.Action action) {
        if (action.getRemoteInputs() != null) {
            for (RemoteInput r : action.getRemoteInputs()) {
                if (r.getAllowFreeFormInput()) {
                    return r;
                }
            }
        }
        return null;
    }

    private static String notificationAction(JSONObject a) throws Exception {
        String key = a.getString("key");
        StatusBarNotification[] found = listener().getActiveNotifications(new String[] {key});
        if (found == null || found.length == 0) {
            throw new Agent.Fail("That notification is gone.");
        }
        Notification n = found[0].getNotification();
        String action = a.getString("action");
        Bundle options = android.app.ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle();
        switch (action) {
            case "dismiss":
                listener().cancelNotification(key);
                return "Dismissed.";
            case "open":
                if (n.contentIntent == null) {
                    throw new Agent.Fail("That notification opens nothing.");
                }
                send(n.contentIntent, null, options);
                return "Opened.";
            case "reply":
                if (n.actions != null) {
                    for (Notification.Action x : n.actions) {
                        RemoteInput input = replyInput(x);
                        if (input != null) {
                            Intent fill = new Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
                            Bundle results = new Bundle();
                            results.putCharSequence(input.getResultKey(), a.getString("text"));
                            RemoteInput.addResultsToIntent(x.getRemoteInputs(), fill, results);
                            send(x.actionIntent, fill, options);
                            return "Reply handed to " + found[0].getPackageName() + ".";
                        }
                    }
                }
                throw new Agent.Fail("That notification takes no reply.");
            default:
                if (n.actions != null) {
                    for (Notification.Action x : n.actions) {
                        if (action.equalsIgnoreCase(String.valueOf(x.title))) {
                            send(x.actionIntent, null, options);
                            return "Pressed " + x.title + ".";
                        }
                    }
                }
                throw new Agent.Fail("That notification has no button " + action + ".");
        }
    }

    private static void send(PendingIntent intent, Intent fill, Bundle options) throws Exception {
        intent.send(Env.context, 0, fill, null, null, null, options);
    }

    // ---------------------------------------------------------------- calls and messages

    private static String call(JSONObject a) throws Exception {
        TelecomManager telecom = Env.service(Context.TELECOM_SERVICE);
        String action = a.optString("action", "status");
        switch (action) {
            case "dial": {
                Bundle extras = new Bundle();
                extras.putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, a.optBoolean("speaker"));
                telecom.placeCall(Uri.fromParts("tel", a.getString("number"), null), extras);
                return "Calling.";
            }
            case "answer":
                telecom.acceptRingingCall();
                return "Answered.";
            case "end":
                if (!telecom.endCall()) {
                    throw new Agent.Fail("No call to end.");
                }
                return "Call ended.";
            case "silence":
                telecom.silenceRinger();
                return "Ringing silenced.";
            case "status":
                return telecom.isInCall() ? "In a call." : "No call.";
            default:
                throw new Agent.Fail("Unknown call action " + action);
        }
    }

    private static String digits(String number) {
        return number.replaceAll("\\D", "");
    }

    /** WhatsApp stores a "call" row per contact; opening the row starts the call with no taps. */
    private static String whatsappCall(JSONObject a) throws Exception {
        String type = "vnd.android.cursor.item/vnd.com.whatsapp." + (a.optBoolean("video") ? "video" : "voip") + ".call";
        String number = digits(a.getString("number"));
        if (number.length() < 7) {
            throw new Agent.Fail("Give the full number.");
        }
        JSONArray rows = Env.query(DATA, new String[] {"_id", "data1", "display_name"}, "mimetype=?", new String[] {type}, null, 5000);
        JSONObject match = null;
        for (int i = 0; i < rows.length(); i++) {
            String jid = digits(rows.getJSONObject(i).optString("data1").split("@")[0]);
            if (jid.equals(number) || number.length() >= 10 && jid.endsWith(number)) {
                if (match != null && !match.optString("data1").equals(rows.getJSONObject(i).optString("data1"))) {
                    throw new Agent.Fail("Several WhatsApp contacts match. Give the number with country code.");
                }
                match = rows.getJSONObject(i);
            }
        }
        if (match == null) {
            throw new Agent.Fail("That number isn't a saved WhatsApp contact.");
        }
        Intent i = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.withAppendedPath(DATA, String.valueOf(match.getLong("_id"))), type).setPackage("com.whatsapp");
        Env.start(i, 0);
        return "Calling " + match.optString("display_name") + " on WhatsApp.";
    }

    private static String smsSend(JSONObject a) throws Exception {
        int sub = a.has("slot") ? subId(a.getInt("slot")) : SmsManager.getDefaultSmsSubscriptionId();
        SmsManager sms = SmsManager.getSmsManagerForSubscriptionId(sub);
        sms.sendMultipartTextMessage(a.getString("number"), null, sms.divideMessage(a.getString("message")), null, null);
        return "Text handed to the network.";
    }

    private static JSONArray contacts(JSONObject a) throws Exception {
        String like = "%" + a.optString("query") + "%";
        return Env.query(Uri.parse("content://com.android.contacts/data/phones"), new String[] {"display_name", "data1", "contact_id"},
                "display_name LIKE ? OR data1 LIKE ? OR data4 LIKE ?", new String[] {like, like, like}, "display_name", a.optInt("limit", 20));
    }

    // ---------------------------------------------------------------- calendar

    private static JSONArray calendar(JSONObject a) throws Exception {
        long from = a.optLong("from", System.currentTimeMillis());
        long to = a.optLong("to", from + 86_400_000L);
        return Env.query(Uri.parse("content://com.android.calendar/instances/when/" + from + "/" + to),
                new String[] {"event_id", "title", "begin", "end", "allDay", "eventLocation", "calendar_displayName"},
                "visible=1", null, "begin ASC", a.optInt("limit", 50));
    }

    private static String calendarAdd(JSONObject a) throws Exception {
        JSONArray calendars = Env.query(Uri.parse("content://com.android.calendar/calendars"), new String[] {"_id", "isPrimary"},
                "calendar_access_level>=500 AND visible=1", null, "isPrimary DESC, _id", 1);
        if (calendars.length() == 0) {
            throw new Agent.Fail("No calendar to write to.");
        }
        ContentValues v = new ContentValues();
        v.put("calendar_id", calendars.getJSONObject(0).getLong("_id"));
        v.put("title", a.getString("title"));
        v.put("dtstart", a.getLong("start"));
        v.put("dtend", a.optLong("end", a.getLong("start") + 3_600_000L));
        v.put("eventTimezone", java.util.TimeZone.getDefault().getID());
        v.put("eventLocation", a.optString("location"));
        v.put("description", a.optString("notes"));
        Uri made = Env.insert(Uri.parse("content://com.android.calendar/events"), v);
        if (made == null) {
            throw new Agent.Fail("The calendar refused the event.");
        }
        return "Added event " + made.getLastPathSegment() + ".";
    }

    // ---------------------------------------------------------------- clipboard, location, apps

    private static String clipboard(JSONObject a) throws Exception {
        ClipboardManager[] c = new ClipboardManager[1];
        CountDownLatch ready = new CountDownLatch(1);
        new Handler(Looper.getMainLooper()).post(() -> { // this manager must be created on the main thread
            c[0] = Env.service(Context.CLIPBOARD_SERVICE);
            ready.countDown();
        });
        if (!ready.await(2, TimeUnit.SECONDS) || c[0] == null) {
            throw new Agent.Fail("No clipboard.");
        }
        if (a.has("text")) {
            c[0].setPrimaryClip(ClipData.newPlainText("text", a.getString("text")));
            return "Copied.";
        }
        ClipData clip = c[0].getPrimaryClip();
        return clip == null || clip.getItemCount() == 0 ? "" : String.valueOf(clip.getItemAt(0).coerceToText(Env.context));
    }

    private static JSONObject location() throws Exception {
        LocationManager lm = Env.service(Context.LOCATION_SERVICE);
        Location best = null;
        for (String provider : lm.getAllProviders()) {
            Location l = lm.getLastKnownLocation(provider);
            if (l != null && (best == null || l.getTime() > best.getTime())) {
                best = l;
            }
        }
        if (best == null || System.currentTimeMillis() - best.getTime() > 5 * 60_000L) {
            Location[] fix = new Location[1];
            CountDownLatch done = new CountDownLatch(1);
            String provider = lm.getAllProviders().contains("fused") ? "fused" : "network";
            android.os.CancellationSignal cancel = new android.os.CancellationSignal();
            lm.getCurrentLocation(provider, cancel, Runnable::run, l -> { // one fix, then the radios rest again
                fix[0] = l;
                done.countDown();
            });
            if (!done.await(12, TimeUnit.SECONDS)) {
                cancel.cancel();
            }
            best = fix[0] != null ? fix[0] : best;
        }
        if (best == null) {
            throw new Agent.Fail("The phone couldn't get a location (is Location on?).");
        }
        return new JSONObject().put("lat", best.getLatitude()).put("lon", best.getLongitude()).put("accuracy_m", best.getAccuracy())
                .put("age_s", (System.currentTimeMillis() - best.getTime()) / 1000);
    }

    private static List<ResolveInfo> launchers() {
        return Env.context.getPackageManager()
                .queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    }

    private static final Map<String, String> labels = new ConcurrentHashMap<>();

    /** Reading a label opens that app's resources, so each is read once. */
    private static String label(ResolveInfo r) {
        String key = r.activityInfo.packageName + "/" + r.activityInfo.name;
        String known = labels.get(key);
        if (known == null) {
            known = String.valueOf(r.loadLabel(Env.context.getPackageManager()));
            labels.put(key, known);
        }
        return known;
    }

    private static JSONArray apps(JSONObject a) throws Exception {
        String q = a.optString("query").toLowerCase(Locale.ROOT);
        JSONArray out = new JSONArray();
        for (ResolveInfo r : launchers()) {
            ApplicationInfo info = r.activityInfo.applicationInfo;
            String label = label(r);
            if (label.toLowerCase(Locale.ROOT).contains(q) || info.packageName.contains(q)) {
                out.put(new JSONObject().put("name", label).put("package", info.packageName));
            }
        }
        return out;
    }

    /** By package, or by the name under the icon. */
    private static String launch(JSONObject a) throws Exception {
        String app = a.getString("app").trim();
        ResolveInfo exact = null;
        for (ResolveInfo r : launchers()) {
            if (r.activityInfo.packageName.equals(app)) {
                exact = r;
                break;
            }
        }
        ResolveInfo partial = null;
        for (ResolveInfo r : exact == null ? launchers() : new java.util.ArrayList<ResolveInfo>()) {
            String label = label(r);
            if (label.equalsIgnoreCase(app)) {
                exact = exact == null ? r : exact;
            } else if (label.toLowerCase(Locale.ROOT).contains(app.toLowerCase(Locale.ROOT))) {
                partial = partial == null ? r : partial;
            }
        }
        ResolveInfo hit = exact != null ? exact : partial;
        if (hit == null) {
            throw new Agent.Fail("No app called " + app + ".");
        }
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(hit.activityInfo.packageName, hit.activityInfo.name))
                .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        int display = display(a);
        Env.start(i, display);
        if (display > 0) {
            Ui.awaitApp(display, hit.activityInfo.packageName);
        } else {
            for (int n = 0; n < 40 && !Ui.front().startsWith(hit.activityInfo.packageName + "/"); n++) {
                Thread.sleep(50);
            }
        }
        return "Opened " + label(hit) + ".";
    }

    /** Opens the share sheet, or one app, with a file already on the phone. */
    private static String share(JSONObject a) throws Exception {
        String path = a.getString("path").replaceFirst("^/sdcard/", "/storage/emulated/0/");
        if (!new java.io.File(path).isFile()) {
            throw new Agent.Fail("No file at " + path);
        }
        Env.sh("content call --uri content://media --method scan_file --arg " + quote(path));
        JSONArray rows = Env.query(Uri.parse("content://media/external/file"), new String[] {"_id", "mime_type"}, "_data=?",
                new String[] {path}, null, 1);
        if (rows.length() == 0) {
            throw new Agent.Fail("Android didn't index " + path);
        }
        String mime = rows.getJSONObject(0).optString("mime_type", "*/*");
        Uri uri = Uri.parse("content://media/external/file/" + rows.getJSONObject(0).getLong("_id"));
        Intent i = new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri("", uri)); // carries the read permission along
        if (!a.optString("package").isEmpty()) {
            i.setPackage(a.getString("package"));
        }
        Env.start(i, display(a));
        return "Share opened.";
    }

    static String quote(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    // ---------------------------------------------------------------- switches

    private static String toggle(JSONObject a) throws Exception {
        boolean on = a.getBoolean("on");
        String what = a.getString("what");
        switch (what) {
            case "wifi":
                Env.sh("cmd wifi set-wifi-enabled " + (on ? "enabled" : "disabled"));
                break;
            case "mobile_data":
                Env.sh("svc data " + (on ? "enable" : "disable"));
                break;
            case "bluetooth":
                Env.sh("cmd bluetooth_manager " + (on ? "enable" : "disable"));
                break;
            case "airplane":
                Env.sh("cmd connectivity airplane-mode " + (on ? "enable" : "disable"));
                break;
            case "nfc":
                Env.sh("cmd nfc " + (on ? "enable-nfc" : "disable-nfc"));
                break;
            case "location":
                Env.sh("cmd location set-location-enabled " + on);
                break;
            case "battery_saver":
                Env.sh("cmd power set-mode " + (on ? 1 : 0));
                break;
            case "dark_mode":
                Env.sh("cmd uimode night " + (on ? "yes" : "no"));
                break;
            case "dnd":
                Env.sh("cmd notification set_dnd " + (on ? "priority" : "off"));
                break;
            case "data_saver":
                Env.sh("cmd netpolicy set restrict-background " + on);
                break;
            case "auto_rotate":
                Env.putSetting("system", "accelerometer_rotation", on ? "1" : "0");
                break;
            case "auto_brightness":
                Env.putSetting("system", "screen_brightness_mode", on ? "1" : "0");
                break;
            default:
                throw new Agent.Fail("Unknown switch " + what);
        }
        return what + (on ? " on." : " off.");
    }

    // ---------------------------------------------------------------- SIMs

    private static JSONArray sims() throws Exception {
        Object isub = Env.binderService("isub", "com.android.internal.telephony.ISub");
        int data = (Integer) Env.call(isub, "getDefaultDataSubId");
        JSONArray out = new JSONArray();
        // "available" also lists a SIM that is switched off
        for (Object o : (List<?>) Env.call(isub, "getAvailableSubscriptionInfoList", Env.SHELL, null)) {
            SubscriptionInfo s = (SubscriptionInfo) o;
            if (s.getSimSlotIndex() >= 0) {
                out.put(new JSONObject().put("slot", s.getSimSlotIndex() + 1).put("sub_id", s.getSubscriptionId())
                        .put("name", String.valueOf(s.getDisplayName())).put("carrier", String.valueOf(s.getCarrierName()))
                        .put("on", Env.call(s, "areUiccApplicationsEnabled")).put("data", s.getSubscriptionId() == data));
            }
        }
        return out;
    }

    /** slot is 1 or 2, as shown on the phone. */
    private static int subId(int slot) throws Exception {
        JSONArray sims = sims();
        for (int i = 0; i < sims.length(); i++) {
            if (sims.getJSONObject(i).getInt("slot") == slot) {
                return sims.getJSONObject(i).getInt("sub_id");
            }
        }
        throw new Agent.Fail("No SIM in slot " + slot + ".");
    }

    private static String sim(JSONObject a) throws Exception {
        int slot = a.getInt("slot");
        int sub = subId(slot);
        Object isub = Env.binderService("isub", "com.android.internal.telephony.ISub");
        String action = a.getString("action");
        switch (action) {
            case "on":
            case "off":
                Env.call(isub, "setUiccApplicationsEnabled", action.equals("on"), sub);
                return "SIM " + slot + " " + action + ".";
            case "use_for_data":
                Env.call(isub, "setDefaultDataSubId", sub);
                return "SIM " + slot + " carries mobile data.";
            case "5g_on":
            case "5g_off": {
                int slotIndex = slot - 1;
                String bits = Env.sh("cmd phone get-allowed-network-types-for-users -s " + slotIndex);
                return setFiveG(slot, slotIndex, action.equals("5g_on"), bits);
            }
            default:
                throw new Agent.Fail("Unknown SIM action " + action);
        }
    }

    private static String setFiveG(int slot, int slotIndex, boolean on, String current) throws Exception {
        String mask = on ? MASK_5G : MASK_4G;
        Env.sh("cmd phone set-allowed-network-types-for-users -s " + slotIndex + " " + mask);
        return "5G " + (on ? "on" : "off") + " for SIM " + slot + " (was " + current + ").";
    }
}
