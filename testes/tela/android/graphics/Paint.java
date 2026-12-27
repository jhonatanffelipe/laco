package android.graphics;
public class Paint { public static final int ANTI_ALIAS_FLAG = 1; public enum Style { FILL, STROKE, FILL_AND_STROKE } public enum Cap { BUTT, ROUND, SQUARE } public enum Join { MITER, ROUND, BEVEL } public enum Align { LEFT, CENTER, RIGHT }
  public int cor = 0xff000000; public Style s = Style.FILL; public float w, t = 12; public Cap c = Cap.BUTT; public Join j = Join.MITER; public Align a = Align.LEFT; public Typeface f; public PathEffect e;
  public Paint(int f) { } public void setColor(int c) { cor = c; } public void setStyle(Style x) { s = x; } public void setStrokeWidth(float x) { w = x; } public void setStrokeCap(Cap x) { c = x; } public void setStrokeJoin(Join x) { j = x; }
  public void setTextAlign(Align x) { a = x; } public Typeface setTypeface(Typeface x) { return f = x; } public void setTextSize(float x) { t = x; } public PathEffect setPathEffect(PathEffect x) { return e = x; } }
