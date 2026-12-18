import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

public abstract class FragmentPanel extends ViewPanel {

  private final List<FragmentItem> fragments = new ArrayList<>();

  private final List<FragmentPopupItem> popupItems = new ArrayList<>();

  private Context fragmentContext;

  // Root
  private FrameLayout root;

  // Camada de conteúdo
  private FrameLayout contentContainer;

  // Camada de popup
  private FrameLayout popupContainer;

  // Componentes
  private FragmentPager pager;

  private FragmentPopupItem currentPopup;

  private int currentItem = -1;

  private boolean fragmentsCreated;

  // --------------------------------------------------
  // Fragment creation
  // --------------------------------------------------

  protected void onCreateFragments() {}

  public final Context getFragmentContext() {
    return fragmentContext;
  }

  public final FrameLayout getRoot() {
    return root;
  }

  public final FrameLayout getContentContainer() {
    return contentContainer;
  }

  public final FrameLayout getPopupContainer() {
    return popupContainer;
  }

  public final FragmentPager getPager() {
    return pager;
  }

  // --------------------------------------------------
  // Fragment registration
  // --------------------------------------------------

  protected final void addFragment(FragmentItem fragment) {
    if (fragment == null) {
      throw new IllegalArgumentException("Fragment cannot be null");
    }

    if (findFragment(fragment.getId()) != null) {
      throw new IllegalArgumentException("Duplicate fragment: " + fragment.getId());
    }

    fragments.add(fragment);

    if (fragmentContext != null) {
      fragment.performAttach(this);

      if (pager != null) {
        pager.addPage(fragment.getTitle());

        if (currentItem == -1) {
          setCurrentItem(0);
        }
      }
    }
  }

  public final FragmentItem findFragment(String id) {
    for (FragmentItem fragment : fragments) {
      if (fragment.getId().equals(id)) {
        return fragment;
      }
    }

    return null;
  }

  public final List<FragmentItem> getFragments() {
    return new ArrayList<>(fragments);
  }

  public final FragmentItem getCurrentFragment() {
    if (currentItem < 0 || currentItem >= fragments.size()) {
      return null;
    }

    return fragments.get(currentItem);
  }

  public final int getCurrentItem() {
    return currentItem;
  }

  // --------------------------------------------------
  // Fragment navigation
  // --------------------------------------------------

  public final void setCurrentItem(String id) {
    for (int i = 0; i < fragments.size(); i++) {
      if (fragments.get(i).getId().equals(id)) {
        setCurrentItem(i);
        return;
      }
    }
  }

  public final void setCurrentItem(int position) {
    if (position < 0 || position >= fragments.size()) {
      return;
    }

    if (position == currentItem) {
      return;
    }

    FragmentItem previous = getCurrentFragment();

    if (previous != null) {
      previous.performUnbindView();
      previous.onUnselected();
    }

    currentItem = position;

    FragmentItem selected = fragments.get(position);

    View view = selected.performCreateView(fragmentContext);

    if (view == null) {
      throw new IllegalStateException("Fragment returned null View: " + selected.getId());
    }

    pager.showPage(view);

    selected.performBindView();
    selected.onSelected();

    if (pager.getCurrentItem() != position) {
      pager.setCurrentItem(position);
    }
  }

  public final void removeFragment(String id) {
    int index = indexOf(id);

    if (index < 0) {
      return;
    }

    boolean removingCurrent = index == currentItem;

    if (removingCurrent) {
      FragmentItem current = getCurrentFragment();

      if (current != null) {
        current.performUnbindView();
        current.onUnselected();
      }

      pager.clearPage();
      currentItem = -1;
    }

    FragmentItem removed = fragments.remove(index);

    removed.performDetach();

    pager.removePage(index);

    if (index < currentItem) {
      currentItem--;
    }

    if (fragments.isEmpty()) {
      currentItem = -1;
    } else if (removingCurrent) {
      setCurrentItem(Math.min(index, fragments.size() - 1));
    } else {
      pager.setCurrentItem(currentItem);
    }
  }

  private int indexOf(String id) {
    for (int i = 0; i < fragments.size(); i++) {
      if (fragments.get(i).getId().equals(id)) {
        return i;
      }
    }

    return -1;
  }

  // --------------------------------------------------
  // Popup management
  // --------------------------------------------------

