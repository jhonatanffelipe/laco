package android.view;
import android.graphics.drawable.*; import java.awt.*;
public class View { public static final int VISIBLE = 0, INVISIBLE = 4, GONE = 8; public interface OnClickListener { void onClick(View v); }
  protected android.content.Context c; public int x, y, w, h, pl, pt, pr, pb, vis; public float alfa = 1; public Drawable fundo; public ViewGroup.LayoutParams lp; public OnClickListener clique; public String fala;
  public View(android.content.Context c) { this.c = c; } public android.content.res.Resources getResources() { return c.getResources(); }
  public void setPadding(int l, int t, int r, int b) { pl = l; pt = t; pr = r; pb = b; } public void setBackground(Drawable d) { fundo = d; } public void setBackgroundColor(int x) { fundo = new ColorDrawable(x); }
  public void setOnClickListener(OnClickListener l) { clique = l; } public void setContentDescription(CharSequence s) { fala = String.valueOf(s); } public void setVisibility(int v) { vis = v; } public void setEnabled(boolean b) { } public void setAlpha(float a) { alfa = a; } public void invalidate() { } public void postInvalidateDelayed(long l) { }
  public final int getWidth() { return w; } public final int getHeight() { return h; }
  /** mw/mh: espaço oferecido; `ew`/`eh`: se é para usar exatamente. */
  public void mede(int mw, boolean ew, int mh, boolean eh) { w = ew ? mw : 0; h = eh ? mh : 0; }
  protected void onDraw(android.graphics.Canvas k) { }
  public void arruma() { }
  public void pinta(Graphics2D g) { if (vis != 0) return; Graphics2D q = (Graphics2D) g.create(x, y, w, h); if (alfa < 1) q.setComposite(AlphaComposite.SrcOver.derive(alfa)); if (fundo != null) fundo.pinta(q, w, h); onDraw(new android.graphics.Canvas(q)); filhos(q); q.dispose(); }
  protected void filhos(Graphics2D g) { } }
