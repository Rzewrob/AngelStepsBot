package com.gikk.twirk.twichcommands;

import com.gikk.twirk.Twirk;
import com.gikk.twirk.events.TwirkListener;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.users.TwitchUser;

/**
 * Command that responds to !BotOnline to check if the bot is active.
 */
public class Online implements TwirkListener {
    private final Twirk twirk;

    public Online(Twirk twirk) {
        this.twirk = twirk;
    }

    @Override
    public void onPrivMsg(TwitchUser sender, TwitchMessage message) {
        if (message.getContent().equalsIgnoreCase("!BotOnline")) {
            twirk.channelMessage("The bot is currently online and active! (Instance: " + twirk.getNick() + ")");
        }
    }
}
