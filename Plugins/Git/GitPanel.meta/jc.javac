import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;

import java.net.HttpURLConnection;
import java.net.URL;

import java.util.List;
import java.util.Set;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.Status;
import org.eclipse.jgit.api.ListBranchCommand;
import org.eclipse.jgit.api.PullResult;

import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.PersonIdent;

import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.transport.PushResult;

import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.diff.DiffEntry;

@PanelInflateMenu("Git")
public class GitPanel extends FragmentPanel {

  private static final String REMOTE = "origin";
  private static final String GITHUB_API = "https://api.github.com";

  private Context context;

  private LinearLayout root;
  private FrameLayout fragmentRoot;

  private TextView statusText;
  private TextView branchText;
  private TextView repositoryText;

  private Git git;

  private volatile String githubToken;

  private File repositoryDirectory;

  private ExecutorService executor;

  private volatile boolean attached;

  // ==================================================
  // LIFECYCLE
  // ==================================================

  public GitPanel() {}

  @Override
  protected void onCreateFragments() {
    addFragment(new RepositoryFragment());
    addFragment(new BranchesFragment());
    addFragment(new CommitFragment());
    addFragment(new TagsFragment());
    addFragment(new RemoteFragment());
    addFragment(new GitHubFragment());
  }

  @Override
  public View onAttach() {
    super.setTitle("Git Panel");

    context = new AView().getContext();
    attached = true;

    executor = Executors.newSingleThreadExecutor();

    repositoryDirectory = new File(Directories.getProjectFolder(), "Files");

    root = new LinearLayout(context);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(Color.rgb(25, 25, 25));

    createHeader();

    // O FragmentPanel cria o root, TabLayout e FragmentPager.
    fragmentRoot = (FrameLayout) super.onAttach();

    root.addView(fragmentRoot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

    initializeRepository();

    return root;
  }

  @Override
  public void onBindView() {
    attached = true;

    if (executor == null || executor.isShutdown()) {
      executor = Executors.newSingleThreadExecutor();
    }

    super.onBindView();

    refreshUI();
  }

  @Override
  public void onUnbindView() {
    super.onUnbindView();
  }

  @Override
  public void updateUI() {
    super.updateUI();
    refreshUI();
  }

  @Override
  public void updateUIVisible() {
    super.updateUIVisible();
    refreshUI();
  }

  @Override
  public void minimizedUpdate() {
    super.minimizedUpdate();
  }

  @Override
  public void lpTaskUpdate() {
    super.lpTaskUpdate();
  }

  @Override
  public void onDetach() {
    attached = false;

    if (executor != null) {
      executor.shutdownNow();
      executor = null;
    }

    closeRepository();

    githubToken = null;

    super.onDetach();

    statusText = null;
    branchText = null;
    repositoryText = null;

    fragmentRoot = null;
    root = null;
    context = null;
  }

  private void closeRepository() {
    if (git != null) {
      try {
        git.close();
      } catch (Exception ignored) {
      }

      git = null;
    }
  }

  // ==================================================
  // HEADER
  // ==================================================

  private void createHeader() {
    LinearLayout header = new LinearLayout(context);

    header.setGravity(Gravity.CENTER_VERTICAL);
    header.setPadding(dp(12), dp(8), dp(12), dp(8));

    header.setBackgroundColor(Color.rgb(35, 35, 35));

    TextView title = text("Git Panel", 18, Color.WHITE);

    title.setTypeface(null, Typeface.BOLD);

    header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

    root.addView(header, new LinearLayout.LayoutParams(-1, -2));
  }

  // ==================================================
  // AUTHENTICATION
  // ==================================================

  private UsernamePasswordCredentialsProvider credentials() {
    if (githubToken == null || githubToken.isEmpty()) {
      return null;
    }

    return new UsernamePasswordCredentialsProvider("x-access-token", githubToken);
  }

  // ==================================================
  // REPOSITORY
  // ==================================================

  private void initializeRepository() {
    try {
      if (!new File(repositoryDirectory, ".git").exists()) {
        setStatus("Repository not initialized", true);
        return;
      }

      closeRepository();

      git = Git.open(repositoryDirectory);

      setStatus("Repository opened with JGit", false);

      refreshUI();

    } catch (Exception e) {
      showMessage("Repository error:\n" + error(e));
    }
  }

  private void initializeGit() {
    confirm(
        "Initialize repository",
        "Initialize Git inside Files?",
        () ->
            execute(
                () -> {
                  if (!repositoryDirectory.exists() && !repositoryDirectory.mkdirs()) {
                    throw new IOException("Could not create Files directory");
                  }

                  if (new File(repositoryDirectory, ".git").exists()) {
                    throw new Exception("Repository already initialized");
                  }

                  closeRepository();

                  git = Git.init().setDirectory(repositoryDirectory).call();

                  return "Repository initialized successfully";
                }));
  }

  private void requireRepository() {
    if (git == null) {
      throw new IllegalStateException("Repository is not initialized");
    }
  }

  private Repository repo() {
    requireRepository();
    return git.getRepository();
  }

  // ==================================================
  // BRANCHES
  // ==================================================

  private void showBranches() {
    execute(
        () -> {
          requireRepository();

          List<Ref> branches = git.branchList().setListMode(ListBranchCommand.ListMode.ALL).call();

          String current = repo().getBranch();

          StringBuilder output = new StringBuilder();

          output.append("Current branch: ").append(current).append("\n\n");

          for (Ref branch : branches) {
            String name = Repository.shortenRefName(branch.getName());

            boolean isCurrent = branch.getName().equals(Constants.R_HEADS + current);

            output.append(isCurrent ? "* " : "  ").append(name).append('\n');
          }

          return output.toString();
        });
  }

  private void showCreateBranch() {
    showInput(
        "Create branch",
        "Branch name",
        "Create",
        name ->
            execute(
                () -> {
                  requireRepository();

                  git.branchCreate().setName(name).call();

                  return "Branch created: " + name;
                }));
  }

  private void showCheckoutBranch() {
    showInput(
        "Checkout branch",
        "Branch name",
        "Checkout",
        name ->
            execute(
                () -> {
                  requireRepository();

                  git.checkout().setName(name).call();

                  return "Checked out: " + name;
                }));
  }

  private void showDeleteBranch() {
    showInput(
        "Delete branch",
        "Branch name",
        "Delete",
        name ->
            confirm(
                "Confirm deletion",
                "Delete branch " + name + "?",
                () ->
                    execute(
                        () -> {
                          requireRepository();

                          git.branchDelete().setBranchNames(name).setForce(false).call();

                          return "Branch deleted: " + name;
                        })));
  }

  private void showPublishBranch() {
    showInput(
        "Publish new branch",
        "feature/my-branch",
        "Publish",
        name ->
            execute(
                () -> {
                  requireRepository();

                  String branchName = name.trim();

                  git.branchCreate().setName(branchName).call();

                  git.checkout().setName(branchName).call();

                  git.push().setRemote(REMOTE).setRefSpecs(new RefSpec("refs/heads/" + branchName + ":refs/heads/" + branchName)).setCredentialsProvider(credentials()).call();

                  return "Branch published:\n" + branchName;
                }));
  }

  // ==================================================
  // TAGS
  // ==================================================

  private void showTags() {
    execute(
        () -> {
          requireRepository();

          List<Ref> tags = git.tagList().call();

          if (tags.isEmpty()) {
            return "No tags found";
          }

          StringBuilder output = new StringBuilder("Tags:\n\n");

          for (Ref tag : tags) {
            output.append("* ").append(Repository.shortenRefName(tag.getName())).append('\n');
          }

          return output.toString();
        });
  }

  private void showCreateTag() {
    showInput(
        "Create tag",
        "v1.0.0",
        "Create",
        name ->
            execute(
                () -> {
                  requireRepository();

                  git.tag().setName(name).call();

                  return "Tag created: " + name;
                }));
  }

  private void showDeleteTag() {
    showInput(
        "Delete tag",
        "Tag name",
        "Delete",
        name ->
            confirm(
                "Delete tag",
                "Delete tag " + name + "?",
                () ->
                    execute(
                        () -> {
                          requireRepository();

                          git.tagDelete().setTags(name).call();

                          return "Tag deleted: " + name;
                        })));
  }

  // ==================================================
  // COMMITS
  // ==================================================

  private void stageAll() {
    execute(
        () -> {
          requireRepository();

          git.add().addFilepattern(".").call();

          return "All files staged";
        });
  }

  private void showCommit() {
    showInput(
        "Create commit",
        "Commit message",
        "Commit",
        message ->
            execute(
                () -> {
                  requireRepository();

                  if (message.trim().isEmpty()) {
                    throw new Exception("Commit message is required");
                  }

                  Repository repository = repo();

                  String name = repository.getConfig().getString("user", null, "name");

                  String email = repository.getConfig().getString("user", null, "email");

                  if (name == null || name.trim().isEmpty()) {
                    name = "Android User";
                  }

                  if (email == null || email.trim().isEmpty()) {
                    email = "android@localhost";
                  }

                  PersonIdent author = new PersonIdent(name, email);

                  RevCommit commit = git.commit().setMessage(message.trim()).setAuthor(author).setCommitter(author).call();

                  return "Commit created:\n" + commit.getId().getName();
                }));
  }

  private void showHistory() {
    execute(
        () -> {
          requireRepository();

          Iterable<RevCommit> commits = git.log().call();

          StringBuilder output = new StringBuilder("Commit history:\n\n");

          int count = 0;

          for (RevCommit commit : commits) {
            output.append(commit.getId().abbreviate(8).name()).append('\n').append(commit.getShortMessage()).append('\n').append(commit.getAuthorIdent().getName()).append(" - ").append(commit.getAuthorIdent().getWhen()).append("\n\n");

            count++;
          }

          return count == 0 ? "No commits found" : output.toString();
        });
  }

  // ==================================================
  // WORKING TREE
  // ==================================================

  private String statusOutput(Status status) {
    StringBuilder output = new StringBuilder();

    appendStatus(output, "Added", status.getAdded());
    appendStatus(output, "Changed", status.getChanged());
    appendStatus(output, "Modified", status.getModified());
    appendStatus(output, "Removed", status.getRemoved());
    appendStatus(output, "Missing", status.getMissing());
    appendStatus(output, "Untracked", status.getUntracked());
    appendStatus(output, "Conflicting", status.getConflicting());

    if (output.length() == 0) {
      return "Working tree clean";
    }

    return output.toString();
  }

  private void appendStatus(StringBuilder output, String label, Set<String> files) {
    if (files == null || files.isEmpty()) {
      return;
    }

    output.append(label).append(":\n");

    for (String file : files) {
      output.append("  ").append(file).append('\n');
    }

    output.append('\n');
  }

  private void refresh() {
    execute(
        () -> {
          requireRepository();

          Status status = git.status().call();

          return "Branch: " + repo().getBranch() + "\n\n" + statusOutput(status);
        });
  }

  private void showStatus() {
    execute(
        () -> {
          requireRepository();
          return statusOutput(git.status().call());
        });
  }

  private void showDiff() {
    execute(
        () -> {
          requireRepository();

          List<DiffEntry> differences = git.diff().call();

          List<DiffEntry> staged = git.diff().setCached(true).call();

          StringBuilder output = new StringBuilder();

          output.append("UNSTAGED:\n\n");
          appendDiffEntries(output, differences);

          output.append("\nSTAGED:\n\n");
          appendDiffEntries(output, staged);

          return output.toString();
        });
  }

  private void appendDiffEntries(StringBuilder output, List<DiffEntry> entries) {
    if (entries.isEmpty()) {
      output.append("No changes\n");
      return;
    }

    for (DiffEntry entry : entries) {
      output.append(entry.getChangeType()).append("  ").append(entry.getOldPath()).append(" -> ").append(entry.getNewPath()).append('\n');
    }
  }

  // ==================================================
  // REMOTES
  // ==================================================

  private void showRemoteConfig() {
    showInput(
        "Configure origin",
        "https://github.com/user/repository.git",
        "Add remote",
        url ->
            execute(
                () -> {
                  requireRepository();

                  List<RemoteConfig> remotes = git.remoteList().call();

                  for (RemoteConfig remote : remotes) {
                    if (REMOTE.equals(remote.getName())) {
                      throw new Exception("origin already exists");
                    }
                  }

                  git.remoteAdd().setName(REMOTE).setUri(new URIish(url.trim())).call();

                  return "origin configured:\n" + url;
                }));
  }

  private void showRemotes() {
    execute(
        () -> {
          requireRepository();

          List<RemoteConfig> remotes = git.remoteList().call();

          StringBuilder output = new StringBuilder();

          for (RemoteConfig remote : remotes) {
            output.append(remote.getName()).append(" -> ");

            for (URIish uri : remote.getURIs()) {
              output.append(uri).append(' ');
            }

            output.append('\n');
          }

          return output.length() == 0 ? "No remotes configured" : output.toString();
        });
  }

  private void fetch() {
    execute(
        () -> {
          requireRepository();

          git.fetch().setRemote(REMOTE).setCredentialsProvider(credentials()).call();

          return "Fetch completed";
        });
  }

  private void pull() {
    execute(
        () -> {
          requireRepository();

          String branch = repo().getBranch();

          PullResult result = git.pull().setRemote(REMOTE).setRemoteBranchName(branch).setCredentialsProvider(credentials()).call();

          return "Pull completed:\n" + REMOTE + "/" + branch + "\n\n" + result.getMergeResult();
        });
  }

  private void push() {
    execute(
        () -> {
          requireRepository();

          String branch = repo().getBranch();

          Iterable<PushResult> results = git.push().setRemote(REMOTE).setRefSpecs(new RefSpec("refs/heads/" + branch + ":refs/heads/" + branch)).setCredentialsProvider(credentials()).call();

          StringBuilder output = new StringBuilder("Push completed:\n").append(branch).append('\n');

          for (PushResult result : results) {
            output.append(result.getMessages());
          }

          return output.toString();
        });
  }

  // ==================================================
  // GITHUB
  // ==================================================

  private String githubGetUser(String token) throws Exception {

    HttpURLConnection connection = null;

    try {
      URL url = new URL(GITHUB_API + "/user");

      connection = (HttpURLConnection) url.openConnection();

      connection.setRequestMethod("GET");
      connection.setConnectTimeout(15000);
      connection.setReadTimeout(15000);

      connection.setRequestProperty("Authorization", "Bearer " + token);

      connection.setRequestProperty("Accept", "application/vnd.github+json");

      connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");

      int responseCode = connection.getResponseCode();

      InputStream stream = responseCode >= 200 && responseCode < 300 ? connection.getInputStream() : connection.getErrorStream();

      StringBuilder body = new StringBuilder();

      if (stream != null) {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));

        try {
          String line;

          while ((line = reader.readLine()) != null) {
            body.append(line);
          }
        } finally {
          reader.close();
        }
      }

      if (responseCode < 200 || responseCode >= 300) {
        throw new Exception("GitHub HTTP " + responseCode + ":\n" + body);
      }

      return body.toString();

    } finally {
      if (connection != null) {
        connection.disconnect();
      }
    }
  }

  private void showPatPanel() {
    showInput(
        "GitHub authentication",
        "github_pat_...",
        "Validate and connect",
        token -> {
          execute(
              () -> {
                String user = githubGetUser(token);

                githubToken = token;

                return "GitHub authentication successful:\n" + user;
              });
        },
        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
  }

  private void validatePat() {
    if (githubToken == null) {
      showMessage("Configure a PAT first");
      return;
    }

    execute(
        () -> {
          String user = githubGetUser(githubToken);

          return "PAT is valid:\n" + user;
        });
  }

  private void removePat() {
    githubToken = null;
    showMessage("PAT removed from panel memory");
  }

  // ==================================================
  // POPUP API
  // ==================================================

  private void showInput(String title, String hint, String action, InputCallback callback) {
    showPopup(new GitInputPopup(title, hint, action, callback, InputType.TYPE_CLASS_TEXT));
  }

  private void showInput(String title, String hint, String action, InputCallback callback, int inputType) {
    showPopup(new GitInputPopup(title, hint, action, callback, inputType));
  }

  private void confirm(String title, String message, Runnable action) {
    showPopup(new GitConfirmPopup(title, message, action));
  }

  private void showMessage(String message) {
    postUI(() -> showPopup(new GitMessagePopup("Git result", message)));
  }

  // ==================================================
  // ASYNC EXECUTION
  // ==================================================

  private void execute(Task task) {
    execute(task, null);
  }

  private void execute(Task task, ResultCallback callback) {
    setStatus("Working...", false);

    ExecutorService currentExecutor = executor;

    if (currentExecutor == null || currentExecutor.isShutdown()) {
      setStatus("Panel is not active", true);
      return;
    }

    try {
      currentExecutor.execute(
          () -> {
            try {
              String result = task.run();

              if (callback != null) {
                postUI(() -> callback.onComplete(result));
              }

              showMessage(result);
              refreshUI();

            } catch (Exception e) {
              showMessage("Git error:\n" + error(e));

              setStatus("Operation failed", true);

              if (callback != null) {
                postUI(() -> callback.onComplete(null));
              }
            }
          });

    } catch (RejectedExecutionException e) {
      setStatus("Executor is not available", true);
    }
  }

  // ==================================================
  // UI UPDATE
  // ==================================================

  private void refreshUI() {
    postUI(
        () -> {
          if (branchText == null || repositoryText == null) {
            return;
          }

          if (git == null) {
            branchText.setText("Branch: -");
            return;
          }

          try {
            branchText.setText("Branch: " + repo().getBranch());

            repositoryText.setText("Repository: " + repositoryDirectory.getAbsolutePath());

          } catch (Exception e) {
            if (statusText != null) {
              statusText.setText(error(e));
            }
          }
        });
  }

  private void setStatus(String message, boolean error) {
    postUI(
        () -> {
          if (statusText == null) {
            return;
          }

          statusText.setText(message);

          statusText.setTextColor(error ? Color.RED : Color.GREEN);
        });
  }

  private void postUI(Runnable action) {
    LinearLayout target = root;

    if (!attached || target == null) {
      return;
    }

    target.post(
        () -> {
          if (attached && root == target) {
            action.run();
          }
        });
  }

  // ==================================================
  // UI HELPERS
  // ==================================================

  private LinearLayout vertical(Context context) {
    LinearLayout layout = new LinearLayout(context);
    layout.setOrientation(LinearLayout.VERTICAL);
    return layout;
  }

  private TextView text(String value, int size, int color) {
    TextView view = new TextView(context);

    view.setText(value);
    view.setTextSize(size);
    view.setTextColor(color);

    return view;
  }

  private Button button(String value) {
    Button button = new Button(context);

    button.setText(value);
    button.setAllCaps(false);

    return button;
  }

  private void addSection(LinearLayout layout, String title) {
    TextView label = text(title, 15, Color.rgb(120, 180, 255));

    label.setTypeface(null, Typeface.BOLD);

    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);

    params.topMargin = dp(8);
    params.bottomMargin = dp(4);

    layout.addView(label, params);
  }

  private void addAction(LinearLayout layout, String title, View.OnClickListener listener) {
    Button action = button(title);
    action.setOnClickListener(listener);

    layout.addView(action, new LinearLayout.LayoutParams(-1, -2));
  }

  private void addDivider(LinearLayout layout) {
    View divider = new View(context);
    divider.setBackgroundColor(Color.DKGRAY);

    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(1));

    params.topMargin = dp(8);
    params.bottomMargin = dp(8);

    layout.addView(divider, params);
  }

  private int dp(float value) {
    return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
  }

  private String error(Exception e) {
    String message = e.getMessage();

    return message == null ? e.getClass().getSimpleName() : message;
  }

  // ==================================================
  // FRAGMENTS
  // ==================================================

  private abstract class GitFragment extends FragmentItem {

    protected LinearLayout createContent(Context context) {
      LinearLayout layout = new LinearLayout(context);
      layout.setOrientation(LinearLayout.VERTICAL);
      layout.setPadding(dp(12), dp(8), dp(12), dp(12));
      return layout;
    }

    protected View createScroll(LinearLayout content) {
      ScrollView scroll = new ScrollView(getContext());
      scroll.addView(content);
      return scroll;
    }

    protected void section(LinearLayout layout, String title) {
      addSection(layout, title);
    }

    protected void action(LinearLayout layout, String title, View.OnClickListener listener) {
      addAction(layout, title, listener);
    }

    protected void divider(LinearLayout layout) {
      addDivider(layout);
    }
  }

  // --------------------------------------------------
  // Repository
  // --------------------------------------------------

  private class RepositoryFragment extends GitFragment {

    @Override
    public String getId() {
      return "repository";
    }

    @Override
    public String getTitle() {
      return "Repository";
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createContent(context);

      repositoryText = text("", 12, Color.LTGRAY);
      statusText = text("Initializing...", 13, Color.YELLOW);
      branchText = text("Branch: -", 14, Color.WHITE);

      layout.addView(repositoryText);
      layout.addView(statusText);
      layout.addView(branchText);

      divider(layout);
      section(layout, "Repository");

      action(layout, "Initialize repository", v -> initializeGit());

      action(layout, "Refresh", v -> refresh());
      action(layout, "Status", v -> showStatus());
      action(layout, "Diff", v -> showDiff());

      repositoryText.setText("Repository: " + repositoryDirectory.getAbsolutePath());

      return createScroll(layout);
    }

    @Override
    public void updateUI() {
      refreshUI();
    }
  }

  // --------------------------------------------------
  // Branches
  // --------------------------------------------------

  private class BranchesFragment extends GitFragment {

    @Override
    public String getId() {
      return "branches";
    }

    @Override
    public String getTitle() {
      return "Branches";
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createContent(context);

      section(layout, "Branches");

      action(layout, "List branches", v -> showBranches());

      action(layout, "Create branch", v -> showCreateBranch());

      action(layout, "Checkout branch", v -> showCheckoutBranch());

      action(layout, "Delete branch", v -> showDeleteBranch());

      action(layout, "Publish new branch", v -> showPublishBranch());

      return createScroll(layout);
    }
  }

  // --------------------------------------------------
  // Commit
  // --------------------------------------------------

  private class CommitFragment extends GitFragment {

    @Override
    public String getId() {
      return "commit";
    }

    @Override
    public String getTitle() {
      return "Commit";
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createContent(context);

      section(layout, "Commit");

      action(layout, "Stage all files", v -> stageAll());

      action(layout, "Create commit", v -> showCommit());

      action(layout, "History", v -> showHistory());

      return createScroll(layout);
    }
  }

  // --------------------------------------------------
  // Tags
  // --------------------------------------------------

  private class TagsFragment extends GitFragment {

    @Override
    public String getId() {
      return "tags";
    }

    @Override
    public String getTitle() {
      return "Tags";
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createContent(context);

      section(layout, "Tags");

      action(layout, "List tags", v -> showTags());

      action(layout, "Create tag", v -> showCreateTag());

      action(layout, "Delete tag", v -> showDeleteTag());

      return createScroll(layout);
    }
  }

  // --------------------------------------------------
  // Remote
  // --------------------------------------------------

  private class RemoteFragment extends GitFragment {

    @Override
    public String getId() {
      return "remote";
    }

    @Override
    public String getTitle() {
      return "Remote";
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createContent(context);

      section(layout, "Remote");

      action(layout, "Configure origin", v -> showRemoteConfig());

      action(layout, "List remotes", v -> showRemotes());

      action(layout, "Fetch", v -> fetch());
      action(layout, "Pull", v -> pull());
      action(layout, "Push current branch", v -> push());

      return createScroll(layout);
    }
  }

  // --------------------------------------------------
  // GitHub
  // --------------------------------------------------

  private class GitHubFragment extends GitFragment {

    @Override
    public String getId() {
      return "github";
    }

    @Override
    public String getTitle() {
      return "GitHub";
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createContent(context);

      section(layout, "GitHub");

      action(layout, "Configure PAT", v -> showPatPanel());

      action(layout, "Validate PAT", v -> validatePat());

      action(layout, "Remove PAT", v -> removePat());

      return createScroll(layout);
    }
  }

  // ==================================================
  // POPUPS
  // ==================================================

  private abstract class GitPopup extends FragmentPopupItem {

    protected final String popupId;
    protected final String popupTitle;

    GitPopup(String id, String title) {
      popupId = id;
      popupTitle = title;
    }

    @Override
    public String getId() {
      return popupId;
    }

    @Override
    public String getTitle() {
      return popupTitle;
    }

    protected LinearLayout createPopupContent(Context context) {
      LinearLayout layout = vertical(context);
      layout.setPadding(dp(14), dp(12), dp(14), dp(14));
      return layout;
    }

    protected void addPopupButton(LinearLayout layout, String title, View.OnClickListener listener) {
      Button button = button(title);
      button.setOnClickListener(listener);

      layout.addView(button, new LinearLayout.LayoutParams(-1, -2));
    }
  }

  // --------------------------------------------------
  // Input popup
  // --------------------------------------------------

  private class GitInputPopup extends GitPopup {

    private final String hint;
    private final String action;
    private final InputCallback callback;
    private final int inputType;

    private EditText input;

    GitInputPopup(String title, String hint, String action, InputCallback callback, int inputType) {
      super("git_input_" + id(),  title);

      this.hint = hint;
      this.action = action;
      this.callback = callback;
      this.inputType = inputType;
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createPopupContent(context);

      input = new EditText(context);
      input.setSingleLine(true);
      input.setHint(hint);
      input.setInputType(inputType);

      layout.addView(input, new LinearLayout.LayoutParams(-1, -2));

      addPopupButton(
          layout,
          action,
          v -> {
            String value = input.getText().toString().trim();

            if (value.isEmpty()) {
              showMessage("A value is required");
              return;
            }

            dismiss();

            callback.onSubmit(value);
          });

      addPopupButton(layout, "Cancel", v -> dismiss());

      return layout;
    }
  }

  // --------------------------------------------------
  // Confirm popup
  // --------------------------------------------------

  private class GitConfirmPopup extends GitPopup {

    private final String message;
    private final Runnable callback;

    GitConfirmPopup(String title, String message, Runnable callback) {
      super("git_confirm_" + id(),  title);

      this.message = message;
      this.callback = callback;
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createPopupContent(context);

      TextView text = text(message, 14, Color.WHITE);

      layout.addView(text);

      addPopupButton(
          layout,
          "Continue",
          v -> {
            dismiss();
            callback.run();
          });

      addPopupButton(layout, "Cancel", v -> dismiss());

      return layout;
    }
  }

  // --------------------------------------------------
  // Message popup
  // --------------------------------------------------

  private class GitMessagePopup extends GitPopup {

    private final String message;

    GitMessagePopup(String title, String message) {
      super("git_message_" + id(), title);

      this.message = message;
    }

    @Override
    public View onCreateView(Context context) {
      LinearLayout layout = createPopupContent(context);

      ScrollView scroll = new ScrollView(context);

      TextView output = text(message, 13, Color.WHITE);

      output.setTextIsSelectable(true);

      scroll.addView(output);

      layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

      addPopupButton(layout, "Close", v -> dismiss());

      return layout;
    }
  }

  // ==================================================
  // CALLBACKS
  // ==================================================

  private String id() {
    return UUID.randomUUID().toString();
  } 

  private interface Task {
    String run() throws Exception;
  }

  private interface InputCallback {
    void onSubmit(String value);
  }

  private interface ResultCallback {
    void onComplete(String result);
  }
}
