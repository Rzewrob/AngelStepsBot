package com.gikk.twirk;

import com.crazy.FileWriterV2;
import com.gikk.twirk.events.TwirkListener;
import com.gikk.twirk.types.clearChat.ClearChat;
import com.gikk.twirk.types.clearChat.ClearChatBuilder;
import com.gikk.twirk.types.clearMsg.ClearMsg;
import com.gikk.twirk.types.clearMsg.ClearMsgBuilder;
import com.gikk.twirk.types.hostTarget.HostTarget;
import com.gikk.twirk.types.hostTarget.HostTargetBuilder;
import com.gikk.twirk.types.mode.Mode;
import com.gikk.twirk.types.mode.ModeBuilder;
import com.gikk.twirk.types.notice.Notice;
import com.gikk.twirk.types.notice.NoticeBuilder;
import com.gikk.twirk.types.roomstate.Roomstate;
import com.gikk.twirk.types.roomstate.RoomstateBuilder;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.twitchMessage.TwitchMessageBuilder;
import com.gikk.twirk.types.usernotice.Usernotice;
import com.gikk.twirk.types.usernotice.UsernoticeBuilder;
import com.gikk.twirk.types.users.TwitchUser;
import com.gikk.twirk.types.users.TwitchUserBuilder;
import com.gikk.twirk.types.users.Userstate;
import com.gikk.twirk.types.users.UserstateBuilder;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**Class for communicating with the TwitchIrc chat.<br>
 * To create instances of Twirk, see {@link TwirkBuilder}.<br><br>
 *
 * TwitchIrc behaves a bit different from regular IRC, in that it uses only a few types of message types
 * and it has a few message types of its own. This class is intended to cover all of Twitch's special
 * features, and thus making it easier to communicate with Twitch chat programmatically. <br><br>
 *
 * To connect to Twitch chat, you need to generate a Twitch account and you need to generate an IRC oAuth
 * token for that account. To generate a oAuth token, visit <a href="https://twitchapps.com/tmi/">https://twitchapps.com/tmi/</a><br><br>
 *
 * This library is very basic, and only intended for simplistic bots. I would not recommend using this
 * in a advanced, long term or commercial product. For those kinds of applications, consider looking
 * into a more robust and well tested library, such as IrcAPI or PircBotX.<br><br>
 *
 * For documentation about how Twitch communicates via IRC,
 * see <a href="https://github.com/justintv/Twitch-API/blob/master/IRC.md">
 * 				https://github.com/justintv/Twitch-API/blob/master/IRC.md </a>
 *
 * Code inspired by <a href="http://archive.oreilly.com/pub/h/1966#code">http://archive.oreilly.com/pub/h/1966#code</a>
 *
 * @author Gikkman
 *
 */
public final class Twirk {
	//***********************************************************************************************
	//											VARIABLES
	//***********************************************************************************************
	private final String serverAddress;
	private final int serverPort;

	private final String nick;
	private final String pass;
	private final String channel;
	final TwirkLogger logger;

	private OutputThread outThread;
	private InputThread inThread;
	private final OutputQueue queue;

	private boolean resourcesCreated = false;
	private boolean isConnected = false;
	private boolean isDisposed  = false;
	private Socket socket = null;
	private BufferedWriter writer = null;
	private BufferedReader reader = null;

	private final ArrayList<TwirkListener> listeners = new ArrayList<>();
	final Set<String> moderators = Collections.newSetFromMap( new ConcurrentHashMap<>() );
	final Set<String> online	 = Collections.newSetFromMap( new ConcurrentHashMap<>() );

