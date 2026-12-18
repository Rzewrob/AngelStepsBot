package com.gikk.twirk.twichcommands;

import com.gikk.twirk.Twirk;
import com.gikk.twirk.enums.USER_TYPE;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.users.TwitchUser;

public class PatternTest extends CommandExampleBase {
    private final static String patternA = "!maizel";
    private final static String patternB = "!roncheer";
    private final static String patternC = "!rigged";
    private final static String patternD = "@Pkrock is our Raffle winner!";

    private int Mimp = 0;
    private int RonCheers = 0;

    private final Twirk twirk;

    public PatternTest(Twirk twirk) {
        super(CommandType.PREFIX_COMMAND);
        this.twirk = twirk;
    }

    @Override
    protected String getCommandWords() {
        return patternA + "|" + patternB+ "|" + patternC;
    }

    @Override
    protected USER_TYPE getMinUserPrevilidge() {
        return USER_TYPE.DEFAULT;
    }

    @Override
    protected void performCommand(String command, TwitchUser sender, TwitchMessage message) {
        if( command.equals(patternA) ) {
            Mimp++;
            twirk.channelMessage("Maize has sworn " + Mimp + " times. Maize L");
        }
        else if( command.equals(patternB) ) {
            RonCheers++;
            twirk.channelMessage("@ronaldotheturtl Cheeres Buddy: " + RonCheers);
        }
        else if( command.equals(patternC) ) {

            twirk.channelMessage("Raffled is now rigged. Do not panic.");
        }
        else if( command.equals(patternD) ) {

            twirk.channelMessage("The creator always wins");
        }
        else
        {
            System.out.println("PatternTest Broke :(");
        }

    }

}
