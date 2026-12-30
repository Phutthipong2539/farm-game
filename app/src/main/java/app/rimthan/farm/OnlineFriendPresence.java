package app.rimthan.farm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Future online-only boundary. The authenticated service must authorize friend visibility. */
final class OnlineFriendPresence {
    interface Feed {
        boolean connected();
        // Only online friends who allow sharing, in areas this player may visit.
        List<Position> visibleOnlineFriends();
    }
    interface Walker {
        // Use the game's movement and collision rules; never teleport or move remotely.
        boolean walkToward(String area, int x, int y);
    }
    interface Audio {
        void playBundledCue(String asset);
    }
    static final class Position {
        final String friendId, displayName, area;
        final int x, y;
        Position(String friendId, String displayName, String area, int x, int y) {
            this.friendId=friendId;this.displayName=displayName;this.area=area;this.x=x;this.y=y;
        }
    }
    private final Feed feed;
    private final Walker walker;
    private final Audio audio;
    OnlineFriendPresence(Feed feed, Walker walker, Audio audio) {
        this.feed=feed;this.walker=walker;this.audio=audio;
    }
    List<Position> snapshot() {
        if(!feed.connected())return Collections.emptyList();
        List<Position> positions=feed.visibleOnlineFriends();
        if(positions==null||positions.isEmpty())return Collections.emptyList();
        List<Position> visible=new ArrayList<>();
        for(Position p:positions)if(p!=null&&p.friendId!=null&&p.area!=null)visible.add(p);
        return Collections.unmodifiableList(visible);
    }
    List<Position> openFriendMap() {
        List<Position> rows=snapshot();audio.playBundledCue("button.ogg");return rows;
    }
    boolean walkToFriend(String friendId) {
        if(!feed.connected()){audio.playBundledCue("button.ogg");return false;}
        if(friendId!=null)for(Position target:snapshot())if(friendId.equals(target.friendId)){
            boolean started=walker.walkToward(target.area,target.x,target.y);
            audio.playBundledCue(started?"walk.mp3":"button.ogg");return started;
        }
        audio.playBundledCue("button.ogg");return false;
    }
}
