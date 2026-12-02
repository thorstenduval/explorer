package javax.microedition.media;
public interface Player {
    int CLOSED = 0, UNREALIZED = 100, REALIZED = 200, PREFETCHED = 300, STARTED = 400;
    void realize() throws MediaException;
    void prefetch() throws MediaException;
    void start() throws MediaException;
    void stop() throws MediaException;
    void close();
    void deallocate();
    int getState();
    void setLoopCount(int count);
    void addPlayerListener(PlayerListener l);
    Control getControl(String name);
}
