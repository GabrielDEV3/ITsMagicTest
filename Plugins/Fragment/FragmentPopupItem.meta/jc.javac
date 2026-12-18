import android.content.Context;
import android.view.View;

/**
 * Classe-base para popups gerenciados pelo FragmentPanel.
 *
 * <p>Não participa do TabLayout ou FragmentPager.
 */
public abstract class FragmentPopupItem extends FragmentItem {

  private boolean dismissible = true;
  private boolean showing;

  // --------------------------------------------------
  // Popup lifecycle
  // --------------------------------------------------

  public void onPopupShow() {}

  public void onPopupDismiss() {}

  // --------------------------------------------------
  // Configuration
  // --------------------------------------------------

  public boolean isDismissible() {
    return dismissible;
  }

  public void setDismissible(boolean dismissible) {
    this.dismissible = dismissible;
  }

  public boolean isShowing() {
    return showing;
  }

  // --------------------------------------------------
  // Popup operations
  // --------------------------------------------------

  /** Abre o popup através do FragmentPanel. */
  public final void show() {
    FragmentPanel parent = getParent();

    if (parent != null) {
      parent.showPopup(this);
    }
  }

  /** Solicita o fechamento do popup. */
  public final void dismiss() {
    FragmentPanel parent = getParent();

    if (parent != null) {
      parent.dismissPopup(this);
    }
  }

  // --------------------------------------------------
  // Internal state
  // --------------------------------------------------

  final void setShowing(boolean showing) {
    this.showing = showing;
  }
} 
