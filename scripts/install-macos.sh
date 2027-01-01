#!/bin/sh
# Installs or updates Gamerlogue on macOS from the newest GitHub release. The app is not notarized: files fetched with
# curl get no quarantine flag, so Gatekeeper doesn't block it.
set -eu

fail() {
    echo "Error: $1" >&2
    exit 1
}

# In a function, so that a partially downloaded script runs nothing.
main() {
    app=/Applications/Gamerlogue.app

    [ "$(uname -s)" = Darwin ] || fail "this script is for macOS only."
    # Not `uname -m`, which says x86_64 in a shell running under Rosetta.
    [ "$(sysctl -n hw.optional.arm64 2>/dev/null)" = 1 ] || fail "Gamerlogue needs a Mac with Apple silicon."
    if pgrep -x gamerlogue >/dev/null; then fail "quit Gamerlogue and try again."; fi

    # Not /releases/latest: it skips the pre-releases. The newest release may have no macOS build.
    releases=$(curl -fsSL https://api.github.com/repos/gamerlogue/app/releases) || fail "could not read the releases."
    url=$(echo "$releases" | grep -o 'https://[^"]*-mac-arm64\.dmg' | head -n 1)
    [ -n "$url" ] || fail "no macOS build found in the releases."

    tmp=$(mktemp -d)
    trap 'hdiutil detach -quiet "$tmp/mount" 2>/dev/null || true; rm -rf "$tmp" "$app.new"' EXIT
    trap 'exit 1' INT TERM

    echo "Downloading $url"
    curl -fL --progress-bar -o "$tmp/gamerlogue.dmg" "$url"
    hdiutil attach -quiet -nobrowse -readonly -mountpoint "$tmp/mount" "$tmp/gamerlogue.dmg"

    # Copied beside the installed app first: a failed copy leaves that one untouched.
    rm -rf "$app.new"
    ditto "$tmp/mount/Gamerlogue.app" "$app.new"
    codesign --verify --deep --strict "$app.new"
    rm -rf "$app"
    mv "$app.new" "$app"
    echo "Installed $app"
}

main
