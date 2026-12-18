import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

public class FragmentPager extends LinearLayout {

  public interface OnPageSelectedListener {
    void onPageSelected(int position);
  }

  private final List<String> titles = new ArrayList<>();
  private final List<Button> tabs = new ArrayList<>();

  private HorizontalScrollView tabScrollView;
  private LinearLayout tabLayout;
  private FrameLayout pageContainer;

  private int currentItem = -1;

  private OnPageSelectedListener listener;

  public FragmentPager(Context context) {
    super(context);

    setOrientation(VERTICAL);

    tabScrollView = new HorizontalScrollView(context);
    tabScrollView.setHorizontalScrollBarEnabled(false);
    tabScrollView.setFillViewport(false);

    tabLayout = new LinearLayout(context);
    tabLayout.setOrientation(HORIZONTAL);
    tabLayout.setGravity(Gravity.CENTER_VERTICAL);

    tabScrollView.addView(tabLayout, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    pageContainer = new FrameLayout(context);

    addView(tabScrollView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    addView(pageContainer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
  }

  public void setOnPageSelectedListener(OnPageSelectedListener listener) {
    this.listener = listener;
  }

  public void addPage(String title) {
    titles.add(title);
    rebuildTabs();

    if (currentItem == -1) {
      setCurrentItem(0);
    }
  }

  public void removePage(int position) {
    if (position < 0 || position >= titles.size()) {
      return;
    }

    titles.remove(position);

    if (position < currentItem) {
      currentItem--;
    } else if (position == currentItem) {
      currentItem = -1;
    }

    rebuildTabs();

    if (titles.isEmpty()) {
      clearPage();
    } else if (currentItem == -1) {
      setCurrentItem(Math.min(position, titles.size() - 1));
    } else {
      updateSelection();
    }
  }

  public void setPageTitle(int position, String title) {
    if (position < 0 || position >= titles.size()) {
      return;
    }

    titles.set(position, title);
    rebuildTabs();
    updateSelection();
  }

  public void setCurrentItem(int position) {
    if (position < 0 || position >= titles.size()) {
      return;
    }

    if (currentItem == position) {
      return;
    }

    currentItem = position;

    updateSelection();

    if (listener != null) {
      listener.onPageSelected(position);
    }

    scrollToSelectedTab(position);
  }

  public int getCurrentItem() {
    return currentItem;
  }

  public int getPageCount() {
    return titles.size();
  }

  public void showPage(View view) {
    pageContainer.removeAllViews();

    if (view == null) {
      return;
    }

    if (view.getParent() instanceof ViewGroup) {
      ((ViewGroup) view.getParent()).removeView(view);
    }

    pageContainer.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
  }

  public void clearPage() {
    pageContainer.removeAllViews();
  }

  private void rebuildTabs() {
    tabLayout.removeAllViews();
    tabs.clear();

    for (int i = 0; i < titles.size(); i++) {
      final int position = i;

      Button button = new Button(getContext());

      button.setText(titles.get(i));
      button.setAllCaps(false);
      button.setGravity(Gravity.CENTER);

      button.setOnClickListener(v -> setCurrentItem(position));

      tabLayout.addView(button, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));

      tabs.add(button);
    }

    updateSelection();
  }

  private void updateSelection() {
    for (int i = 0; i < tabs.size(); i++) {
      Button button = tabs.get(i);

      boolean selected = i == currentItem;

      button.setSelected(selected);
      button.setAlpha(selected ? 1f : 0.65f);

      button.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    }
  }

  private void scrollToSelectedTab(int position) {
    if (position < 0 || position >= tabs.size()) {
      return;
    }

    final View tab = tabs.get(position);

    tabScrollView.post(
        () -> {
          int scrollX = tab.getLeft() - (tabScrollView.getWidth() - tab.getWidth()) / 2;

          tabScrollView.smoothScrollTo(Math.max(0, scrollX), 0);
        });
  }

  private int dp(float value) {
    return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
  }
} 
