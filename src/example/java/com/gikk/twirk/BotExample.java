package com.gikk.twirk;

import com.gikk.twirk.twichcommands.*;
import com.gikk.twirk.events.TwirkListener;
import com.gikk.twirk.twichcommands.EventShoutouts.StartEventMessages;
import com.gikk.twirk.twichcommands.Quotebot.Quote;
import com.gikk.twirk.twichcommands.Quotebot.SetQuote;
import com.gikk.twirk.twichcommands.rafflecommands.ClearRaffleWinners;
import com.gikk.twirk.twichcommands.rafflecommands.JoinRaffle;
import com.gikk.twirk.twichcommands.rafflecommands.Raffle;
import com.timer.CountDownTimer;
import kotlin.Pair;

import java.io.*;
import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.IOException;
import java.sql.*;

/**Simple example of how Twirk can be used. <br><br>
 * 
 * Make sure that you replace the <code>SETTINGS.MY_NICK</code> and <code>SETTINGS.MY_PASS</code> with the 
 * proper values. To generate a Twitch Irc password, visit 
 * <a href="https://twitchapps.com/tmi/"> https://twitchapps.com/tmi/ </a>
 * 
 * @author Gikkman
 *
 */
public class BotExample {
	public int MoneyValue = 0;
	public int Bitcount =0;
	public int Subcount =0;

	public int seconds = 0;
	public static String fileForOthers;
	public static String EventFilename = "AngelEventChat.txt";


