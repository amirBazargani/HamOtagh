#!/usr/bin/env bash
# Run from the extracted Git checkout on Linux, macOS or Git Bash.
set -euo pipefail
cd "$(dirname "$0")/.."
git rev-parse --is-inside-work-tree >/dev/null
test "$(git branch --show-current)" = main || { echo "Switch to main first." >&2; exit 1; }
if [[ -n "$(git status --porcelain)" ]]; then
    echo "Review and commit or set aside local edits first." >&2
    exit 1
fi
name="${1:-HamOtagh}"
[[ "$name" =~ ^[a-zA-Z0-9][a-zA-Z0-9_.-]*$ ]] || exit 1
owner="$(gh api --hostname github.com user --jq .login)"
repo="$owner/$name"
url="https://github.com/$repo.git"
if git remote get-url origin >/dev/null 2>&1; then
    [[ "$(git remote get-url origin)" = "$url" && "$(git remote get-url --push origin)" = "$url" ]] || {
        echo "Origin is different. No changes were made." >&2
        exit 1
    }
    [[ "$(GH_HOST=github.com gh repo view "$repo" --json visibility --jq .visibility)" = PUBLIC ]] || exit 1
else
    GH_HOST=github.com gh repo create "$repo" --public --description "Persian dormitory requests and roommate invitations • Kotlin, Compose, Room"
    git remote add origin "$url"
fi
authenticated_git() {
    git -c credential.helper= -c 'credential.helper=!gh auth git-credential' "$@"
}
last="$(authenticated_git ls-remote origin refs/heads/main | cut -f1)"
if [[ -n "$last" ]]; then
    git merge-base --is-ancestor "$last" main || { echo "Remote has separate history." >&2; exit 1; }
    range="$last..main"
else
    range=main
fi
# Keep each phase observable. Never force-push.
while IFS= read -r sha; do
    authenticated_git push origin "$sha:refs/heads/main"
done < <(git rev-list --first-parent --reverse "$range")
[[ "$(authenticated_git ls-remote origin refs/heads/main | cut -f1)" = "$(git rev-parse main)" ]]
GH_HOST=github.com gh repo view "$repo" --json url,visibility --jq '[.url, .visibility] | join(" ")'
