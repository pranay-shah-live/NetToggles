package com.antidev.fivegtile.agent;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Surface;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** A hidden second screen apps can run on, so a task doesn't take over the phone. Exists only while in use. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi", "SoonBlockedPrivateApi", "NewApi", "WrongConstant"})
final class VScreen {
    private static VirtualDisplay display;
    private static ImageReader reader;
    private static Image latest;
    private static HandlerThread frames;
    private static PowerManager.WakeLock awake;

    private VScreen() {}

    static synchronized int id() {
        return display == null ? -1 : display.getDisplay().getDisplayId();
    }

    /** Starts the hidden screen, or returns the running one. */
    static synchronized int start() throws Exception {
        if (display != null) {
            return id();
        }
        DisplayMetrics real = new DisplayMetrics();
        DisplayManager dm = Env.service(Context.DISPLAY_SERVICE);
        dm.getDisplay(0).getRealMetrics(real);
        int shortSide = Math.min(real.widthPixels, real.heightPixels);
        int longSide = Math.max(real.widthPixels, real.heightPixels);
        // 720 px wide with the same layout as the phone: far fewer pixels to draw
        int width = Math.min(720, shortSide);
        int height = (longSide * width / shortSide) & ~1;
        int dpi = real.densityDpi * width / shortSide;

        frames = new HandlerThread("frames");
        frames.start();
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3);
        reader.setOnImageAvailableListener(r -> {
            synchronized (VScreen.class) {
                if (r != reader) {
                    return;
                }
                Image next = r.acquireLatestImage();
                if (next != null) {
                    if (latest != null) {
                        latest.close();
                    }
                    latest = next;
                }
            }
        }, new Handler(frames.getLooper()));

        // public | presentation | own content | touch | rotates | destroy content | trusted | own group | unlocked | no touch feedback
        int flags = 1 | 1 << 1 | 1 << 3 | 1 << 6 | 1 << 7 | 1 << 8 | 1 << 10 | 1 << 11 | 1 << 12 | 1 << 13;
        if (Build.VERSION.SDK_INT >= 34) {
            flags |= 1 << 14 | 1 << 15; // own focus | device display group
        }
        if (Build.VERSION.SDK_INT >= 35) {
            flags |= 1 << 16; // leaves the phone's own focus alone
        }
        Constructor<DisplayManager> ctor = DisplayManager.class.getDeclaredConstructor(Context.class);
        ctor.setAccessible(true);
        try {
            display = ctor.newInstance(Env.context).createVirtualDisplay("nettoggle", width, height, dpi, reader.getSurface(), flags);
        } finally {
            if (display == null) {
                stop();
            }
        }
        int id = id();
        Env.quietly(() -> {
            Object wm = Env.binderService("window", "android.view.IWindowManager");
            wm.getClass().getMethod("setDisplayImePolicy", int.class, int.class).invoke(wm, id, 2); // no keyboard there
        });
        Env.quietly(() -> {
            // keeps only this display awake; the phone's own screen may still turn off
            Method m = PowerManager.class.getMethod("newWakeLock", int.class, String.class, int.class);
            awake = (PowerManager.WakeLock) m.invoke(Env.service(Context.POWER_SERVICE),
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "NetToggle:vscreen", id);
            awake.setReferenceCounted(false);
            awake.acquire(10 * 60_000L);
        });
        return id;
    }

    static synchronized void stop() {
        if (awake != null) {
            Env.quietly(awake::release);
            awake = null;
        }
        if (display != null) {
            display.release();
            display = null;
        }
        if (latest != null) {
            latest.close();
            latest = null;
        }
        if (reader != null) {
            Surface s = reader.getSurface();
            reader.close();
            s.release();
            reader = null;
        }
        if (frames != null) {
            frames.quitSafely();
            frames = null;
        }
        Log.i(Agent.TAG, "hidden screen off");
    }

    static synchronized Bitmap screenshot() {
        if (display == null) {
            throw new Agent.Fail("The hidden screen is off.");
        }
        if (latest == null) {
            throw new Agent.Fail("The hidden screen hasn't drawn anything yet.");
        }
        Image.Plane plane = latest.getPlanes()[0];
        int stride = plane.getRowStride() / plane.getPixelStride();
        Bitmap padded = Bitmap.createBitmap(stride, latest.getHeight(), Bitmap.Config.ARGB_8888);
        plane.getBuffer().rewind();
        padded.copyPixelsFromBuffer(plane.getBuffer());
        return stride == latest.getWidth() ? padded : Bitmap.createBitmap(padded, 0, 0, latest.getWidth(), latest.getHeight());
    }
}
