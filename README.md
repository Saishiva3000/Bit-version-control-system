# Bit

A version control system written from scratch in Java, using only the standard library. Bit implements Git's core storage model: content-addressed objects, a binary staging index and a commit history. It writes them in Git's own on-disk format, so the real `git` command can read and verify a Bit repository.

## Features

- **`init`** creates a repository in a `.bit` directory.
- **`add`** stages files and whole directories.
- **`commit`** saves the staged files as a snapshot linked to its parent commit.
- **Git-compatible storage** for blobs, trees, commits and the version 2 index.
- **Safe updates** using lock files and atomic renames.
- **Corruption detection** using a SHA-1 checksum over the index.

## Getting started

You need JDK 17 or later. Git is only needed to inspect the result.

### Build

macOS, Linux or Git Bash:

```bash
javac -d out $(find src -name '*.java')
```

PowerShell:

```powershell
javac -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
```

### Use

Run these from the folder you want to track. Replace `/path/to/bit` with the location of this project.

macOS, Linux or Git Bash:

```bash
export GIT_AUTHOR_NAME="Your Name"
export GIT_AUTHOR_EMAIL="you@example.com"

java -cp /path/to/bit/out bin.Bit init
java -cp /path/to/bit/out bin.Bit add .
echo "First commit" | java -cp /path/to/bit/out bin.Bit commit
```

PowerShell:

```powershell
$env:GIT_AUTHOR_NAME = "Your Name"
$env:GIT_AUTHOR_EMAIL = "you@example.com"

java -cp C:\path\to\bit\out bin.Bit init
java -cp C:\path\to\bit\out bin.Bit add .
"First commit" | java -cp C:\path\to\bit\out bin.Bit commit
```

The commit message is read from standard input.

### Check it with Git

```bash
git --git-dir=.bit fsck --full --strict
git --git-dir=.bit log --stat
git --git-dir=.bit ls-tree -r HEAD
```

## How it works

```mermaid
flowchart LR
    W[Working files] -->|add: file contents| O[(.bit/objects)]
    W -->|add: path, mode, object ID| I[.bit/index]
    I -->|commit: trees and commit| O
    I -->|commit: new commit ID| H[.bit/HEAD]
```

**Object store.** Every object is stored as `<type> <size>\0<content>`, compressed with zlib and named by the SHA-1 of its uncompressed bytes. Identical files therefore share one object. Each object is written to a temporary file and then moved into place atomically.

**Index.** The staging area is a binary file with a 12-byte header, padded entries sorted by path, and a trailing SHA-1 checksum. Loading fails if the checksum doesn't match.

**Trees.** At commit time, the flat list of paths in the index becomes a nested tree. Trees are stored from the bottom up, because each parent contains the IDs of its children.

**Locking.** `add` takes `index.lock` before it reads the index, so two processes can't overwrite each other's staged changes. New contents are written to the lock file, which then replaces the original in one atomic rename.

## Project structure

| Path | Responsibility |
| --- | --- |
| `src/bin/Bit.java` | Command-line entry point |
| `src/lib/DataSource.java` | Hashes, compresses and stores objects |
| `src/lib/Index.java` | Reads, writes and verifies the staging index |
| `src/lib/LockFile.java` | Exclusive locks and atomic replacement |
| `src/lib/Refs.java` | Reads and updates `HEAD` |
| `src/lib/WorkSpace.java` | Lists and reads working files |
| `src/lib/database/` | Blob, tree, commit and author models |
| `src/test/IndexTest.java` | Index tests |

## Tests

```bash
java -cp out test.IndexTest
```

The tests cover saving and reloading the index, replacing a file with a directory, rejecting a corrupted index and releasing the lock.

## Limitations

- Commands must be run from the root of the repository.
- There is no `status`, `log`, `diff`, `checkout`, branching, merging or remote support yet.
- Deleted files stay in the index, and there are no ignore rules.
- On Windows, all files are stored with mode `100644`.

## Roadmap

- [ ] `status` and `log`
- [ ] `diff` using the Myers algorithm
- [ ] Branches and `checkout`
- [ ] Three-way merge
