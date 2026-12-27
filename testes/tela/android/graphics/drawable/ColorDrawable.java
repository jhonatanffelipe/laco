package android.graphics.drawable;
public class ColorDrawable extends Drawable { int c; public ColorDrawable(int c) { this.c = c; } @Override public void pinta(java.awt.Graphics2D g, int w, int h) { g.setColor(new java.awt.Color(c, true)); g.fillRect(0, 0, w, h); } }