  /**
   * Abre um popup.
   *
   * <p>O popup permanece registrado enquanto o painel estiver ativo, mesmo depois de fechado.
   */
  public final void showPopup(FragmentPopupItem popup) {
    if (popup == null || fragmentContext == null) {
      return;
    }

    if (popup == currentPopup) {
      return;
    }

    if (popup.getParent() != null && popup.getParent() != this) {
      throw new IllegalArgumentException("Popup belongs to another FragmentPanel");
    }

    if (currentPopup != null) {
      dismissPopupInternal(currentPopup);
    }

    if (!popupItems.contains(popup)) {
      popupItems.add(popup);
    }

    if (!popup.isAttached()) {
      popup.performAttach(this);
    }

    View view = popup.performCreateView(fragmentContext);

    if (view == null) {
      throw new IllegalStateException("Popup returned null View: " + popup.getId());
    }

    if (view.getParent() instanceof ViewGroup) {
      ((ViewGroup) view.getParent()).removeView(view);
    }

    FrameLayout popupContent = new FrameLayout(fragmentContext);

    popupContent.setBackgroundColor(Color.rgb(45, 45, 45));
    popupContent.setElevation(dp(12));

    popupContent.setOnClickListener(
        v -> {
          // Impede que o toque no conteúdo feche o popup.
        });

    popupContent.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    popupContainer.removeAllViews();

    popupContainer.addView(popupContent, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

    popupContainer.setVisibility(View.VISIBLE);

    currentPopup = popup;

    popup.performBindView();
    popup.onPopupShow();
  }

  /** Fecha o popup atual. */
  public final void dismissPopup(FragmentPopupItem popup) {
    if (popup == null || popup != currentPopup) {
      return;
    }

    if (!popup.isDismissible()) {
      return;
    }

    dismissPopupInternal(popup);
  }

  /** Fecha o popup sem verificar dismissible. */
  private void dismissPopupInternal(FragmentPopupItem popup) {
    if (popup != currentPopup) {
      return;
    }

    popup.performUnbindView();
    popup.onPopupDismiss();

    popupContainer.removeAllViews();
    popupContainer.setVisibility(View.GONE);

    currentPopup = null;
  }

  public final FragmentPopupItem getCurrentPopup() {
    return currentPopup;
  }

  public final boolean isPopupShowing() {
    return currentPopup != null;
  }

  // --------------------------------------------------
  // Root creation
  // --------------------------------------------------

  @Override
  public View onAttach() {
    fragmentContext = new AView().getContext();

    if (!fragmentsCreated) {
      onCreateFragments();
      fragmentsCreated = true;
    }

    root = new FrameLayout(fragmentContext);

    // Conteúdo principal
    contentContainer = new FrameLayout(fragmentContext);

    root.addView(contentContainer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    // Popup acima do conteúdo
    popupContainer = new FrameLayout(fragmentContext);

    popupContainer.setVisibility(View.GONE);
    popupContainer.setBackgroundColor(0x99000000);

    popupContainer.setOnClickListener(
        v -> {
          if (currentPopup != null && currentPopup.isDismissible()) {
            dismissPopup(currentPopup);
          }
        });

    root.addView(popupContainer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    // Pager dentro da camada de conteúdo
    pager = new FragmentPager(fragmentContext);

    contentContainer.addView(pager, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    // Anexa os fragmentos
    for (FragmentItem fragment : fragments) {
      fragment.performAttach(this);
      pager.addPage(fragment.getTitle());
    }

    // Sincroniza as abas com o FragmentPanel
    pager.setOnPageSelectedListener(position -> setCurrentItem(position));

    if (!fragments.isEmpty()) {
      setCurrentItem(currentItem < 0 ? 0 : currentItem);
    }

    return root;
  }

  // --------------------------------------------------
  // Lifecycle
  // --------------------------------------------------

  @Override
  public void onBindView() {
    FragmentItem current = getCurrentFragment();

    if (current != null) {
      current.performBindView();
    }

    if (currentPopup != null) {
      currentPopup.performBindView();
    }
  }

  @Override
  public void onUnbindView() {
    FragmentItem current = getCurrentFragment();

    if (current != null) {
      current.performUnbindView();
    }

    if (currentPopup != null) {
      currentPopup.performUnbindView();
    }
  }

  @Override
  public void updateUI() {
    FragmentItem current = getCurrentFragment();

    if (current != null) {
      current.performUpdateUI();
    }

    if (currentPopup != null) {
      currentPopup.performUpdateUI();
    }
  }

  @Override
  public void updateUIVisible() {
    FragmentItem current = getCurrentFragment();

    if (current != null) {
      current.performUpdateUIVisible();
    }

    if (currentPopup != null) {
      currentPopup.performUpdateUIVisible();
    }
  }

  @Override
  public void minimizedUpdate() {
    FragmentItem current = getCurrentFragment();

    if (current != null) {
      current.performMinimizedUpdate();
    }

    if (currentPopup != null) {
      currentPopup.performMinimizedUpdate();
    }
  }

  @Override
  public void lpTaskUpdate() {
    FragmentItem current = getCurrentFragment();

    if (current != null) {
      current.performLpTaskUpdate();
    }

    if (currentPopup != null) {
      currentPopup.performLpTaskUpdate();
    }
  }

  @Override
  public void onDetach() {
    // Fecha o popup atual.
    if (currentPopup != null) {
      dismissPopupInternal(currentPopup);
    }

    // Destrói os popups registrados.
    for (FragmentPopupItem popup : new ArrayList<>(popupItems)) {
      popup.performDetach();
    }

    popupItems.clear();

    // Destrói os fragmentos registrados.
    for (FragmentItem fragment : new ArrayList<>(fragments)) {
      fragment.performDetach();
    }

    fragments.clear();

    currentItem = -1;
    fragmentsCreated = false;

    root = null;
    contentContainer = null;
    popupContainer = null;
    pager = null;
    fragmentContext = null;
  }

  // --------------------------------------------------
  // Utilities
  // --------------------------------------------------

  private int dp(float value) {
    return (int) (value * fragmentContext.getResources().getDisplayMetrics().density + 0.5f);
  }
} 
