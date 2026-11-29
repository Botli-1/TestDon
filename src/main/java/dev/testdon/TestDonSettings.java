package dev.testdon;

public final class TestDonSettings {

private TestDonSettings() {}

// Main modules
public static boolean entities = false;
public static boolean chests = false;
public static boolean sounds = false;
public static boolean chunkFinder = false;
public static boolean freecam = false;

// Chest ESP - Appearance
public static boolean chestBox = true;

public static int chestRed = 255;
public static int chestGreen = 0;
public static int chestBlue = 0;
public static int chestOpacity = 125;

// Chest ESP - Tracers
public static boolean chestTracers = false;

public static int tracerRed = 255;
public static int tracerGreen = 255;
public static int tracerBlue = 255;

// Chest ESP - Container types
public static boolean chestNormal = true;
public static boolean chestTrapped = true;
public static boolean chestEnder = true;
public static boolean chestShulker = true;
public static boolean chestBarrel = true;
public static boolean chestHopper = false;
public static boolean chestDispenser = false;
public static boolean chestDropper = false;
public static boolean chestFurnace = false;

// Chest ESP - Extra
public static boolean chestShowDistance = false;
public static boolean chestShowName = false;

}
