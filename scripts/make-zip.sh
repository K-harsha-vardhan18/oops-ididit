#!/bin/sh
# Builds the submission ZIP from the last commit, into submission/.
#   scripts/make-zip.sh
#   scripts/make-zip.sh --ignore-uncommitted    leave out changes that are not committed
cd "$(dirname "$0")/.." || exit 1

if ! commit=$(git rev-parse --short=8 HEAD 2>/dev/null) || [ ! -e .git ]; then
  echo "This is not a git copy of the project. The ZIP is made from the last commit, so git is needed."
  exit 1
fi

changes=$(git status --porcelain)
if [ -n "$changes" ]; then
  echo "These changes are not committed, so they would be missing from the ZIP:"
  echo "$changes"
  if [ "$1" != "--ignore-uncommitted" ]; then
    echo "No ZIP was made. Commit them first, or add --ignore-uncommitted to leave them out."
    exit 1
  fi
  echo "Going on without them."
fi

zip="submission/meet-the-ambulance-$commit.zip"
mkdir -p submission
# The two settings give the same line ends on every computer.
git -c core.autocrlf=false -c core.eol=lf archive --format=zip --prefix=meet-the-ambulance/ -o "$zip" HEAD || exit 1

files=$(git ls-tree -r --name-only HEAD)
unwanted=$(echo "$files" | grep -Ei '(^|/)(\.git|node_modules|target|dist|superset|submission)/|(^|/)\.env$|\.local$|\.(log|db)$')
if [ -n "$unwanted" ]; then
  rm -f "$zip"
  echo "No ZIP was made. These files must not be in it:"
  echo "$unwanted"
  exit 1
fi

echo "Made $zip from commit $commit on branch $(git branch --show-current)"
echo "Size: $(($(wc -c < "$zip") / 1024)) KB, $(echo "$files" | wc -l | tr -d ' ') files"
echo
echo "Files by folder:"
echo "$files" | awk -F/ '{ count[NF > 1 ? $1 "/" : "(top folder)"]++ } END { for (name in count) printf "%6d  %s\n", count[name], name }' | sort -k2
