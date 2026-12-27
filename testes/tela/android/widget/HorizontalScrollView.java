package android.widget;
import android.view.*;
public class HorizontalScrollView extends FrameLayout { public HorizontalScrollView(android.content.Context c) { super(c); } public void setHorizontalScrollBarEnabled(boolean b) { }
  @Override public void mede(int mw, boolean ew, int mh, boolean eh) { View v = f.get(0); v.mede(1 << 20, false, mh, false); w = mw; h = v.h; } }
