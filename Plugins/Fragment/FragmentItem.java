
import android.content.Context;
import android.view.View;

/**
 * Classe-base para páginas gerenciadas pelo FragmentPanel.
 */
public abstract class FragmentItem {

    private FragmentPanel parent;
    private View view;

    private boolean attached;
    private boolean bound;

    // --------------------------------------------------
    // Identification
    // --------------------------------------------------

    public abstract String getId();

    public abstract String getTitle();

    // --------------------------------------------------
    // View
    // --------------------------------------------------

    public abstract View onCreateView(Context context);

    // --------------------------------------------------
    // Lifecycle
    // --------------------------------------------------

    public void onAttach() {
    }

    public void onBindView() {
    }

    public void onUnbindView() {
    }

    public void onDetach() {
    }

    // --------------------------------------------------
    // Selection
    // --------------------------------------------------

    public void onSelected() {
    }

    public void onUnselected() {
    }

    // --------------------------------------------------
    // Updates
    // --------------------------------------------------

    public void updateUI() {
    }

    public void updateUIVisible() {
    }

    public void minimizedUpdate() {
    }

    public void lpTaskUpdate() {
    }

    // --------------------------------------------------
    // Accessors
    // --------------------------------------------------

    public final FragmentPanel getParent() {
        return parent;
    }

    public final Context getContext() {
        return parent == null
                ? null
                : parent.getFragmentContext();
    }

    public final View getView() {
        return view;
    }

    public final boolean isAttached() {
        return attached;
    }

    public final boolean isBound() {
        return bound;
    }

    // --------------------------------------------------
    // Internal lifecycle
    // --------------------------------------------------

    final void performAttach(FragmentPanel parent) {
        this.parent = parent;

        if (!attached) {
            attached = true;
            onAttach();
        }
    }

    final View performCreateView(Context context) {
        if (view == null) {
            view = onCreateView(context);
        }

        return view;
    }

    final void performBindView() {
        if (!bound) {
            bound = true;
            onBindView();
        }
    }

    final void performUnbindView() {
        if (bound) {
            bound = false;
            onUnbindView();
        }
    }

    final void performDetach() {
        performUnbindView();

        if (attached) {
            attached = false;
            onDetach();
        }

        view = null;
        parent = null;
    }

    final void performUpdateUI() {
        updateUI();
    }

    final void performUpdateUIVisible() {
        updateUIVisible();
    }

    final void performMinimizedUpdate() {
        minimizedUpdate();
    }

    final void performLpTaskUpdate() {
        lpTaskUpdate();
    }
}
