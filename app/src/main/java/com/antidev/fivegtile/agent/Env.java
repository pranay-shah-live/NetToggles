package com.antidev.fivegtile.agent;

import android.annotation.SuppressLint;
import android.app.ActivityOptions;
import android.app.Application;
import android.app.Instrumentation;
import android.content.AttributionSource;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A shell-package Context and the system calls behind it, built by reflection (the approach scrcpy uses). */
@SuppressLint({"PrivateApi", "DiscouragedPrivateApi", "SoonBlockedPrivateApi", "BlockedPrivateApi", "NewApi"})
final class Env {
    static final String SHELL = "com.android.shell";
    static final int USER_CURRENT = -2;
    static Context context;

    private Env() {}

    /** Must run on the main (Looper) thread. */
    static void init() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Constructor<?> ctor = at.getDeclaredConstructor();
            ctor.setAccessible(true);
            Object thread = ctor.newInstance();
            set(at, thread, "sCurrentActivityThread", thread);
            set(at, thread, "mSystemThread", true);
            quietly(() -> {
                Constructor<?> c = Class.forName("android.app.ConfigurationController")
                        .getDeclaredConstructor(Class.forName("android.app.ActivityThreadInternal"));
                c.setAccessible(true);
                set(at, thread, "mConfigurationController", c.newInstance(thread));
            });
            quietly(() -> {
                Class<?> bind = Class.forName("android.app.ActivityThread$AppBindData");
                Constructor<?> c = bind.getDeclaredConstructor();
                c.setAccessible(true);
                Object data = c.newInstance();
                ApplicationInfo info = new ApplicationInfo();
                info.packageName = SHELL;
                set(bind, data, "appInfo", info);
                set(at, thread, "mBoundApplication", data);
            });
            // media, wifi and other updatable modules register their managers here
            quietly(() -> at.getMethod("initializeMainlineModules").invoke(null));
            context = new ShellContext((Context) at.getMethod("getSystemContext").invoke(thread));
            quietly(() -> set(at, thread, "mInitialApplication", Instrumentation.newApplication(Application.class, context)));
        } catch (Exception e) {
            throw new IllegalStateException("No shell context", e);
        }
    }

    interface Action {
        void run() throws Exception;
    }

    static void quietly(Action action) {
        try {
            action.run();
        } catch (Exception e) {
            Log.i(Agent.TAG, "skipped: " + e);
        }
    }

    static void set(Class<?> type, Object target, String field, Object value) throws Exception {
        Field f = type.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static final class ShellContext extends ContextWrapper {
        ShellContext(Context base) {
            super(base);
        }

        @Override
        public String getPackageName() {
            return SHELL;
        }

        @Override
        public String getOpPackageName() {
            return SHELL;
        }

        @Override
        public Context getApplicationContext() {
            return this;
        }

        @Override
        public AttributionSource getAttributionSource() {
            return attribution();
        }

        @Override
        public Object getSystemService(String name) {
            Object service = super.getSystemService(name);
            if (service != null) {
                // these managers send their context's package along: make it ours
                Class<?> type = service.getClass();
                try {
                    Field f = type.getDeclaredField("mContext");
                    f.setAccessible(true);
                    f.set(service, this);
                } catch (Exception ignored) {
                    // this manager keeps no context
                }
            }
            return service;
        }
    }

    static AttributionSource attribution() {
        int uid = android.os.Process.myUid();
        return new AttributionSource.Builder(uid).setPackageName(uid == 2000 ? SHELL : null).build();
    }

    @SuppressWarnings("unchecked")
    static <T> T service(String name) {
        T s = (T) context.getSystemService(name);
        if (s == null) {
            throw new Agent.Fail("This phone has no " + name + " service.");
        }
        return s;
    }

    static Object binderService(String name, String iface) throws Exception {
        Object binder = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        return Class.forName(iface + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, binder);
    }

    /** Finds a method by name and calls it: parameters are matched by count. */
    static Object call(Object target, String name, Object... args) throws Exception {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterTypes().length == args.length) {
                m.setAccessible(true);
                return m.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "." + name + "/" + args.length);
    }

    // ---------------------------------------------------------------- shell

    static String sh(String command) throws Exception {
        Process p = new ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start();
        p.getOutputStream().close();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        try (InputStream in = p.getInputStream()) {
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        }
        int code = p.waitFor();
        String text = out.toString("UTF-8").trim();
        if (code != 0) {
            throw new Agent.Fail(text.isEmpty() ? "Exit code " + code : text);
        }
        return text;
    }

    // ---------------------------------------------------------------- content providers

    interface ProviderCall<T> {
        T run(Object provider) throws Exception;
    }

    /** Android refuses normal provider access from a bare process; the shell may ask for the binder itself. */
    static <T> T withProvider(String authority, ProviderCall<T> call) throws Exception {
        Object am = binderService("activity", "android.app.IActivityManager");
        IBinder token = new Binder();
        Object holder = am.getClass().getMethod("getContentProviderExternal", String.class, int.class, IBinder.class, String.class)
                .invoke(am, authority, 0, token, authority);
        if (holder == null) {
            throw new Agent.Fail("No provider " + authority);
        }
        Field f = holder.getClass().getDeclaredField("provider");
        f.setAccessible(true);
        try {
            return call.run(f.get(holder));
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        } finally {
            quietly(() -> am.getClass().getMethod("removeContentProviderExternalAsUser", String.class, IBinder.class, int.class)
                    .invoke(am, authority, token, 0));
        }
    }

    static JSONArray query(Uri uri, String[] columns, String where, String[] whereArgs, String sort, int limit) throws Exception {
        return withProvider(uri.getAuthority(), provider -> {
            Bundle args = new Bundle();
            args.putString("android:query-arg-sql-selection", where);
            args.putStringArray("android:query-arg-sql-selection-args", whereArgs);
            args.putString("android:query-arg-sql-sort-order", sort);
            Method m = null;
            for (Method candidate : provider.getClass().getMethods()) {
                Class<?>[] p = candidate.getParameterTypes();
                if (candidate.getName().equals("query") && p.length == 5 && p[0] == AttributionSource.class) {
                    m = candidate;
                }
            }
            if (m == null) {
                throw new NoSuchMethodException("IContentProvider.query");
            }
            JSONArray rows = new JSONArray();
            try (Cursor c = (Cursor) m.invoke(provider, attribution(), uri, columns, args, null)) {
                while (c != null && c.moveToNext() && rows.length() < limit) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < c.getColumnCount(); i++) {
                        if (!c.isNull(i) && c.getType(i) != Cursor.FIELD_TYPE_BLOB) {
                            row.put(c.getColumnName(i), c.getType(i) == Cursor.FIELD_TYPE_INTEGER ? (Object) c.getLong(i) : c.getString(i));
                        }
                    }
                    rows.put(row);
                }
            }
            return rows;
        });
    }

    static Uri insert(Uri uri, ContentValues values) throws Exception {
        return withProvider(uri.getAuthority(), p -> (Uri) p.getClass()
                .getMethod("insert", AttributionSource.class, Uri.class, ContentValues.class, Bundle.class)
                .invoke(p, attribution(), uri, values, null));
    }

    static int delete(Uri uri) throws Exception {
        return withProvider(uri.getAuthority(), p -> (Integer) p.getClass()
                .getMethod("delete", AttributionSource.class, Uri.class, Bundle.class)
                .invoke(p, attribution(), uri, null));
    }

    /** Settings read and written in-process; table is global, secure or system. */
    static String setting(String table, String key) throws Exception {
        Bundle reply = settingsCall("GET_" + table, key, null);
        return reply == null ? null : reply.getString("value");
    }

    static void putSetting(String table, String key, String value) throws Exception {
        settingsCall("PUT_" + table, key, value);
    }

    private static Bundle settingsCall(String method, String key, String value) throws Exception {
        return withProvider("settings", p -> {
            Bundle extras = new Bundle();
            extras.putInt("_user", 0);
            if (value != null) {
                extras.putString("value", value);
            }
            return (Bundle) p.getClass()
                    .getMethod("call", AttributionSource.class, String.class, String.class, String.class, Bundle.class)
                    .invoke(p, attribution(), "settings", method, key, extras);
        });
    }

    // ---------------------------------------------------------------- activities

    /** Builds an intent from {action, uri, type, package, component, extras}. Extras keep their JSON types. */
    static Intent intent(JSONObject a) throws JSONException {
        Intent i = new Intent(a.optString("action", Intent.ACTION_VIEW));
        String uri = a.optString("uri");
        String type = a.optString("type");
        if (!uri.isEmpty() && !type.isEmpty()) {
            i.setDataAndType(Uri.parse(uri), type);
        } else if (!uri.isEmpty()) {
            i.setData(Uri.parse(uri));
        } else if (!type.isEmpty()) {
            i.setType(type);
        }
        if (!a.optString("package").isEmpty()) {
            i.setPackage(a.getString("package"));
        }
        if (!a.optString("component").isEmpty()) {
            i.setComponent(ComponentName.unflattenFromString(a.getString("component")));
        }
        if (!a.optString("stream").isEmpty()) {
            i.putExtra(Intent.EXTRA_STREAM, Uri.parse(a.getString("stream")));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        JSONObject extras = a.optJSONObject("extras");
        if (extras != null) {
            for (java.util.Iterator<String> it = extras.keys(); it.hasNext(); ) {
                String key = it.next();
                Object v = extras.get(key);
                if (v instanceof Boolean) {
                    i.putExtra(key, (boolean) (Boolean) v);
                } else if (v instanceof Integer) {
                    i.putExtra(key, (int) (Integer) v);
                } else if (v instanceof Long) {
                    i.putExtra(key, (long) (Long) v);
                } else if (v instanceof JSONArray) {
                    java.util.ArrayList<Integer> list = new java.util.ArrayList<>();
                    for (int n = 0; n < ((JSONArray) v).length(); n++) {
                        list.add(((JSONArray) v).getInt(n));
                    }
                    i.putIntegerArrayListExtra(key, list);
                } else {
                    i.putExtra(key, String.valueOf(v));
                }
            }
        }
        return i;
    }

    static void start(Intent intent, int display) throws Exception {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        String app = intent.getComponent() != null ? intent.getComponent().getPackageName() : intent.getPackage();
        android.os.PowerManager power = service(Context.POWER_SERVICE);
        if (display > 0 && app != null && power.isInteractive() && Ui.front().startsWith(app + "/")) {
            throw new Agent.Fail("That app is open on the phone's own screen right now; opening it on the hidden screen would take it "
                    + "away. Use the main screen, or wait.");
        }
        Bundle options = display > 0 ? ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle() : null;
        Object am = binderService("activity", "android.app.IActivityManager");
        Method m = am.getClass().getMethod("startActivityAsUser", Class.forName("android.app.IApplicationThread"), String.class,
                Intent.class, String.class, IBinder.class, String.class, int.class, int.class,
                Class.forName("android.app.ProfilerInfo"), Bundle.class, int.class);
        String type = intent.getType();
        int result = (Integer) m.invoke(am, null, SHELL, intent, type, null, null, 0, 0, null, options, USER_CURRENT);
        if (result < 0) {
            throw new Agent.Fail(result == -91 || result == -92 ? "No app can open that." : "Android refused to open it (code " + result + ").");
        }
    }
}