	public static void main(String[] args) throws IOException, InterruptedException, SQLException {
		//Setting up DB Conneciton details
		PreparedStatement ps = null;
		ResultSet rs = null;
		 Connection conn = null;
		 String url = null;
		 //attemping DB connection and pulling IDs for next avaiable ID.
        try {

			conn = SetupDBConnection(conn, url);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        //Is rafflebot active
		boolean RaffleActive = true;
		System.out.println("Welcome to this Bot example. In this example you will be able \n"
				         + "to send and receive messages from a Twitch chat channel. You will \n"
				         + "make all input directly here in the command prompt. \n\n"
				         + "Enter channel to join:");


		CountDownTimer watch = new CountDownTimer(10);
		Thread thread = new Thread(watch);
		Scanner scanner = new Scanner(new InputStreamReader(System.in, StandardCharsets.UTF_8));
		String channel = scanner.nextLine();
		System.out.println("Enter Unique Raffle Name for new raffle or olderRafflename)");
		String file = scanner.nextLine();

		
		final Twirk twirk = new TwirkBuilder(channel, SETTINGS.MY_NICK, SETTINGS.MY_PASS)
								.setVerboseMode(true)
								.build(conn);
		GrabLatestIds(ps,rs,conn, twirk);
//All these functions are depreciated with new DB Rework
		ReadinWinnersFile(file,twirk);
		Quotesstarter(twirk);
		List<String> Events = ReadinEventFile();


		twirk.addIrcListener( getOnDisconnectListener(twirk) );
		twirk.addIrcListener(new Online(twirk));
//		twirk.addIrcListener( new JoinRaffle(twirk) );
		twirk.addIrcListener( new Counts(twirk) );
		twirk.addIrcListener(new PatternTest(twirk));
		twirk.addIrcListener(new Rigged(twirk));
		twirk.addIrcListener(new CheerPattern(twirk,conn) );
		twirk.addIrcListener(new SubPattern(twirk, conn) );
		twirk.addIrcListener(new DonoPattern(twirk, conn) );    // TO DO DELETE if not used in final version
//		twirk.addIrcListener( new Raffle(twirk,file, conn) );
		twirk.addIrcListener(new ClearRaffleWinners(twirk,file));

//		twirk.addIrcListener( new MassShoutout(twirk,channel));
//		twirk.addIrcListener( new StartEventMessages(twirk,Events));
//		twirk.addIrcListener(new SetQuote(twirk));
//		twirk.addIrcListener(new Quote(twirk));

		System.out.println("To reconnect to Twitch, type .reconnect and press Enter");
		System.out.println("To exit this example, type .quit and press Enter");

		Thread.sleep(2000);
		twirk.connect();	//Connect to Twitch
		
		//As long as we don't type .quit into the command prompt, send everything we type as a message to twitch
		String line;
		while( (line = scanner.nextLine()) != null ) {

			if(".quit".equals(line)) {
				Quit(twirk);
                try {
                    conn.close();
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
                break;
			}
			else if(".reconnect".equals(line)) {
				//Close the connection to Twitch, and release all resources. This will fire the onDisconnect method
				//however, which will cause us to reconnect to Twitch.
				twirk.disconnect();
			}
			else if (". ".equals(line))
			{
				ToggleRafflebot(twirk,RaffleActive, file, conn);
			}
			else
			{
				SetandListommands(twirk,line);
			}
		}

		scanner.close();	//Close the scanner
	}

	private static TwirkListener getOnDisconnectListener(final Twirk twirk) {
		
		return new TwirkListener() {
			@Override
			public void onDisconnect() {
				//Twitch might sometimes disconnects us from chat. If so, try to reconnect. 
				try { 
					if( !twirk.connect() )
						//Reconnecting might fail, for some reason. If so, close the connection and release resources.
						twirk.close();
				} 
				catch (IOException e) { 
					//If reconnection threw an IO exception, close the connection and release resources.
					twirk.close(); 
				} 
				catch (InterruptedException ignored) {  }
			}
		};
	}
	//Depreciated Function Reads into a file
	public static void ReadinWinnersFile (String Filename, Twirk twirk)
	{
		//Read in winners to Winners Logic
		fileForOthers = Filename;
		FileReader fr=null;
		try {
			fr = new FileReader(Filename);
			BufferedReader inStream = new BufferedReader(fr);
			String inString;
			while ((inString = inStream.readLine()) != null) {
				String User[] = inString.split(" ");
				twirk.OldWinners.add(inString);
			}
			// close the file
			System.out.println(twirk.OldWinners.toString());
			inStream.close();
			fr.close();
		}
		catch (FileNotFoundException e)
		{
			System.out.println("File not found");
		} catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

	public static void ReadInWinnersfromDB (Twirk twirk, Connection conn)
	{
		//Need to work on this.
	}
	public static void Quotesstarter (Twirk twirk)
	{

		//Read in quotes file
		FileReader AQ = null;
		try {
			AQ = new FileReader("AngelQuotes.txt");
			BufferedReader inStream = new BufferedReader(AQ);
			String inString;
			while ((inString = inStream.readLine()) != null) {
				String User[] = inString.split(" ");
				twirk.AngelQuotes.add(inString);
			}
			// close the file
			inStream.close();
			AQ.close();
		} catch (FileNotFoundException e) {
			System.out.println("File not found");
		} catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
	public static void Quit(Twirk twirk)
	{
		//Close the connection to Twitch, and release all resources. This will not fire the onDisconnect
		//method
		twirk.close();
		int cheerCount = twirk.getCheerCount();
		int subcount = twirk.getSubcount();
		String textToDump = "**** Final Bits: " + cheerCount + " - Final Subs: " + subcount;
		System.out.println(textToDump);
		twirk.fileWriter.writeLineToFile("Dono", textToDump);
	}
	public static void SetandListommands(Twirk twirk, String line)
	{
			//Lit of other commands
			Pair<String,String> listCommand = new Pair<>("!list", "Lists all Commands");
			Pair<String,String> subCountCommand = new Pair<>("!subcount", "Dumps the subcount to terminal");
			Pair<String,String> bitCountCommand = new Pair<>("!bitcount", "Dumps the bits to terminal");
			Pair<String,String> setBitsCommand = new Pair<>("!setbits", "Set the value for bits - Takes Integer");
			Pair<String,String> setSubsCommand = new Pair<>("!setsubs", "Set the value for subs - Takes Integers separated by comas - 0,0,0,0,0 - Subs,Tier1,Tier2,Tier3,TierPrime - Bad formatting will set all or individual ones to 0");

			ArrayList<Pair<String,String>> commandList = new ArrayList<>();
			commandList.add(listCommand);
			commandList.add(subCountCommand);
			commandList.add(bitCountCommand);
			commandList.add(setBitsCommand);
			commandList.add(setSubsCommand);
			//Any message typed in bot will be posted in twitch chat...
			//Handles logic for subcountCommand
			if(line.equals(subCountCommand.getFirst()) ) {
				System.out.println("**** Current Subs: " + twirk.getSubcount() + " for a value of " + String.format("%.2f",twirk.getSubValue()));
				System.out.println("**** Tier1Subs: " + twirk.getTier1() + " | Tier2Subs: " + twirk.getTier2() + " | Tier3Subs: " + twirk.getTier3() + " | TierPrimeSubs: " + twirk.getTierPrime());
			}
			//Hanldes Bit count Command
			else if(line.equals(bitCountCommand.getFirst()) ) {
				System.out.println("**** Current Bits: " + twirk.getCheerCount() + " for a value of " + String.format("%.2f",twirk.getCheervalue()));
			}
			//Handles Setbits command
			else if(line.contains(setBitsCommand.getFirst()) ) {
				try {
					String newValue = line.replace(setBitsCommand.getFirst(), "").trim();
					int cheerCount = twirk.getCheerCount();
					twirk.setCheerCount(Integer.parseInt(newValue));
					System.out.println("**** Changed Bits - Current: " + cheerCount + " - New: " + newValue);
				} catch (Exception e) {
					System.out.println("**** Command Error - " + e);
				}
			}
			//Handles Set subs command
			else if (line.contains(setSubsCommand.getFirst())){
				try {
					String newValue = line.replace(setSubsCommand.getFirst(), "").trim();
					String[] values = newValue.split(",");
					int subcount = twirk.getSubcount();
					int tier1 = twirk.getTier1();
					int tier2 = twirk.getTier2();
					int tier3 = twirk.getTier3();
					int tierprime = twirk.getTierPrime();
					twirk.setSubcount(Integer.parseInt(values[0]));
					twirk.setTier1(Integer.parseInt(values[1]));
					twirk.setTier2(Integer.parseInt(values[2]));
					twirk.setTier3(Integer.parseInt(values[3]));
					twirk.setTier3(Integer.parseInt(values[4]));
					System.out.println("**** Changed Subs - Current: " + subcount + "," + tier1 + "," + tier2 + "," + tier3 + "," + tierprime + " - New: " + values[0] + "," + values[1] + "," + values[2] + "," + values[3] + "," + values[4] );
				} catch (Exception e) {
					System.out.println("**** Command Error - " + e);
				}
			}
			//handles printing out commands
			else if (line.equals(listCommand.getFirst())) {
				commandList.forEach( it ->
						System.out.println(it.getFirst() + " - " + it.getSecond())
				);
			} else {
				System.out.println("**** Unknown Command ****");
			}
	}
	public static void ToggleRafflebot(Twirk twirk, boolean RaffleActive, String file, Connection conn)
	{
		if(RaffleActive)
		{
			twirk.removeIrcListener( new Raffle(twirk,file, conn));
			System.out.println("Raffle Bot Closed");
		}
		else
		{
			twirk.addIrcListener( new Raffle(twirk,file, conn) );
			System.out.println("Raffle Bot Openmed");
		}
	}
	public static List ReadinEventFile()
	{
		//Reads in file to read
		FileReader fr=null;
		Iterator<String> Events = null;
		List<String> Acts = new ArrayList<String>();
		try {
			fr = new FileReader(EventFilename);
			BufferedReader inStream = new BufferedReader(fr);
			String inString;
			while ((inString = inStream.readLine()) != null) {
				String[] test = inString.split("\\|");
				Collections.addAll(Acts,test);
			}
			// close the file
			inStream.close();
			fr.close();
			System.out.println(Acts.toString());
			return Acts;
		}
		catch (FileNotFoundException e)
		{
			System.out.println("File not found - Event Bot");
			return null;
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
	public static Connection SetupDBConnection(Connection conn, String url) throws SQLException {

		 url = "jdbc:postgresql://localhost:5432/postgres?user=postgres&password=robot&ssl=false";
		 conn = DriverManager.getConnection(url);
		 return conn;
	}
	public static void GrabLatestIds (PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
//		MessageIDRetrival(ps,rs,conn,twirk);
//		ChatterIDRetrival(ps,rs,conn,twirk);
		RaffleIDRetrival(ps,rs,conn,twirk);
		DonoIDRetrival(ps,rs,conn,twirk);
		SubIDRetrival(ps,rs,conn,twirk);
		BitsIDRetrival(ps,rs,conn,twirk);
	}
	public static void MessageIDRetrival(PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
		String sql = "select max(\"MessageID\") from \"Anglebot\".\"Message\";";
		ps  = conn.prepareStatement(sql);
		rs = ps.executeQuery();
		while(rs.next()) {
			if(rs.wasNull()){
				twirk.MessageID = rs.getInt("max(\"MessageID\")");
				System.out.println("Highest Message Event ID = " + twirk.MessageID);
			}
		}
		rs.close();
	}
	public static void ChatterIDRetrival(PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
		String sql = "select max(\"ChatterID\") from \"Anglebot\".\"Chatter\";";
		ps  = conn.prepareStatement(sql);
		rs = ps.executeQuery();
		while(rs.next()) {
			if(rs.wasNull()){
				twirk.ChatterID = rs.getInt("max(\"ChatterID\")");
				System.out.println("Highest Chatter Event ID = " + twirk.BitlogID);
			}
		}
		rs.close();
	}
	public static void RaffleIDRetrival(PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
		String sql = "select max(\"EntryID\") from \"Anglebot\".\"RaffleWinners\";";
		ps  = conn.prepareStatement(sql);
		rs = ps.executeQuery();
		while(rs.next()) {
			if(rs.wasNull()){
				twirk.Raffleid = rs.getInt("max(\"EntryID\")");
				System.out.println("Highest Raffle Event ID = " + twirk.BitlogID);
			}
		}
		rs.close();
	}
	public static void DonoIDRetrival(PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
		String sql = "select max(\"DonoEventID\") from \"Anglebot\".\"DonoLogs\";";
		ps  = conn.prepareStatement(sql);
		rs = ps.executeQuery();
		while(rs.next()) {
			if(rs.wasNull()){
				twirk.DonologId = rs.getInt("max(\"DonoEventID\")");
				System.out.println("Highest Dono Event ID = " + twirk.BitlogID);
			}
		}
		rs.close();
	}
	public static void SubIDRetrival(PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
		String sql = "select max(\"SubEventID\") from \"Anglebot\".\"SubLogs\";";
		ps  = conn.prepareStatement(sql);
		rs = ps.executeQuery();
		while(rs.next()) {
			if(rs.wasNull()){
				twirk.SublogID = rs.getInt("max(\"SubEventID\")");
				System.out.println("Highest Sub Event ID = " + twirk.BitlogID);
			}
		}
		rs.close();
	}
	public static void BitsIDRetrival(PreparedStatement ps, ResultSet rs, Connection conn,Twirk twirk) throws SQLException {
		String sql = "select max(\"BitEventID\") from \"Anglebot\".\"Bitslog\";";
		ps  = conn.prepareStatement(sql);
		rs = ps.executeQuery();
		while(rs.next()) {
			if(rs.wasNull()){
				twirk.BitlogID = rs.getInt("max(\"BitEventID\")");
				System.out.println("Highest Bit Event ID = " + twirk.BitlogID);
			}
		}
		rs.close();
	}
}