	private final ClearChatBuilder 		clearChatBuilder;
	private final ClearMsgBuilder 		clearMsgBuilder;
	private final HostTargetBuilder 	hostTargetBuilder;
	private final ModeBuilder 			modeBuilder;
	private final NoticeBuilder 		noticeBuilder;
	private final RoomstateBuilder 		roomstateBuilder;
	private final TwitchMessageBuilder 	twitchMessageBuilder;
	private final TwitchUserBuilder 	twitchUserBuilder;
	private final UserstateBuilder 		userstateBuilder;
	private final UsernoticeBuilder		usernoticeBuilder;
	private final SocketFactory 		socketFactory;
	private final int 					pingIntervalSeconds;
	private int CheerCount= 0;
	private double Cheervalue = 0;
	private int Subcount= 0;
	private double SubValue= 0;
	private int TierPrime = 0;
	private int Tier1 = 0;
	private int Tier2 = 0;
	private int Tier3 = 0;
	public ArrayList<TwitchUser> RaffleUsers = new ArrayList<TwitchUser>();
	public ArrayList<String> OldWinners = new ArrayList<String>();

	public ArrayList<String> AngelQuotes = new ArrayList<String>();

	FileWriterV2 fileWriter;
	public  int MessageID = 0;
	public  int ChatterID= 0;
	public  int BitlogID= 0;
	public  int DonologId= 0;
	public  int SublogID= 0;
	public  int Raffleid= 0;

	Connection TwirkConn;
	private double donovalue;
	private int donoCount;

	//***********************************************************************************************
	//											CONSTRUCTOR
	//***********************************************************************************************
	Twirk(TwirkBuilder builder, Connection conn) {
		this.serverAddress = builder.server;
		this.serverPort = builder.port;

		this.nick = builder.nick;
		this.pass = builder.oauth;
		this.channel = builder.channel;
		this.logger = builder.getLogger();

		this.clearChatBuilder = builder.getClearChatBuilder();
		this.clearMsgBuilder = builder.getClearMsgBuilder();
		this.hostTargetBuilder= builder.getHostTargetBuilder();
		this.modeBuilder	  = builder.getModeBuilder();
		this.noticeBuilder	  = builder.getNoticeBuilder();
		this.roomstateBuilder = builder.getRoomstateBuilder();
		this.twitchUserBuilder= builder.getTwitchUserBuilder();
		this.userstateBuilder = builder.getUserstateBuilder();
		this.twitchMessageBuilder = builder.getTwitchMessageBuilder();
		this.usernoticeBuilder= builder.getUsernoticeBuilder();

        this.socketFactory = builder.getSocketFactory();
        this.pingIntervalSeconds = builder.getPingInterval();

		this.queue = new OutputQueue();

		this.fileWriter = new FileWriterV2();
		this.fileWriter.initFiles(null);

		addIrcListener( new TwirkMaintainanceListener(this) );
		this.TwirkConn = conn;
	}

	//***********************************************************************************************
	//											PUBLIC
	//***********************************************************************************************
	/**Sends a message directly to the server. The message will not be formatted in
	 * any way. <br>
	 * This method should be used very sparsely, as it sidesteps the messaging
	 * delay and can get your bot Irc-banned on Twitch's side (might happen if the bot sends
	 * more than 20 messages in 30 seconds).
	 *
	 * @param message The message that should be sent
	 */
    public void serverMessage(String message) {
		outThread.quickSend(message);
	}
    
        /**Enqueues a whisper at the end of the message queue. The whisper will
         * be sent when all messages enqueued before it has been sent.
         * <br>
         * Be aware that too frequent use of whispers might get your bot rate 
         * limited.
         *
         * @param receiver The user that should receive the message
         * @param message The message to whisper
         */
       public void whisper(TwitchUser receiver, String message){
               whisper(receiver.getUserName(), message);
       }
       
       /**Enqueues a whisper at the end of the message queue. The whisper will
         * be sent when all messages enqueued before it has been sent.
         * <br>
         * Be aware that too frequent use of whispers might get your bot rate 
         * limited.
         *
         * @param userName The name of the user that should receive the message.
         * @param message The message to whisper
         */
       public void whisper(String userName, String message){
               queue.add("PRIVMSG " + channel + " :/w " + userName + " " + message);
       }

