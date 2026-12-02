package repro;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Builds a project in a linked worktree and checks the branch and commit the plugin reports.
 *
 * <p>Layout: {@code a} is the main checkout, on {@code main}. {@code b} is a linked worktree of it,
 * on branch {@code b}, one commit ahead of {@code main}.
 */
class WorktreeTest {

  @TempDir static Path dir;

  static Path main;
  static Path worktree;

  @BeforeAll
  static void createRepositoryWithWorktree() throws Exception {
    main = dir.resolve("a");
    worktree = dir.resolve("b");
    Files.createDirectories(main);
    git(main, "init", "-q", "-b", "main");
    commit(main, "first");
    git(main, "worktree", "add", "-q", "-b", "b", worktree.toString());
    commit(worktree, "second");
  }

  @Test
  void nativeGitReportsTheWorktreesBranchAndCommit() throws Exception {
    assertReportsWorktreeHead(true);
  }

  @Test
  void jgitReportsTheWorktreesBranchAndCommit() throws Exception {
    assertReportsWorktreeHead(false);
  }

  private static void assertReportsWorktreeHead(boolean useNativeGit) throws Exception {
    Properties reported = runPlugin(worktree, useNativeGit);
    assertEquals(
        "b " + git(worktree, "rev-parse", "--short=7", "HEAD"),
        reported.getProperty("git.branch") + " " + reported.getProperty("git.commit.id.abbrev"),
        "branch and commit of worktree " + worktree
            + " (main checkout is at main " + git(main, "rev-parse", "--short=7", "HEAD") + ")");
  }

  /** Runs the plugin's revision goal on a pom project in {@code checkout}. */
  private static Properties runPlugin(Path checkout, boolean useNativeGit) throws Exception {
    Path project = Files.createDirectories(checkout.resolve(useNativeGit ? "native" : "jgit"));
    Path propertiesFile = project.resolve("git.properties");
    String pom;
    try (InputStream in = WorktreeTest.class.getResourceAsStream("/project-pom.xml")) {
      pom = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    Files.writeString(
        project.resolve("pom.xml"),
        pom.replace("__USE_NATIVE_GIT__", Boolean.toString(useNativeGit))
            .replace("__PROPERTIES_FILE__", propertiesFile.toString()));
    run(project, "mvn", "-B", "-q", "validate");
    Properties properties = new Properties();
    try (Reader reader = Files.newBufferedReader(propertiesFile)) {
      properties.load(reader);
    }
    return properties;
  }

  private static void commit(Path checkout, String file) throws Exception {
    Files.writeString(checkout.resolve(file), file);
    git(checkout, "add", file);
    git(checkout, "-c", "user.name=a", "-c", "user.email=a@example.com", "commit", "-q", "-m", file);
  }

  private static String git(Path checkout, String... args) throws Exception {
    List<String> command = new ArrayList<>(List.of("git", "-C", checkout.toString()));
    command.addAll(List.of(args));
    return run(checkout, command.toArray(new String[0]));
  }

  private static String run(Path workingDirectory, String... command)
      throws IOException, InterruptedException {
    Process process =
        new ProcessBuilder(command).directory(workingDirectory.toFile()).redirectErrorStream(true).start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
    if (process.waitFor() != 0) {
      throw new IllegalStateException(String.join(" ", command) + " failed:\n" + output);
    }
    return output;
  }
}
