package android.widget;
import android.view.*;
public class LinearLayout extends ViewGroup { public static final int VERTICAL = 1; public static class LayoutParams extends ViewGroup.MarginLayoutParams { public float weight; public LayoutParams(int w, int h) { super(w, h); } public LayoutParams(int w, int h, float p) { super(w, h); weight = p; } }
  boolean v; int g = 48; public LinearLayout(android.content.Context c) { super(c); } public void setOrientation(int o) { v = o == 1; } public void setGravity(int x) { g = x; if ((x & 112) == 0) g |= 48; }
  @Override protected ViewGroup.LayoutParams padrao() { return new LayoutParams(v ? -1 : -2, -2); }
  static float peso(View x) { return x.lp instanceof LayoutParams ? ((LayoutParams) x.lp).weight : 0; }
  @Override public void mede(int mw, boolean ew, int mh, boolean eh) { int W = mw - pl - pr, H = mh - pt - pb, uso = 0, cruz = 0; float s = 0;
    for (View x : f) { if (x.vis == 8) { x.w = x.h = 0; continue; } float p = peso(x); s += p; if (p > 0 && (v ? eh : ew)) { uso += v ? m(x).t + m(x).b : m(x).l + m(x).r; continue; } if (v) medeFilho(x, W, ew, Math.max(0, H - uso), false); else medeFilho(x, Math.max(0, W - uso), false, H, eh); uso += v ? x.h + m(x).t + m(x).b : x.w + m(x).l + m(x).r; }
    int resto = Math.max(0, (v ? H : W) - uso); if (s > 0 && (v ? eh : ew)) for (View x : f) { float p = peso(x); if (p == 0 || x.vis == 8) continue; int q = (int) (resto * p / s); MarginLayoutParams k = m(x); if (v) x.mede(k.width >= 0 ? k.width : W - k.l - k.r, k.width >= 0 || k.width == -1, q, true); else x.mede(q, true, k.height >= 0 ? k.height : H - k.t - k.b, k.height >= 0 || k.height == -1 && eh); uso += q; }
    for (View x : f) if (x.vis != 8) cruz = Math.max(cruz, v ? x.w + m(x).l + m(x).r : x.h + m(x).t + m(x).b);
    w = ew ? mw : Math.min(mw, (v ? cruz : uso) + pl + pr); h = eh ? mh : (v ? uso : cruz) + pt + pb; total = uso;
    if (v && !ew) for (View x : f) if (m(x).width == -1) medeFilho(x, w - pl - pr, true, x.h + m(x).t + m(x).b, true);
    if (!v && !eh) for (View x : f) if (m(x).height == -1) medeFilho(x, x.w + m(x).l + m(x).r, true, h - pt - pb, true); }
  int total;
  @Override public void arruma() { int p = v ? pt + ((g & 112) == 16 ? (h - pt - pb - total) / 2 : 0) : pl + ((g & 7) == 1 ? (w - pl - pr - total) / 2 : 0);
    for (View x : f) { if (x.vis == 8) continue; MarginLayoutParams k = m(x); if (v) { x.y = p + k.t; x.x = (g & 7) == 1 ? pl + (w - pl - pr - x.w + k.l - k.r) / 2 : pl + k.l; p = x.y + x.h + k.b; } else { x.x = p + k.l; x.y = (g & 112) == 16 ? pt + (h - pt - pb - x.h + k.t - k.b) / 2 : pt + k.t; p = x.x + x.w + k.r; } } super.arruma(); } }
