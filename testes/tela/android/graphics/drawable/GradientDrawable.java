package android.graphics.drawable;
import java.awt.*; import java.awt.geom.*;
public class GradientDrawable extends Drawable { int c, b, l; float r; public void setColor(int x) { c = x; } public void setCornerRadius(float x) { r = x; } public void setStroke(int w, int x) { l = w; b = x; }
  @Override public void pinta(Graphics2D g, int w, int h) { float m = l / 2f; Shape s = new RoundRectangle2D.Float(m, m, w - l, h - l, 2 * r, 2 * r); g.setColor(new Color(c, true)); g.fill(s); if (l > 0) { g.setStroke(new BasicStroke(l)); g.setColor(new Color(b, true)); g.draw(s); } } }
