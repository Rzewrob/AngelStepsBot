package com.gikk.twirk.twichcommands.rafflecommands;

import com.gikk.twirk.Twirk;
import com.gikk.twirk.enums.USER_TYPE;
import com.gikk.twirk.twichcommands.CommandExampleBase;
import com.gikk.twirk.types.twitchMessage.TwitchMessage;
import com.gikk.twirk.types.users.TwitchUser;

import static com.gikk.twirk.BotExample.ReadinWinnersFile;

public class ClearRaffleWinners extends CommandExampleBase {
	private static String PATTERNA = "c";

	private final Twirk twirk;
	private String file;

	public ClearRaffleWinners(Twirk twirk,String file ) {
		super(CommandType.PREFIX_COMMAND);
		this.twirk = twirk;
		this.file = file;
	}
	
	@Override
	protected String getCommandWords() {
		return  PATTERNA;
	}

	@Override
	protected USER_TYPE getMinUserPrevilidge() {
		return USER_TYPE.MOD;
	}

	protected void performCommand(String command, TwitchUser sender, TwitchMessage message) {

				twirk.OldWinners.clear();
				ReadinWinnersFile(file, this.twirk);


	}
}
