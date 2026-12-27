package android.widget;
import android.view.*;
public class FrameLayout extends ViewGroup { public static class LayoutParams extends ViewGroup.MarginLayoutParams { public int gravity = -1; public LayoutParams(int w, int h) { super(w, h); } public LayoutParams(int w, int h, int g) { super(w, h); gravity = g; } }
  public FrameLayout(android.content.Context c) { super(c); } protected boolean solto() { return false; } protected boolean enche;
  @Override protected ViewGroup.LayoutParams padrao() { return new LayoutParams(-1, -1); }
  @Override public void mede(int mw, boolean ew, int mh, boolean eh) { int a = 0, b = 0; for (View v : f) { medeFilho(v, mw - pl - pr, ew, solto() ? 1 << 20 : mh - pt - pb, !solto() && eh); if (enche && v.h < mh - pt - pb) v.mede(v.w, true, mh - pt - pb, true); a = Math.max(a, v.w + m(v).l + m(v).r); b = Math.max(b, v.h + m(v).t + m(v).b); }
    w = ew ? mw : Math.min(mw, a + pl + pr); h = eh ? mh : Math.min(mh, b + pt + pb); }
  @Override public void arruma() { for (View v : f) { int g = v.lp instanceof LayoutParams ? ((LayoutParams) v.lp).gravity : -1; v.x = g == Gravity.CENTER ? (w - v.w) / 2 : pl + m(v).l; v.y = g == Gravity.CENTER ? (h - v.h) / 2 : pt + m(v).t; } super.arruma(); } }