	/**Enqueues a message at the end of the message queue. The message will be
	 * sent to the channel when all messages enqueued before it has been sent.
	 *
	 * @param message The message that should be sent
	 */
	public void channelMessage(String message){
		queue.add("PRIVMSG " + channel + " :" + message);
	}

	/**Enqueues a message at the front of the message queue. The message will be sent as soon as possible.
	 *
	 * @param message The message that should be sent
	 */
	public void priorityChannelMessage(String message){
		queue.addFirst("PRIVMSG " + channel + " :" + message);
	}

	/**Check if this Twirk instance is currently connected to Twitch. If we are not, and we are not
	 * {@link #isDisposed()}, then we may try to reconnect. See {@link #connect()}
	 *
	 * @return <code>True</code> if we are connected
	 */
	public boolean isConnected() {
		return isConnected;
	}

	/**Check if this Twirk instance has been disposed. If it has, no further
	 * connect attempts will succeed.
	 *
	 * @return <code>True</code> if it is disposed
	 */
	public boolean isDisposed() {
		return isDisposed;
	}

	/**Fetches a set of all the users that are <b>currently</b> online in the joined channel. Note that this set is
	 * <b>copy</b> of the underlying set of online users. Thus, changes to the original set will not be visible
	 * in the returned set, and changes to the returned set will not affect the original set.<br><br>
	 *
	 * For getting all users online as soon as we connect, and the server has told us who are online,
	 * see {@link TwirkListener#onNamesList(Collection)}
	 *
	 * Also worth noting is that the set only contains the users names in lower case letters.
	 *
	 * @return A copy of the Set of online users.
	 */
	public Set<String> getUsersOnline(){
		synchronized (online) {
			return new HashSet<>(online);
		}
	}

	/** Fetches a set of all the moderators that are <b>currently</b> online in the joined channel. Note that this set is
	 * <b>copy</b> of the underlying set of online moderators. Thus, changes to the original set will not be visible
	 * in the returned set, and changes to the returned set will not affect the original set.<br><br>
	 *
	 * Also worth noting is that the set only contains the moderators names in lower case letters.
	 *
	 * @return A copy of the Set of online moderators.
	 * @deprecated A few years ago, twitch sent a list of what mods were online when you connected. From that, it was
	 *             easy to maintain a set of whom where online and not. But they've removed that feature some time ago,
	 *             so this feature is now very much unreliable. It might still be doable via their Websocket API, but
	 *             that is outside of the scope of this library.
	 */
	public Set<String> getModsOnline(){
		synchronized (moderators) {
			return new HashSet<>(moderators);
		}
	}


	/** Fetches the nick of the bot, which it will use to connect to an IRC server
	 *
	 * @return The bot nick
	 */
	public String getNick() {
		return nick;
	}

	/**Adds a specific listener to the list of active listeners
	 *
	 * @param listener Listener to be added
	 */
	public void addIrcListener(TwirkListener listener){
		synchronized (listeners) {
			this.listeners.add(listener);
		}
	}

	/**Removes a specific listener from the list of active listeners
	 *
	 * @param listener Listener to be removed
	 * @return <code>true</code> if the listener was removed
	 */
	public boolean removeIrcListener(TwirkListener listener){
		synchronized (listeners) {
			return this.listeners.remove(listener);
		}
	}

