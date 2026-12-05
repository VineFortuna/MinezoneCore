package anthony.bots;

/** What a bot does each tick: it decides which keys to hold and where to look. The body does the rest. */
interface BotBrain {

	void tick(Bot bot);
}
