package com.gikk.twirk.twichcommands;

import com.gikk.twirk.Twirk;
import com.gikk.twirk.enums.USER_TYPE;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.users.TwitchUser;

public class Rigged extends CommandExampleBase {

    private final static String patternA = "@Pkrock is our Raffle winner!";

    private int Mimp = 0;
    private int RonCheers = 0;

    private final Twirk twirk;

    public Rigged(Twirk twirk) {
        super(CommandType.CONTENT_COMMAND);
        this.twirk = twirk;
    }

    @Override
    protected String getCommandWords() {
        return patternA ;
    }

    @Override
    protected USER_TYPE getMinUserPrevilidge() {
        return USER_TYPE.DEFAULT;
    }

    @Override
    protected void performCommand(String command, TwitchUser sender, TwitchMessage message) {
        try{
            twirk.channelMessage("The creator always wins");
        }
        catch(Exception e)
        {
            System.out.println("Rigged is broken");
        }

    }

}