    /**Connects to the Twitch server and joins the channel which was designated in the TwirkBuilder.
     *
     * @return {@code true} if connection was successful
     * @throws IOException In case the BufferedReader or BufferedWriter throws an error during connection. Might be due to timeout, socket closing or something else
     * @throws InterruptedException In case the Twirk process is interrupted while connecting
     */
    public synchronized boolean connect() throws IOException, InterruptedException{
    	if( isDisposed ){
    		logger.error("\tError. Cannot connect. This Twirk instance has been disposed.");
	    	return false;
    	}
    	if( isConnected ){
			logger.error("\tError. Cannot connect. Already connected to Twitch server");
	    	return false;
    	}

		logger.debug("\n\tCreating Twirk resources (threads, sockets...)");
    	if( !resourcesCreated ) {
            createResources(TwirkConn); //Creates a socket and our input/output threads
        }

		logger.debug("\tConnecting to Twitch\n");
        int oldTimeout = socket.getSoTimeout();
    	socket.setSoTimeout(10 * 1000); //Set a timeout for connection to 10 seconds, during connection
    	isConnected = doConnect();
    	socket.setSoTimeout(oldTimeout); //Return timeout to what it was before connecting

    	if( isConnected ){
    		//Start the output thread
    		outThread.start();

    		//Add capacities to the bot and wait for them to take effect
    		addCapacities();
    		Thread.sleep(1000);

    		//Start the input thread
    		inThread.start();

    		//Join the channel
    		serverMessage("JOIN " + channel);

    		for( TwirkListener listener: listeners ) {
                listener.onConnect();
            }

    		return true;
    	}
    	else {
    		logger.error("Connection to Twitch failed permanently. Please consult the debug logs for information");
    		return false;
		}
    }

	/**Closes the connection to the IrcServer, leaves all channels, terminates the input- and output thread and
     * frees all resources. <br><br>
     *
     * It is safe to call this method even if connections are already closed.<br><br>
     *
     * This method is different from {@link #close()} in that it calls the {@link TwirkListener#onDisconnect()} method
     * of all the listeners. A listener may thus attempt to reconnect
     */
	public synchronized void disconnect() {
		//Since several sources can call this method on program shutdown, we avoid entering it again if
		//we've already disconnected
		if( !isConnected || isDisposed ) {
            return;
        }

		isConnected = false;

		logger.info("\n\tDisconnecting from Twitch chat...");
		releaseResources();
		logger.info("\tDisconnected from Twitch chat\n");

		for( TwirkListener l : listeners ) {
            l.onDisconnect();
        }
	}

	/**Closes the connection to the IrcServer, leaves all channels, terminates the input- and output thread and
     * frees all resources. <br><br>
     *
     * It is safe to call this method even if connections are already closed.<br><br>
     *
     * This method is different from {@link Twirk#disconnect()} in that it <b>does not</b> call the
	 * {@link TwirkListener#onDisconnect()} method of any of the listeners. Thus, this method is intended to be
	 * called if you intend to end using the Twirk instance, and want to make sure no reconnect attempts are performed.
     */
	public synchronized void close(){
		if( isDisposed ) {
            return;
        }

		isConnected = false;
		isDisposed = true;

		logger.info("\n\tDisposing of IRC...");
		releaseResources();
		logger.info("\tDisposing of IRC completed\n");
	}


