# git-commit-id-maven-plugin reports the main checkout's branch and commit in a linked worktree

Built in a linked worktree (`git worktree add`), the plugin reports the branch and commit of the repository's main
checkout instead of the worktree's, with native git and with JGit alike. The build does not fail, so whatever is
stamped from `git.branch` or `git.commit.id.abbrev` (a `git.properties` file, an image tag) silently names the wrong
commit.

The worktree's `.git` is a file, `gitdir: <main>/.git/worktrees/<name>`. `GitDirLocator.processGitDirFile` in
git-commit-id-plugin-core reads it and passes the path to `resolveWorktree`, which maps any `<x>/.git/worktrees/<name>`
to `<x>/.git`, the directory every worktree shares. `lookupGitDirectory` then returns that directory to JGit, or its
parent, the main checkout, to native git. Both read the main checkout's `HEAD`.

## Run

Needs Java 11+, Maven and git on the `PATH`.

```
mvn test
```

`WorktreeTest` creates a repository whose main checkout `a` is on `main`, and a linked worktree `b` on branch `b`, one
commit ahead. It then runs the plugin's `revision` goal on a pom project inside `b`, and reads `git.branch` and
`git.commit.id.abbrev` from the `git.properties` it writes:

- `nativeGitReportsTheWorktreesBranchAndCommit` runs it with `useNativeGit` set to `true`.
- `jgitReportsTheWorktreesBranchAndCommit` runs it with `useNativeGit` set to `false`.

To try another build of the plugin or its core, pass `-Dgit-commit-id-maven-plugin.version=<version>` or
`-Dgit-commit-id-plugin-core.version=<version>`.

## Expected

- `nativeGitReportsTheWorktreesBranchAndCommit`: `b` and the worktree's commit.
- `jgitReportsTheWorktreesBranchAndCommit`: `b` and the worktree's commit.

## Actual

Both tests fail, reporting `main` and the main checkout's commit:

```
[ERROR] Tests run: 2, Failures: 2, Errors: 0, Skipped: 0, Time elapsed: 2.391 s <<< FAILURE! -- in repro.WorktreeTest
[ERROR]   WorktreeTest.jgitReportsTheWorktreesBranchAndCommit:49->assertReportsWorktreeHead:54 branch and commit of worktree /tmp/junit-4552247481462470292/b (main checkout is at main 965ac27) ==> expected: <b 31eb829> but was: <main 965ac27>
[ERROR]   WorktreeTest.nativeGitReportsTheWorktreesBranchAndCommit:44->assertReportsWorktreeHead:54 branch and commit of worktree /tmp/junit-4552247481462470292/b (main checkout is at main 965ac27) ==> expected: <b 31eb829> but was: <main 965ac27>
[ERROR] Tests run: 2, Failures: 2, Errors: 0, Skipped: 0
```

With git-commit-id-plugin-core built from
[git-commit-id-plugin-core#302](https://github.com/git-commit-id/git-commit-id-plugin-core/pull/302)
(`-Dgit-commit-id-plugin-core.version=<that build>`), `nativeGitReportsTheWorktreesBranchAndCommit` passes and
`jgitReportsTheWorktreesBranchAndCommit` still fails.

## Versions

- git-commit-id-maven-plugin 10.0.1, with git-commit-id-plugin-core 6.2.1. `GitDirLocator` is unchanged on core's
  `master`.
- Maven 3.9.8, git 2.56.1, Java 27.
