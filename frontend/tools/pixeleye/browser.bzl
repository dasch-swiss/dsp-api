"""@headless_browser: the Chromium that takes the Pixeleye snapshots, with the libraries and fonts it needs.

The snapshots run as Bazel actions on the NativeLink workers, which have no browser libraries and
almost no fonts installed. The repository brings everything along, so a snapshot does not depend
on the machine that takes it: Chrome for Testing's headless shell, the Ubuntu 24.04 libraries it
loads that a bare host lacks, and the fonts. The packages come from snapshot.ubuntu.com, whose
URLs never change.

`chrome` is the executable to hand Playwright: it puts the libraries on LD_LIBRARY_PATH and points
fontconfig at `fonts.conf`, which sees the shipped fonts only.

Bumping Playwright (`playwright-core` in `frontend/package.json`) means bumping CHROME to the
headless shell of the Chromium revision that Playwright release names in its `browsers.json`.
"""

CHROME = struct(
    url = "https://storage.googleapis.com/chrome-for-testing-public/149.0.7827.55/linux64/chrome-headless-shell-linux64.zip",
    sha256 = "410c9407d5de3fea80d9398666be06f2aa09154a3fa7b327dc254e336bb4c4b7",
)

_UBUNTU = "https://snapshot.ubuntu.com/ubuntu/20261207T000000Z/pool/main/"

# The headless shell's libraries that a minimal Ubuntu 24.04 host lacks (found with ldd on a
# NativeLink worker), their dependencies that it lacks too, and the fonts.
DEBS = {
    "a/alsa-lib/libasound2t64_1.2.11-1ubuntu0.6_amd64.deb": "6a06c3182e0299803bc51b58ba0b00ebdc675913df537a1560b3b47c4054582f",
    "a/at-spi2-core/libatk-bridge2.0-0t64_2.52.0-1build1_amd64.deb": "22b7d47e3c0f7953a78d3cfd309d1b20771085de9220fbe610c0989b9e808c9b",
    "a/at-spi2-core/libatk1.0-0t64_2.52.0-1build1_amd64.deb": "42c5d4b00954f17c2c3c4b866844f691eb8b6d57bf08b59203e65f12dc84a4f9",
    "a/at-spi2-core/libatspi2.0-0t64_2.52.0-1build1_amd64.deb": "d686ace4080eca9c2d6ce8de69392a5ac56c846701894c0858922d4ce341a1d7",
    "f/fonts-dejavu/fonts-dejavu-core_2.37-8_all.deb": "40049660c194f3b8a2541fc7369efebb10e9f94bdac836a2f38fafedd10fa73a",
    "f/fonts-liberation/fonts-liberation_2.1.5-3_all.deb": "065c2ab1abc9108b17d401016dc594b79750904390f095845c93bb06e1153acc",
    "f/fonts-noto-color-emoji/fonts-noto-color-emoji_2.047-0ubuntu0.24.04.1_all.deb": "b102b62ce6a7313315223cff5e052bdf8fc0ad162c9e961ce0dc2202bc139ce2",
    "libx/libxcomposite/libxcomposite1_0.4.5-1build3_amd64.deb": "a12d5d9ae70b798cbbf284080eae32b87367561fc9c24492f641b8860ac0f308",
    "libx/libxdamage/libxdamage1_1.1.6-1build1_amd64.deb": "6891faf325e996ebd28ef53ebb9c043dc96f67327500490affc3e89d366d35ed",
    "libx/libxfixes/libxfixes3_6.0.0-2build1_amd64.deb": "0ee1015cccd063249e01c0cd0bf45f513c8ac9a1e5e485070c12e69192455e4a",
    "libx/libxi/libxi6_1.8.1-1ubuntu0.1_amd64.deb": "6838f80980571efd51abd1a7b0f84c5d466c7a57b32bc98dd4b1801b2c358173",
    "libx/libxrandr/libxrandr2_1.5.2-2build1_amd64.deb": "f2955a5e594f5724b58ad241d9231ea191cb36574a0d5e5ca6b661cd41d6256d",
    "libx/libxrender/libxrender1_0.9.10-1.1ubuntu0.1_amd64.deb": "6dfbda7f30bc5c77515622aed7b24e44e38a3c6a317d981894ab1eaafe55bd39",
    "m/mesa/libgbm1_25.2.8-0ubuntu0.24.04.5_amd64.deb": "e841e7d681bec57ffff70df1a9950e5ff42b0f6def7d1a98d7e8671b180bbbe8",
}

# Generic families resolve to the shipped fonts. A directory with prefix="relative" is relative
# to this file, and the cache goes to the launcher's temporary XDG_CACHE_HOME.
_FONTS_CONF = """<?xml version="1.0"?>
<!DOCTYPE fontconfig SYSTEM "fonts.dtd">
<fontconfig>
  <dir prefix="relative">usr/share/fonts</dir>
  <cachedir prefix="xdg">fontconfig</cachedir>
  <alias><family>sans-serif</family><prefer><family>Liberation Sans</family></prefer></alias>
  <alias><family>serif</family><prefer><family>Liberation Serif</family></prefer></alias>
  <alias><family>monospace</family><prefer><family>Liberation Mono</family></prefer></alias>
  <alias><family>emoji</family><prefer><family>Noto Color Emoji</family></prefer></alias>
</fontconfig>
"""

_LAUNCHER = """#!/bin/sh
here=$(dirname "$0")
export LD_LIBRARY_PATH="$here/usr/lib/x86_64-linux-gnu${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
export FONTCONFIG_FILE="$here/fonts.conf"
XDG_CACHE_HOME=$(mktemp -d)
export XDG_CACHE_HOME
exec "$here/chrome-headless-shell-linux64/chrome-headless-shell" "$@"
"""

_BUILD = """package(default_visibility = ["//visibility:public"])

exports_files(["chrome"])

filegroup(
    name = "files",
    srcs = glob(["**"], exclude = ["BUILD.bazel", "REPO.bazel"]),
)
"""

def _headless_browser_impl(rctx):
    rctx.download_and_extract(url = CHROME.url, sha256 = CHROME.sha256)
    for path, sha256 in DEBS.items():
        # A .deb holds its files in a data.tar.* beside the package metadata.
        rctx.download_and_extract(url = _UBUNTU + path, sha256 = sha256, type = "deb", output = "deb")
        data = [f for f in rctx.path("deb").readdir() if f.basename.startswith("data.tar")][0]
        rctx.extract(data)
        rctx.delete("deb")
    rctx.delete("usr/share/doc")
    rctx.file("fonts.conf", _FONTS_CONF)
    rctx.file("chrome", _LAUNCHER, executable = True)
    rctx.file("BUILD.bazel", _BUILD)

_headless_browser = repository_rule(implementation = _headless_browser_impl)

def _browser_impl(_mctx):
    _headless_browser(name = "headless_browser")

browser = module_extension(implementation = _browser_impl)
