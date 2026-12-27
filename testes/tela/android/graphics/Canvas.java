package android.graphics;
import java.awt.*; import java.awt.geom.*;
public class Canvas { public Graphics2D g; public Canvas(Graphics2D g) { this.g = g; }
  private void f(Shape s, Paint p) { g.setColor(new java.awt.Color(p.cor, true)); if (p.s == Paint.Style.FILL) { g.fill(s); return; }
    int c = p.c == Paint.Cap.ROUND ? BasicStroke.CAP_ROUND : BasicStroke.CAP_BUTT, j = p.j == Paint.Join.ROUND ? BasicStroke.JOIN_ROUND : BasicStroke.JOIN_MITER;
    if (p.e instanceof DashPathEffect) { DashPathEffect d = (DashPathEffect) p.e; float t = 0; for (float x : d.v) t += x; g.setStroke(new BasicStroke(p.w, c, j, 10, d.v, ((d.f % t) + t) % t)); } else g.setStroke(new BasicStroke(p.w, c, j, 10));
    g.draw(s); }
  public void drawPath(Path q, Paint p) { f(q.p, p); }
  public void drawCircle(float x, float y, float r, Paint p) { f(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), p); }
  public void drawRoundRect(RectF r, float a, float b, Paint p) { f(new RoundRectangle2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top, 2 * a, 2 * b), p); }
  public void drawText(String s, float x, float y, Paint p) { Font o = p.f.f.deriveFont(p.t); double w = o.getStringBounds(s, g.getFontRenderContext()).getWidth(); g.setFont(o); g.setColor(new java.awt.Color(p.cor, true)); g.drawString(s, (float) (p.a == Paint.Align.CENTER ? x - w / 2 : x), y); } }