	//***********************************************************************************************
	//										PRIVATE and PACKAGE
	//***********************************************************************************************
	private void createResources(Connection conn) throws IOException{
		socket = socketFactory.createSocket(serverAddress, serverPort);
    	socket.setSoTimeout(this.pingIntervalSeconds * 1000);

		writer = new BufferedWriter( new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
		reader = new BufferedReader( new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

		this.outThread = new OutputThread(this, queue, reader, writer);
		this.inThread  = new InputThread(this, reader, writer, conn);

		resourcesCreated  = true;
	}

	private void releaseResources(){
		resourcesCreated = false;

		outThread.end();
		inThread.end();

		try { socket.close(); }
		catch (IOException ignored) {  }

		try { reader.close(); }
		catch (IOException ignored) {  }

		try { writer.close(); }
		catch (IOException ignored) {  }
	}


	private boolean doConnect() throws IOException{
		// Log on to the server.
		writer.write("PASS " + pass + "\r\n");
        writer.write("NICK " + nick + "\r\n");
        writer.write("USER " + nick + " 8 * : GikkBot\r\n");
        writer.flush( );


        // Read lines from the server until it tells us we have connected.
        String line;
        while ((line = reader.readLine()) != null) {
            logger.debug("IN  " + line);

            //When we get a message containing 004, we have successfully logged in
            if (line.contains("004")) {
                return true;
            }
            else if (line.contains("Error logging in")) {
                return false;
            }
        }

		//We hit this return if the reader timed out, or we reached the end of stream
        return false;
	}

	/**Gives us the appropriate Twitch capacities, such as seeing JOIN/PART messages,
	 * to send Twitch commands (such as .timeout, .mod and so on) and to see
	 * users tags (such as display color)
	 */
	private void addCapacities(){
		serverMessage("CAP REQ :twitch.tv/membership");
		serverMessage("CAP REQ :twitch.tv/commands");
		serverMessage("CAP REQ :twitch.tv/tags");
	}

    /**Tells the OutputThread how long we should wait, at minimum, in between
     * each message sent to Twitch.
     *
     * @param millis the delay
     */
    void setOutputMessageDelay(int millis){
        this.outThread.setMessageDelay(millis);
    }

	void incommingMessage(String line, Connection connect){
		//PING is a bit strange, so we need to handle it separately. And also, we want to respond to a ping
		//before we do anything else.
		if ( line.contains("PING") ) {

    		// A PING contains the message "PING MESSAGE", and we want to reply with MESSAGE as well
    		// Hence, we reply "PONG MESSAGE" . That's where the substring(5) comes from bellow, we strip
    		//out everything but the message
			logger.debug("IN  " + line);

    		serverMessage("PONG " + line.substring(5) ); //Remove the "PING " part, and send the rest back
    		return;
		}

		//Call all the appropriate listeners for the given message.
		synchronized (listeners) {
			//First, we call all onAnything messages
			for(TwirkListener l : listeners ) {
                l.onAnything( line );
            }

			TwitchMessage message = twitchMessageBuilder.build(line);


					//This message is a reply for a capacity request. Just ignore it
            String s = message.getCommand();
//			this.fileWriterV1.writeLineToFile(message.getRaw(), FileWriterType.FullDump);
			this.fileWriter.listen(message.getRaw());
            switch (s) {
                case "JOIN":
                {
                    String userName = parseUsername( message.getPrefix() );
                    for(TwirkListener l : listeners ) {
                        l.onJoin( userName );
                    }
                    break;
                }
                case "MODE":
                {
                    Mode mode = modeBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onMode( mode );
                    }
                    break;
                }
                case "PART":
                {
                    String userName = parseUsername( message.getPrefix() );
                    for(TwirkListener l : listeners ) {
                        l.onPart( userName );
                    }
                    break;
                }
                case "CLEARCHAT":
                {
                    ClearChat clearChat = clearChatBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onClearChat(clearChat);
                    }
                    break;
                }
                case "CLEARMSG":
                {
                    ClearMsg clearMsg = clearMsgBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onClearMsg(clearMsg);
                    }
                    break;
                }
                case "PRIVMSG":
                {
                    TwitchUser user = twitchUserBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onPrivMsg(user, message);
                    }
					//Setting up Database pulls
					int ID = 0;
					String Chatter;
					ArrayList<String> MessageValues = ripmessagedetails(message);
					//Checking for issues in messagedetails
//					for (int i = 0; i < MessageValues.size(); i++)
//					{
//						System.out.println(MessageValues.get(i));
//					}
					if(!MessageValues.isEmpty() ) {
						PreparedStatement ps = null;
						ResultSet rs = null;
						if(MessageValues.get(3) != null) {
							String SQLChatterRetrieval = "select \"ChatterName\", \"ChatterID\" from \"Anglebot\".\"Chatter\" where \"ChatterID\" = '" + MessageValues.get(3) + "' ";
							System.out.println(SQLChatterRetrieval);

							try {
								ps = connect.prepareStatement(SQLChatterRetrieval);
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
						else
						{
							String SQLChatterRetrieval = "select \"ChatterName\", \"ChatterID\" from \"Anglebot\".\"Chatter\" where \"ChatterID\" = '" + MessageValues.get(6) + "' ";
							System.out.println(SQLChatterRetrieval);
							try {
								ps = connect.prepareStatement(SQLChatterRetrieval);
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
						// 0 = Chat message 1 = tmessage, 2 = Chattername, 3 = UserID, 4 = MessageID, 5 = isSubscriber, 6 = ripped name
						//Creates chatter for each new private message if above select does not find it in DB.
                        try {
							Boolean Comparison = Integer.parseInt(MessageValues.get(3)) == ID;
							if(!Comparison)
							{
								String SQLChatter = "insert into \"Anglebot\".\"Chatter\" " +
										"(\"ChatterID\",\"ChatterName\",\"Subscriber\",\"GiftSubAmount\",\"DononationAmount\"," +
										"\"Top3Dono\",\"Top3Gifted\",\"DonoPosition\",\"GiftedPosition\",\"CreatedOn\",\"UpdatedOn\")" +
										"values ('" + MessageValues.get(3) + "','" + MessageValues.get(2) + "','" + MessageValues.get(5) + "'," + null + "," + null
										+ "," + null + "," + null + "," + null + "," + null + ",'" + new Date() + "'," + null + ")";
								System.out.println(SQLChatter);
								ps = connect.prepareStatement(SQLChatter);
								ps.execute();
							}
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
						//Documents
                        try {

							String sqlMessage = "insert into \"Anglebot\".\"Message\" (\"MessageID\",\"TextMessage\",\"RawMessage\",\"ChatterName\",\"ChatterID\",\"CreateOn\")" +
									"values (?,?,?,?,?,'" + new Date() + "')";
									//('" + MessageValues.get(4) + "','"  + MessageValues.get(0) + "','" + MessageValues.get(1) + "','"	+ MessageValues.get(2) + "','" + MessageValues.get(3) + "','" + new Date() + "')";
//							System.out.println(sqlMessage);
                            ps = connect.prepareStatement(sqlMessage);
							ps.setString(1,MessageValues.get(4));
							ps.setString(2,MessageValues.get(0));
							ps.setString(3,MessageValues.get(1));
							ps.setString(4,MessageValues.get(2));
							ps.setInt(5,Integer.parseInt(MessageValues.get(3)));
							System.out.println(ps.toString());
							ps.execute();
							MessageValues.clear();

                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    }
                    break;
                }
				case "WHISPER":
				{
					TwitchUser user = twitchUserBuilder.build(message);
					for(TwirkListener l : listeners ) {
						l.onWhisper(user, message);
					}
					break;
				}
                case "NOTICE":
                {
                    Notice notice = noticeBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onNotice( notice );
                    }
                    break;
                }
                case "USERSTATE":
                {
                    Userstate userstate = userstateBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onUserstate( userstate );
                    }
                    break;
                }
                case "USERNOTICE":
                {
                    TwitchUser user = twitchUserBuilder.build(message);
                    Usernotice usernotice = usernoticeBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onUsernotice(user, usernotice );
                    }
                    break;
                }
                case "ROOMSTATE":
                {
                    Roomstate roomstate = roomstateBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onRoomstate(roomstate);
                    }
                    break;
                }
                case "HOSTTARGET":
                {
                    HostTarget hostTarget = hostTargetBuilder.build(message);
                    for(TwirkListener l : listeners ) {
                        l.onHost(hostTarget);
                    }
                    break;
                }
				case "RECONNECT":
				{
					for(TwirkListener l : listeners ) {
						l.onReconnect();
					}
					break;
				}
                case "353":
                {
                    //Code 353 is USER LIST messages, which lists users online separated by a space
                    List<String> users = Arrays.asList( message.getContent().split(" ") );
                    online.addAll( users );
                    break;
                }
                case "366":
                {
                	//Code 366 means the USER LIST has ended
                    Set<String> users = Collections.unmodifiableSet(online);
                    for(TwirkListener l : listeners ) {
                        l.onNamesList(users);
                    }
                    break;
                }
                default:
                {
                    //If we've gotten all the way down here, we don't know this message's type
                    for(TwirkListener l : listeners ) {
                        l.onUnknown( line );
                    }
                }
            }
		}
	}

