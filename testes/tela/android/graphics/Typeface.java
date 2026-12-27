package android.graphics;
public class Typeface { public java.awt.Font f; public static Typeface createFromAsset(android.content.res.AssetManager a, String n) { try { Typeface t = new Typeface(); t.f = java.awt.Font.createFont(0, a.open(n)); return t; } catch (Exception e) { throw new RuntimeException(e); } } }
