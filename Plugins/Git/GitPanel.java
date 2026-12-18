
import android.view.*;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.content.Context;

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
public class GitPanel extends ViewPanel {

    private static final String REMOTE = "origin";
    private static final String GITHUB_API = "https://api.github.com";

    private Context context;

    private LinearLayout root;
    private LinearLayout mainContent;

    private FrameLayout frameLayout;
    private FrameLayout overlay;

    private LinearLayout panelCard;
    private LinearLayout panelBody;

    private TextView statusText;
    private TextView branchText;
    private TextView repositoryText;

    private Git git;

    private String githubToken;
    private File repositoryDirectory;

    private ExecutorService executor;

    private volatile boolean attached;

    // --------------------------------------------------
    // Lifecycle
    // --------------------------------------------------

    public GitPanel() {}

    public View onAttach() {
        super.setTitle("Git Panel");

        context = new AView().getContext();
        attached = true;

        executor = Executors.newSingleThreadExecutor();

        repositoryDirectory =
            new File(Directories.getProjectFolder(), "Files");

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(25, 25, 25));

        createHeader();
        createFrameLayout();
        createMainContent();
        createFloatingPanel();

        initializeRepository();

        return root;
    }

    public void updateUI() {
        refreshUI();
    }

    public void updateUIVisible() {
        refreshUI();
    }

    public void minimizedUpdate() {}

    public void lpTaskUpdate() {}

    public void onBindView() {
        attached = true;

        if (executor == null || executor.isShutdown()) {
            executor = Executors.newSingleThreadExecutor();
        }
    }

    public void onUnbindView() {
        hidePanel();
    }

    public void onDetach() {
        attached = false;

        hidePanel();

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        closeRepository();

        githubToken = null;

        root = null;
        mainContent = null;
        frameLayout = null;
        overlay = null;
        panelCard = null;
        panelBody = null;
    }

    private void closeRepository() {
        if (git != null) {
            try {
                git.close();
            } catch (Exception ignored) {}

            git = null;
        }
    }

    // --------------------------------------------------
    // Authentication
    // --------------------------------------------------

    private UsernamePasswordCredentialsProvider credentials() {
        if (githubToken == null || githubToken.isEmpty()) {
            return null;
        }

        return new UsernamePasswordCredentialsProvider(
            "x-access-token",
            githubToken
        );
    }

    // --------------------------------------------------
    // Main layout
    // --------------------------------------------------

    private void createHeader() {
        LinearLayout header = new LinearLayout(context);

        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12), dp(8), dp(12), dp(8));
        header.setBackgroundColor(Color.rgb(35, 35, 35));

        TextView title = text("Git Panel", 18, Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);

        header.addView(
            title,
            new LinearLayout.LayoutParams(0, -2, 1)
        );

        root.addView(
            header,
            new LinearLayout.LayoutParams(-1, -2)
        );
    }

    private void createFrameLayout() {
        frameLayout = new FrameLayout(context);

        root.addView(
            frameLayout,
            new LinearLayout.LayoutParams(-1, 0, 1)
        );

        mainContent = new LinearLayout(context);
        mainContent.setOrientation(LinearLayout.VERTICAL);
        mainContent.setPadding(
            dp(12), dp(8), dp(12), dp(12)
        );

        ScrollView mainScroll = new ScrollView(context);
        mainScroll.addView(mainContent);

        frameLayout.addView(
            mainScroll,
            new FrameLayout.LayoutParams(-1, -1)
        );
    }

    private void createMainContent() {
        repositoryText = text("", 12, Color.LTGRAY);
        statusText = text("Initializing...", 13, Color.YELLOW);
        branchText = text("Branch: -", 14, Color.WHITE);

        mainContent.addView(repositoryText);
        mainContent.addView(statusText);
        mainContent.addView(branchText);

        addDivider();

        addSection("Repository");

        addButton("Initialize repository", v -> initializeGit());
        addButton("Refresh", v -> refresh());
        addButton("Status", v -> showStatus());
        addButton("Diff", v -> showDiff());

        addDivider();

        addSection("Branches");

        addButton("List branches", v -> showBranches());
        addButton("Create branch", v -> showCreateBranch());
        addButton("Checkout branch", v -> showCheckoutBranch());
        addButton("Delete branch", v -> showDeleteBranch());
        addButton("Publish new branch", v -> showPublishBranch());

        addDivider();

        addSection("Commit");

        addButton("Stage all files", v -> stageAll());
        addButton("Create commit", v -> showCommit());
        addButton("History", v -> showHistory());

        addDivider();

        addSection("Tags");

        addButton("List tags", v -> showTags());
        addButton("Create tag", v -> showCreateTag());
        addButton("Delete tag", v -> showDeleteTag());

        addDivider();

        addSection("Remote");

        addButton("Configure origin", v -> showRemoteConfig());
        addButton("List remotes", v -> showRemotes());
        addButton("Fetch", v -> fetch());
        addButton("Pull", v -> pull());
        addButton("Push current branch", v -> push());

        addDivider();

        addSection("GitHub");

        addButton("Configure PAT", v -> showPatPanel());
        addButton("Validate PAT", v -> validatePat());
        addButton("Remove PAT", v -> removePat());

        repositoryText.setText(
            "Repository: " + repositoryDirectory.getAbsolutePath()
        );
    }

    // --------------------------------------------------
    // Floating panel
    // --------------------------------------------------

    private void createFloatingPanel() {
        overlay = new FrameLayout(context);

        overlay.setVisibility(View.GONE);
        overlay.setBackgroundColor(0x99000000);

        overlay.setOnClickListener(v -> hidePanel());

        panelCard = new LinearLayout(context);
        panelCard.setOrientation(LinearLayout.VERTICAL);
        panelCard.setPadding(
            dp(14), dp(12), dp(14), dp(14)
        );

        panelCard.setBackgroundColor(Color.rgb(45, 45, 45));
        panelCard.setElevation(dp(12));
        panelCard.setOnClickListener(v -> {});

        LinearLayout panelHeader = new LinearLayout(context);
        panelHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView panelTitle = text("Git", 17, Color.WHITE);
        panelTitle.setTypeface(null, Typeface.BOLD);
        panelTitle.setTag("panel_title");

        panelHeader.addView(
            panelTitle,
            new LinearLayout.LayoutParams(0, -2, 1)
        );

        Button closeButton = button("×");
        closeButton.setTextSize(22);
        closeButton.setOnClickListener(v -> hidePanel());

        panelHeader.addView(closeButton);
        panelCard.addView(panelHeader);

        panelBody = new LinearLayout(context);
        panelBody.setOrientation(LinearLayout.VERTICAL);

        ScrollView panelScroll = new ScrollView(context);
        panelScroll.addView(panelBody);

        panelCard.addView(
            panelScroll,
            new LinearLayout.LayoutParams(-1, 0, 1)
        );

        FrameLayout.LayoutParams cardParams =
            new FrameLayout.LayoutParams(
                -1,
                (int) (
                    context.getResources()
                        .getDisplayMetrics().heightPixels * 0.75f
                ),
                Gravity.CENTER
            );

        cardParams.setMargins(
            dp(20), dp(20), dp(20), dp(20)
        );

        overlay.addView(panelCard, cardParams);

        frameLayout.addView(
            overlay,
            new FrameLayout.LayoutParams(-1, -1)
        );
    }

    private void showPanel(String title, View content) {
        if (overlay == null || panelCard == null) return;

        TextView titleView =
            (TextView) panelCard.getChildAt(0)
                .findViewWithTag("panel_title");

        if (titleView != null) {
            titleView.setText(title);
        }

        panelBody.removeAllViews();

        if (content.getParent() instanceof ViewGroup) {
            ((ViewGroup) content.getParent())
                .removeView(content);
        }

        panelBody.addView(
            content,
            new LinearLayout.LayoutParams(-1, -2)
        );

        overlay.setVisibility(View.VISIBLE);
        overlay.bringToFront();
    }

    private void hidePanel() {
        if (overlay != null) {
            overlay.setVisibility(View.GONE);
        }
    }

    private LinearLayout panelContent() {
        LinearLayout layout = new LinearLayout(context);

        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(0, dp(8), 0, 0);

        return layout;
    }

    // --------------------------------------------------
    // Repository
    // --------------------------------------------------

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
                execute(() -> {
                    if (!repositoryDirectory.exists()
                        && !repositoryDirectory.mkdirs()) {
                        throw new IOException(
                            "Could not create Files directory"
                        );
                    }

                    if (new File(repositoryDirectory, ".git").exists()) {
                        throw new Exception(
                            "Repository already initialized"
                        );
                    }

                    closeRepository();

                    git = Git.init()
                        .setDirectory(repositoryDirectory)
                        .call();

                    return "Repository initialized successfully";
                })
        );
    }

    private void requireRepository() {
        if (git == null) {
            throw new IllegalStateException(
                "Repository is not initialized"
            );
        }
    }

    private Repository repo() {
        requireRepository();
        return git.getRepository();
    }

    // --------------------------------------------------
    // Branches
    // --------------------------------------------------

    private void showBranches() {
        execute(() -> {
            requireRepository();

            List<Ref> branches =
                git.branchList()
                    .setListMode(ListBranchCommand.ListMode.ALL)
                    .call();

            String current = repo().getBranch();

            StringBuilder output = new StringBuilder();

            output.append("Current branch: ")
                .append(current)
                .append("\n\n");

            for (Ref branch : branches) {
                String name =
                    Repository.shortenRefName(branch.getName());

                boolean isCurrent =
                    branch.getName().equals(
                        Constants.R_HEADS + current
                    );

                output.append(isCurrent ? "* " : "  ")
                    .append(name)
                    .append('\n');
            }

            return output.toString();
        });
    }

    private void showCreateBranch() {
        showInputPanel(
            "Create branch",
            "Branch name",
            "Create",
            name ->
                execute(() -> {
                    requireRepository();

                    git.branchCreate()
                        .setName(name)
                        .call();

                    return "Branch created: " + name;
                })
        );
    }

    private void showCheckoutBranch() {
        showInputPanel(
            "Checkout branch",
            "Branch name",
            "Checkout",
            name ->
                execute(() -> {
                    requireRepository();

                    git.checkout()
                        .setName(name)
                        .call();

                    return "Checked out: " + name;
                })
        );
    }

    private void showDeleteBranch() {
        showInputPanel(
            "Delete branch",
            "Branch name",
            "Delete",
            name ->
                confirm(
                    "Confirm deletion",
                    "Delete branch " + name + "?",
                    () ->
                        execute(() -> {
                            requireRepository();

                            git.branchDelete()
                                .setBranchNames(name)
                                .setForce(false)
                                .call();

                            return "Branch deleted: " + name;
                        })
                )
        );
    }

    private void showPublishBranch() {
        showInputPanel(
            "Publish new branch",
            "feature/my-branch",
            "Publish",
            name ->
                execute(() -> {
                    requireRepository();

                    String branchName = name.trim();

                    git.branchCreate()
                        .setName(branchName)
                        .call();

                    git.checkout()
                        .setName(branchName)
                        .call();

                    git.push()
                        .setRemote(REMOTE)
                        .setRefSpecs(
                            new RefSpec(
                                "refs/heads/" + branchName
                                    + ":refs/heads/" + branchName
                            )
                        )
                        .setCredentialsProvider(credentials())
                        .call();

                    return "Branch published:\n" + branchName;
                })
        );
    }

    // --------------------------------------------------
    // Tags
    // --------------------------------------------------

    private void showTags() {
        execute(() -> {
            requireRepository();

            List<Ref> tags = git.tagList().call();

            if (tags.isEmpty()) {
                return "No tags found";
            }

            StringBuilder output =
                new StringBuilder("Tags:\n\n");

            for (Ref tag : tags) {
                output.append("* ")
                    .append(Repository.shortenRefName(tag.getName()))
                    .append('\n');
            }

            return output.toString();
        });
    }

    private void showCreateTag() {
        showInputPanel(
            "Create tag",
            "v1.0.0",
            "Create",
            name ->
                execute(() -> {
                    requireRepository();

                    git.tag()
                        .setName(name)
                        .call();

                    return "Tag created: " + name;
                })
        );
    }

    private void showDeleteTag() {
        showInputPanel(
            "Delete tag",
            "Tag name",
            "Delete",
            name ->
                confirm(
                    "Delete tag",
                    "Delete tag " + name + "?",
                    () ->
                        execute(() -> {
                            requireRepository();

                            git.tagDelete()
                                .setTags(name)
                                .call();

                            return "Tag deleted: " + name;
                        })
                )
        );
    }

    // --------------------------------------------------
    // Commits
    // --------------------------------------------------

    private void stageAll() {
        execute(() -> {
            requireRepository();

            git.add()
                .addFilepattern(".")
                .call();

            return "All files staged";
        });
    }

    private void showCommit() {
        showInputPanel(
            "Create commit",
            "Commit message",
            "Commit",
            message ->
                execute(() -> {
                    requireRepository();

                    if (message.trim().isEmpty()) {
                        throw new Exception(
                            "Commit message is required"
                        );
                    }

                    Repository repository = repo();

                    String name = repository.getConfig()
                        .getString("user", null, "name");

                    String email = repository.getConfig()
                        .getString("user", null, "email");

                    if (name == null || name.trim().isEmpty()) {
                        name = "Android User";
                    }

                    if (email == null || email.trim().isEmpty()) {
                        email = "android@localhost";
                    }

                    PersonIdent author =
                        new PersonIdent(name, email);

                    RevCommit commit = git.commit()
                        .setMessage(message.trim())
                        .setAuthor(author)
                        .setCommitter(author)
                        .call();

                    return "Commit created:\n"
                        + commit.getId().getName();
                })
        );
    }

    private void showHistory() {
        execute(() -> {
            requireRepository();

            Iterable<RevCommit> commits = git.log().call();

            StringBuilder output =
                new StringBuilder("Commit history:\n\n");

            int count = 0;

            for (RevCommit commit : commits) {
                output.append(
                    commit.getId().abbreviate(8).name()
                )
                .append('\n')
                .append(commit.getShortMessage())
                .append('\n')
                .append(commit.getAuthorIdent().getName())
                .append(" - ")
                .append(commit.getAuthorIdent().getWhen())
                .append("\n\n");

                count++;
            }

            return count == 0
                ? "No commits found"
                : output.toString();
        });
    }

    // --------------------------------------------------
    // Working tree
    // --------------------------------------------------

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

    private void appendStatus(
        StringBuilder output,
        String label,
        Set<String> files
    ) {
        if (files == null || files.isEmpty()) return;

        output.append(label).append(":\n");

        for (String file : files) {
            output.append("  ")
                .append(file)
                .append('\n');
        }

        output.append('\n');
    }

    private void refresh() {
        execute(() -> {
            requireRepository();

            Status status = git.status().call();

            return "Branch: " + repo().getBranch()
                + "\n\n"
                + statusOutput(status);
        });
    }

    private void showStatus() {
        execute(() -> {
            requireRepository();

            return statusOutput(git.status().call());
        });
    }

    private void showDiff() {
        execute(() -> {
            requireRepository();

            List<DiffEntry> differences =
                git.diff().call();

            List<DiffEntry> staged =
                git.diff().setCached(true).call();

            StringBuilder output = new StringBuilder();

            output.append("UNSTAGED:\n\n");
            appendDiffEntries(output, differences);

            output.append("\nSTAGED:\n\n");
            appendDiffEntries(output, staged);

            return output.toString();
        });
    }

    private void appendDiffEntries(
        StringBuilder output,
        List<DiffEntry> entries
    ) {
        if (entries.isEmpty()) {
            output.append("No changes\n");
            return;
        }

        for (DiffEntry entry : entries) {
            output.append(entry.getChangeType())
                .append("  ")
                .append(entry.getOldPath())
                .append(" -> ")
                .append(entry.getNewPath())
                .append('\n');
        }
    }

    // --------------------------------------------------
    // Remotes
    // --------------------------------------------------

    private void showRemoteConfig() {
        showInputPanel(
            "Configure origin",
            "https://github.com/user/repository.git",
            "Add remote",
            url ->
                execute(() -> {
                    requireRepository();

                    List<RemoteConfig> remotes =
                        git.remoteList().call();

                    for (RemoteConfig remote : remotes) {
                        if (REMOTE.equals(remote.getName())) {
                            throw new Exception(
                                "origin already exists"
                            );
                        }
                    }

                    git.remoteAdd()
                        .setName(REMOTE)
                        .setUri(new URIish(url.trim()))
                        .call();

                    return "origin configured:\n" + url;
                })
        );
    }

    private void showRemotes() {
        execute(() -> {
            requireRepository();

            List<RemoteConfig> remotes =
                git.remoteList().call();

            StringBuilder output = new StringBuilder();

            for (RemoteConfig remote : remotes) {
                output.append(remote.getName())
                    .append(" -> ");

                for (URIish uri : remote.getURIs()) {
                    output.append(uri.toString()).append(' ');
                }

                output.append('\n');
            }

            return output.length() == 0
                ? "No remotes configured"
                : output.toString();
        });
    }

    private void fetch() {
        execute(() -> {
            requireRepository();

            git.fetch()
                .setRemote(REMOTE)
                .setCredentialsProvider(credentials())
                .call();

            return "Fetch completed";
        });
    }

    private void pull() {
        execute(() -> {
            requireRepository();

            String branch = repo().getBranch();

            PullResult result = git.pull()
                .setRemote(REMOTE)
                .setRemoteBranchName(branch)
                .setCredentialsProvider(credentials())
                .call();

            return "Pull completed:\n"
                + REMOTE + "/" + branch
                + "\n\n"
                + result.getMergeResult();
        });
    }

    private void push() {
        execute(() -> {
            requireRepository();

            String branch = repo().getBranch();

            Iterable<PushResult> results = git.push()
                .setRemote(REMOTE)
                .setRefSpecs(
                    new RefSpec(
                        "refs/heads/" + branch
                            + ":refs/heads/" + branch
                    )
                )
                .setCredentialsProvider(credentials())
                .call();

            StringBuilder output =
                new StringBuilder("Push completed:\n")
                    .append(branch)
                    .append('\n');

            for (PushResult result : results) {
                output.append(result.getMessages());
            }

            return output.toString();
        });
    }

    // --------------------------------------------------
    // GitHub PAT
    // --------------------------------------------------

    private String githubGetUser(String token)
        throws Exception {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(GITHUB_API + "/user");

            connection =
                (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            connection.setRequestProperty(
                "Authorization",
                "Bearer " + token
            );

            connection.setRequestProperty(
                "Accept",
                "application/vnd.github+json"
            );

            connection.setRequestProperty(
                "X-GitHub-Api-Version",
                "2022-11-28"
            );

            int responseCode =
                connection.getResponseCode();

            InputStream stream =
                responseCode >= 200 && responseCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            StringBuilder body = new StringBuilder();

            if (stream != null) {
                BufferedReader reader =
                    new BufferedReader(
                        new InputStreamReader(stream, "UTF-8")
                    );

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
                throw new Exception(
                    "GitHub HTTP " + responseCode + ":\n" + body
                );
            }

            return body.toString();

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void showPatPanel() {
        LinearLayout layout = panelContent();

        layout.addView(
            text(
                "GitHub Personal Access Token",
                14,
                Color.WHITE
            )
        );

        EditText tokenInput = new EditText(context);

        tokenInput.setSingleLine(true);
        tokenInput.setHint("github_pat_...");
        tokenInput.setInputType(
            InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        layout.addView(tokenInput);

        Button connect = button("Validate and connect");

        connect.setOnClickListener(v -> {
            String token =
                tokenInput.getText().toString().trim();

            if (token.isEmpty()) {
                showMessage("Enter a PAT first");
                return;
            }

            connect.setEnabled(false);

            execute(
                () -> {
                    String user = githubGetUser(token);

                    githubToken = token;

                    return "GitHub authentication successful:\n"
                        + user;
                },
                result -> connect.setEnabled(true)
            );
        });

        layout.addView(connect);

        showPanel("GitHub authentication", layout);
    }

    private void validatePat() {
        if (githubToken == null) {
            showMessage("Configure a PAT first");
            return;
        }

        execute(() -> {
            String user = githubGetUser(githubToken);

            return "PAT is valid:\n" + user;
        });
    }

    private void removePat() {
        githubToken = null;

        showMessage("PAT removed from panel memory");
    }

    // --------------------------------------------------
    // Generic panel forms
    // --------------------------------------------------

    private void showInputPanel(
        String title,
        String hint,
        String action,
        InputCallback callback
    ) {
        LinearLayout layout = panelContent();

        EditText input = new EditText(context);

        input.setSingleLine(true);
        input.setHint(hint);

        layout.addView(input);

        Button submit = button(action);

        submit.setOnClickListener(v -> {
            String value =
                input.getText().toString().trim();

            if (value.isEmpty()) {
                showMessage("A value is required");
                return;
            }

            hidePanel();

            callback.onSubmit(value);
        });

        layout.addView(submit);

        showPanel(title, layout);
    }

    private void confirm(
        String title,
        String message,
        Runnable action
    ) {
        LinearLayout layout = panelContent();

        layout.addView(text(message, 14, Color.WHITE));

        Button confirm = button("Continue");

        confirm.setOnClickListener(v -> {
            hidePanel();
            action.run();
        });

        layout.addView(confirm);

        Button cancel = button("Cancel");
        cancel.setOnClickListener(v -> hidePanel());

        layout.addView(cancel);

        showPanel(title, layout);
    }

    // --------------------------------------------------
    // Async execution
    // --------------------------------------------------

    private void execute(Task task) {
        execute(task, null);
    }

    private void execute(
        Task task,
        ResultCallback callback
    ) {
        setStatus("Working...", false);

        ExecutorService currentExecutor = executor;

        if (currentExecutor == null
            || currentExecutor.isShutdown()) {
            setStatus("Panel is not active", true);
            return;
        }

        try {
            currentExecutor.execute(() -> {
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

    private void showMessage(String message) {
        postUI(() -> {
            LinearLayout layout = panelContent();

            TextView output = text(message, 13, Color.WHITE);
            layout.addView(output);

            Button close = button("Close");
            close.setOnClickListener(v -> hidePanel());

            layout.addView(close);

            showPanel("Git result", layout);
        });
    }

    private void refreshUI() {
        postUI(() -> {
            if (git == null) {
                branchText.setText("Branch: -");
                return;
            }

            try {
                branchText.setText("Branch: " + repo().getBranch());

                repositoryText.setText(
                    "Repository: "
                        + repositoryDirectory.getAbsolutePath()
                );

            } catch (Exception e) {
                statusText.setText(error(e));
            }
        });
    }

    private void setStatus(String message, boolean error) {
        postUI(() -> {
            if (statusText == null) return;

            statusText.setText(message);

            statusText.setTextColor(
                error ? Color.RED : Color.GREEN
            );
        });
    }

    private void postUI(Runnable action) {
        if (!attached || root == null) return;

        root.post(() -> {
            if (attached && root != null) {
                action.run();
            }
        });
    }

    private String error(Exception e) {
        String message = e.getMessage();

        return message == null
            ? e.getClass().getSimpleName()
            : message;
    }

    // --------------------------------------------------
    // UI helpers
    // --------------------------------------------------

    private void addSection(String title) {
        TextView label =
            text(title, 15, Color.rgb(120, 180, 255));

        label.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, -2);

        params.topMargin = dp(8);
        params.bottomMargin = dp(4);

        mainContent.addView(label, params);
    }

    private void addButton(
        String title,
        View.OnClickListener listener
    ) {
        Button button = button(title);
        button.setOnClickListener(listener);

        mainContent.addView(
            button,
            new LinearLayout.LayoutParams(-1, -2)
        );
    }

    private void addDivider() {
        View divider = new View(context);
        divider.setBackgroundColor(Color.DKGRAY);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, dp(1));

        params.topMargin = dp(8);
        params.bottomMargin = dp(8);

        mainContent.addView(divider, params);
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

    private int dp(float value) {
        return (int) (
            value * context.getResources()
                .getDisplayMetrics().density + 0.5f
        );
    }

    // --------------------------------------------------
    // Callbacks
    // --------------------------------------------------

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
