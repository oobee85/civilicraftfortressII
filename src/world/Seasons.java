package world;

public class Seasons {
	
	public static float getRateEnergy() {
		float day = (float) (1*Math.sin(Math.PI*World.ticks/Constants.NIGHT_DURATION));
		float season = (float) (-0.75*Math.sin(Math.PI*World.ticks/Constants.SEASON_DURATION) + 0.01);
		float main = day + season;
		return main;
	}
	
	// for migration
	public static double getSeason4migration() {
		return (World.ticks + Constants.SEASON_DURATION*1/2)%(Constants.SEASON_DURATION*2) / (double)Constants.SEASON_DURATION;
	}
}
