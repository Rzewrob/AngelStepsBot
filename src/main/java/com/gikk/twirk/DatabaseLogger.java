package com.gikk.twirk;

import com.gikk.twirk.events.TwirkListener;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.users.TwitchUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DatabaseLogger handles logging of chatters and messages to a SQL database.
 * It replicates the logic from the feature/BotOnlineCheck branch but as a listener.
 */
public class DatabaseLogger implements TwirkListener {
    private final Connection connect;
    private final String schema;

    private static final Pattern P_USER_TYPE = Pattern.compile("user-type= :(.*?)!");
    private static final Pattern P_DISPLAY_NAME = Pattern.compile("display-name=(.*?);");
    private static final Pattern P_USER_ID = Pattern.compile("user-id=(.*?);");
    private static final Pattern P_MSG_ID = Pattern.compile("id=(.*?);");
    private static final Pattern P_SUBSCRIBER = Pattern.compile("subscriber=(\\d);");

    public DatabaseLogger(Connection connect, String schema) {
        this.connect = connect;
        this.schema = schema;
    }

    @Override
    public void onPrivMsg(TwitchUser sender, TwitchMessage message) {
        logToDatabase(sender, message);
    }

    private void logToDatabase(TwitchUser sender, TwitchMessage message) {
        String raw = message.getRaw();
        String content = message.getContent();

        String userType = null;
        String displayName = null;
        String userId = null;
        String msgId = null;
        String isSubscriber = null;

        Matcher m = P_USER_TYPE.matcher(raw);
        if (m.find()) userType = m.group(1);

        Matcher mDisplayName = P_DISPLAY_NAME.matcher(raw);
        if (mDisplayName.find()) displayName = mDisplayName.group(1);

        Matcher mUserId = P_USER_ID.matcher(raw);
        if (mUserId.find()) userId = mUserId.group(1);

        Matcher mMsgId = P_MSG_ID.matcher(raw);
        if (mMsgId.find()) msgId = mMsgId.group(1);

        Matcher mSub = P_SUBSCRIBER.matcher(raw);
        if (mSub.find()) isSubscriber = mSub.group(1);

        // Fallback for display name
        if (displayName == null && userType != null) {
            displayName = userType;
        }

        try {
            int existingId = -1;
            String lookupId = userId != null ? userId : displayName;
            
            if (lookupId != null) {
                String sqlChatterRetrieval = "select \"ChatterID\" from \"" + schema + "\".\"Chatter\" where \"ChatterID\" = ?";
                try (PreparedStatement ps = connect.prepareStatement(sqlChatterRetrieval)) {
                    ps.setString(1, lookupId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            existingId = rs.getInt(1);
                        }
                    }
                }

                if (existingId == -1 && userId != null) {
                    String sqlChatter = "insert into \"" + schema + "\".\"Chatter\" " +
                            "(\"ChatterID\",\"ChatterName\",\"Subscriber\",\"CreatedOn\") " +
                            "values (?,?,?,?)";
                    try (PreparedStatement ps = connect.prepareStatement(sqlChatter)) {
                        ps.setString(1, userId);
                        ps.setString(2, displayName != null ? displayName : sender.getDisplayName());
                        ps.setString(3, isSubscriber);
                        ps.setTimestamp(4, new java.sql.Timestamp(new Date().getTime()));
                        ps.executeUpdate();
                    }
                }
            }

            if (msgId != null) {
                String sqlMessage = "insert into \"" + schema + "\".\"Message\" (\"MessageID\",\"TextMessage\",\"RawMessage\",\"ChatterName\",\"ChatterID\",\"CreateOn\") " +
                        "values (?,?,?,?,?,?)";
                try (PreparedStatement ps = connect.prepareStatement(sqlMessage)) {
                    ps.setString(1, msgId);
                    ps.setString(2, content);
                    ps.setString(3, raw);
                    ps.setString(4, displayName != null ? displayName : sender.getDisplayName());
                    ps.setInt(5, userId != null ? Integer.parseInt(userId) : 0);
                    ps.setTimestamp(6, new java.sql.Timestamp(new Date().getTime()));
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseLogger] Error logging to database: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.err.println("[DatabaseLogger] Error parsing user ID: " + e.getMessage());
        }
    }
}
