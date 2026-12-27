package android.content.res;
public final class AssetManager { public static java.io.File pasta; public java.io.InputStream open(String n) throws java.io.IOException { return new java.io.FileInputStream(new java.io.File(pasta, n)); } }
