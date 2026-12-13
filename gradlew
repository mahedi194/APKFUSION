#!/usr/bin/env sh
# This is a fallback launcher, not the official Gradle Wrapper.
# GitHub Actions installs the pinned Gradle distribution directly.
set -eu
if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle is not installed. Use the GitHub Actions workflow or install Gradle 8.9." >&2
  exit 1
fi
exec gradle "$@"
