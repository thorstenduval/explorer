package javax.microedition.media;
public interface PlayerListener {
    String END_OF_MEDIA = "endOfMedia";
    String STARTED = "started";
    String STOPPED = "stopped";
    String ERROR = "error";
    void playerUpdate(Player player, String event, Object eventData);
}