	private String parseUsername(String prefix) {
		/* The user name is extracted from the message's prefix.
		 * JOIN or PART messages are formatted like this:
		 *
		 * :twitch_username!twitch_username@twitch_username.tmi.twitch.tv JOIN #channel
		 */
		return prefix.substring( prefix.charAt(0) == ':' ? 1 : 0, prefix.indexOf('!'));
	}

	public int getCheerCount() {
		return CheerCount;
	}

	public void setCheerCount(int cheerCount) {
		CheerCount = cheerCount;
	}

	public double getCheervalue() {
		return Cheervalue;
	}

	public void setCheervalue(double cheervalue) {
		Cheervalue = cheervalue;
	}

	public int getSubcount() {
		return Subcount;
	}

	public void setSubcount(int subcount) {
		Subcount = subcount;
	}

	public double getSubValue() {
		return SubValue;
	}

	public void setSubValue(double subValue) {
		SubValue = subValue;
	}

	public int getTier1() {
		return Tier1;
	}

	public void setTier1(int tier1) {
		Tier1 = tier1;
	}

	public int getTier2() {
		return Tier2;
	}

	public void setTier2(int tier2) {
		Tier2 = tier2;
	}

	public int getTier3() {
		return Tier3;
	}

	public void setTier3(int tier3) {
		Tier3 = tier3;
	}

