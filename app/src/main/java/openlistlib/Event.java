package openlistlib;

public interface Event {
    void onProcessExit(long j);

    void onShutdown(String str);

    void onStartError(String str, String str2);
}