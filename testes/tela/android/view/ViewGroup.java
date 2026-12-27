package android.view;
import java.util.*;
public class ViewGroup extends View { public static class LayoutParams { public int width, height; public LayoutParams(int w, int h) { width = w; height = h; } }
  public static class MarginLayoutParams extends LayoutParams { public int l, t, r, b; public MarginLayoutParams(int w, int h) { super(w, h); } public void setMargins(int l, int t, int r, int b) { this.l = l; this.t = t; this.r = r; this.b = b; } }
  public List<View> f = new ArrayList<View>(); public ViewGroup(android.content.Context c) { super(c); }
  protected LayoutParams padrao() { return new MarginLayoutParams(-2, -2); }
  public void addView(View v) { addView(v, padrao()); } public void addView(View v, LayoutParams p) { v.lp = p; f.add(v); } public void addView(View v, int i) { v.lp = padrao(); f.add(i, v); } public void removeAllViews() { f.clear(); }
  protected static MarginLayoutParams m(View v) { if (v.lp instanceof MarginLayoutParams) return (MarginLayoutParams) v.lp; MarginLayoutParams q = new MarginLayoutParams(v.lp.width, v.lp.height); return q; }
  protected static void medeFilho(View v, int mw, boolean ew, int mh, boolean eh) { MarginLayoutParams p = m(v); int W = Math.max(0, mw - p.l - p.r), H = Math.max(0, mh - p.t - p.b); v.mede(p.width >= 0 ? p.width : W, p.width >= 0 || p.width == -1 && ew, p.height >= 0 ? p.height : H, p.height >= 0 || p.height == -1 && eh); }
  @Override protected void filhos(java.awt.Graphics2D g) { for (View v : f) v.pinta(g); }
  @Override public void arruma() { for (View v : f) v.arruma(); } }