	public int getTierPrime() {
		return TierPrime;
	}

	public void setTierPrime(int tierPrime) {
		TierPrime = tierPrime;
	}

	public ArrayList<String> ripmessagedetails (TwitchMessage message)
	{
		ArrayList<String> MessageDetails = new ArrayList<>();
		String TMessage = message.getRaw();
		String ChatMessage = message.getContent();
//		System.out.println("Testing Message in:: " + TMessage);
		Pattern p = Pattern.compile("user-type= :(.*?)!");
		Pattern p5 = Pattern.compile("display-name=(.*?);");
		Pattern p2 = Pattern.compile("user-id=(.*?);");
		Pattern p3 = Pattern.compile("id=(.*?);");
		Pattern p4 = Pattern.compile("subscriber=(\\d);");
		Matcher m = p.matcher(TMessage);
		Matcher m5 = p5.matcher(TMessage);
		Matcher m2  = p2.matcher(TMessage);
		Matcher m3 = p3.matcher(TMessage);
		Matcher m4 = p4.matcher(TMessage);
		// 0 = Chat message 1 = tmessage, 2 = Chattername, 3 = UserID, 4 = MessageID, 5 = isSubscriber
		MessageDetails.add(ChatMessage);
		MessageDetails.add(TMessage);
//		System.out.println("testing group. 1:" + MessageDetails.get(0) + " 2: " + MessageDetails.get(1));
		if(m.find())
		{
			MessageDetails.add(m.group(1));
//			System.out.println("User type 1: " + m.group(1));
		}
		else
		{
			MessageDetails.add(null);
		}
		if(m2.find())
		{
			//Userid
			MessageDetails.add(m2.group(1));
//			System.out.println("User ID Matcher 2: " + m2.group(1));
		}
		else
		{
			MessageDetails.add(null);
		}
		if(m3.find())
		{
			//MessageId
			MessageDetails.add(m3.group(1));
//			System.out.println("ID - Matcher 2: " + m3.group(1));
		}
		else
		{
			MessageDetails.add(null);
		}
		if(m4.find())
		{
			//Subsciber
			MessageDetails.add(m4.group(1));
//			System.out.println("Subscriber Matcher 3: " + m4.group(1));
		}
		else
		{
			MessageDetails.add(null);
		}
		if(m5.find())
		{
			MessageDetails.add((m5.group(1)));
			//Replaces userID with display name
		}
		return MessageDetails;
	}

	public void setDonoCount(int donoCount) {
		this.donoCount = donoCount;
	}

	public int getDonoCount() {
		return donoCount;
	}

	public void setDonovalue(double donovalue) {
		this.donovalue = donovalue;
	}

	public double getDonovalue() {
		return donovalue;
	}
}
