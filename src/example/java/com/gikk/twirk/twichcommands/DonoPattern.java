package com.gikk.twirk.twichcommands;

import com.gikk.twirk.Twirk;
import com.gikk.twirk.enums.USER_TYPE;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.users.TwitchUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DonoPattern extends CommandExampleBase {

    private static String PATTERN1 = "just tipped";


    public int DonoCount = 0;
    public double DonoValue = 0;
    public int ID = 0;
    public String Chatter = null;

    public Connection dbConn;

    private final Twirk twirk;

    public DonoPattern(Twirk twirk, Connection conn) {
        super(CommandType.CONTENT_COMMAND);
        this.twirk = twirk;
        this.dbConn = conn;
    }

    @Override
    protected String getCommandWords() {
        return PATTERN1;
    }

    @Override
    protected USER_TYPE getMinUserPrevilidge() {
        return USER_TYPE.DEFAULT;
    }

    @Override
    protected void performCommand(String command, TwitchUser sender, TwitchMessage message) {
        if(sender.equals("streamelements")) {
            int tippedvalue = 0;
            PreparedStatement ps = null;
            String TMessage = message.toString();
            Pattern p = Pattern.compile("just tipped \\W(.*\\d)");
            Matcher m = p.matcher(TMessage);
            if (m.find()) {
                tippedvalue = Integer.parseInt(m.group(1));
            }
            DonoValue += tippedvalue;
            DonoCount += 1;

            // twirk.channelMessage("Count: " + count);
            //System.out.println(TMessage);
            System.out.println("Count: " + DonoCount);
            System.out.println("CheerValue: " + DonoValue);
            twirk.setDonoCount(DonoCount);
            twirk.setDonovalue(DonoValue);
            try {
                ReturnChatterID(sender);
                String SQLChatter = "insert into \"Anglebot\".\"DonoLogs\" " +
                        "(\"DonoEventID\",\"DonationAmount\",\"Currency\",\"ChatterID\",\"ChatterName\"," +
                        "\"MessageID\",\"TwitchMessage\",\"CreatedOn\",\"UpdatedOn\")" +
                        "values ('" + (twirk.DonologId)+ "','" + DonoValue + "'," + ID + "," + Chatter + "," + null
                        + "," + null +  ",'" + new Date() + "','" + new Date()  + "')";

                System.out.println(SQLChatter);
                ps = dbConn.prepareStatement(SQLChatter);
                ps.execute();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }
    public void ReturnChatterID(TwitchUser sender)
    {
        String SQLChatterRetrieval = "select \"ChatterName\", \"ChatterID\" from \"Anglebot\".\"Chatter\" where \"ChatterName\" = '" + sender + "' ";
        System.out.println(SQLChatterRetrieval);

        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = dbConn.prepareStatement(SQLChatterRetrieval);
            rs = ps.executeQuery();
            while (rs.next()) {
                ID = rs.getInt(2);
                Chatter = rs.getString(1);
//								System.out.println("ID = " + ID + ". ChatterName = " + Chatter);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}

//normal message
//@badge-info=;badges=broadcaster/1,premium/1;client-nonce=cd024a4840b17637ce39c64f8ea49242;color=#FF0000;display-name=Pkrock;emotes=;first-msg=0;flags=;id=d09f441d-2676-486b-af3d-3ab2ff98ee55;mod=0;returning-chatter=0;
// room-id=41911856;subscriber=0;tmi-sent-ts=1690442388991;turbo=0;user-id=41911856;user-type= :pkrock!pkrock@pkrock.tmi.twitch.tv PRIVMSG #pkrock :test

//cheer example
// @badge-info=;badges=glhf-pledge/1;bits=1;color=#0000FF;display-name=WhosMontu;emotes=;first-msg=1;flags=;id=998b364d-b7ed-4b82-9d9e-a7046122b9f0;mod=0;returning-chatter=0;room-id=641972806;
// subscriber=0;tmi-sent-ts=1690439036917;turbo=0;user-id=464801243;user-type= :whosmontu!whosmontu@whosmontu.tmi.twitch.tv PRIVMSG #kaicenat :Cheer1

//@badge-info=subscriber/11;badges=subscriber/9,no_video/1;color=#CC00BE;display-name=Necrothunder;emotes=emotesv2_fac9579a586f4b36a7c21e383be42e81:0-11/emotesv2_ab9b81ab9e604163b479752364d0bf84:13-24;flags=;
// id=444f92fd-d271-471d-8fbc-8007da894e8e;login=necrothunder;mod=0;msg-id=resub;msg-param-cumulative-months=11;msg-param-months=0;msg-param-multimonth-duration=0;msg-param-multimonth-tenure=0;msg-param-should-share-streak=1;
// msg-param-streak-months=11;msg-param-sub-plan-name=Channel\sSubscription\s(fefe_asmr);msg-param-sub-plan=1000;msg-param-was-gifted=false;room-id=806193178;subscriber=1;
// system-msg=Necrothunder\ssubscribed\sat\sTier\s1.\sThey've\ssubscribed\sfor\s11\smonths,\scurrently\son\sa\s11\smonth\sstreak!;tmi-sent-ts=1690439510004;user-id=23749073;user-type= :tmi.twitch.tv USERNOTICE #fefe_asmr :fefeasmrCozy fefeasmrMelt
