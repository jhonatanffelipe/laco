package android.graphics.drawable;
public class RippleDrawable extends Drawable { Drawable d; public RippleDrawable(android.content.res.ColorStateList c, Drawable d, Drawable m) { this.d = d; } @Override public void pinta(java.awt.Graphics2D g, int w, int h) { if (d != null) d.pinta(g, w, h); } }
