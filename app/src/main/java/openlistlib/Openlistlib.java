package openlistlib;

import go.Seq;

/**
 * gomobile-generated Java binding for the embedded OpenList server (libgojni.so).
 * Reimplemented from the original APK's decompiled openlistlib.Openlistlib.
 */
public abstract class Openlistlib {

    public static final class proxyEvent implements Seq.Proxy, Event {
        private final int refnum;

        public proxyEvent(int i) {
            this.refnum = i;
            Seq.trackGoRef(i, this);
        }

        @Override
        public final int incRefnum() {
            Seq.incGoRef(this.refnum, this);
            return this.refnum;
        }

        @Override
        public native void onProcessExit(long j);

        @Override
        public native void onShutdown(String str);

        @Override
        public native void onStartError(String str, String str2);
    }

    public static final class proxyLogCallback implements Seq.Proxy, LogCallback {
        private final int refnum;

        public proxyLogCallback(int i) {
            this.refnum = i;
            Seq.trackGoRef(i, this);
        }

        @Override
        public final int incRefnum() {
            Seq.incGoRef(this.refnum, this);
            return this.refnum;
        }

        @Override
        public native void onLog(short s, long j, String str);
    }

    static {
        Seq.touch();
        _init();
    }

    private Openlistlib() {
    }

    private static native void _init();

    public static native void forceDBSync();

    public static native String getOutboundIPString();

    public static native void init(Event event, LogCallback logCallback);

    public static native boolean isRunning(String str);

    public static native void setAdminPassword(String str);

    public static native void setConfigData(String str);

    public static native void setConfigDebug(boolean z);

    public static native void setConfigLogStd(boolean z);

    public static native void setConfigNoPrefix(boolean z);

    public static native void shutdown(long j);

    public static native void start();

    public static void touch() {
    }
}