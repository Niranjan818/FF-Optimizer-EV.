"""Static checks for Heaven Society Free Fire Booster.

These tests read source text only; they do not build or run the app.
Run from the repo root:  python3 -m unittest discover -s tests -v
"""

import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "src/com/ev/ffoptimizer/MainActivity.java").read_text(encoding="utf-8")
MANIFEST = (ROOT / "AndroidManifest.xml").read_text(encoding="utf-8")
README = (ROOT / "README.md").read_text(encoding="utf-8")
BUILD = (ROOT / "build.sh").read_text(encoding="utf-8")


class ManifestTests(unittest.TestCase):
    def test_manifest_is_well_formed_xml(self):
        ET.fromstring(MANIFEST)

    def test_no_internet_permission(self):
        self.assertNotIn("android.permission.INTERNET", MANIFEST)

    def test_version_is_aligned(self):
        self.assertIn('android:versionCode="20"', MANIFEST)
        self.assertIn('android:versionName="2.0"', MANIFEST)
        self.assertIn("HEAVEN SOCIETY", MAIN)
        self.assertIn("2.0", README)

    def test_launcher_icon_resource_exists(self):
        self.assertIn("@drawable/ic_launcher", MANIFEST)
        icon = ROOT / "res/drawable/ic_launcher.xml"
        self.assertTrue(icon.is_file())
        ET.fromstring(icon.read_text(encoding="utf-8"))


class SafetyTests(unittest.TestCase):
    def test_no_network_or_root_code(self):
        for banned in (
            "HttpURLConnection",
            "java.net.URL",
            "WebView",
            "Runtime.getRuntime().exec",
            "ProcessBuilder",
            "su -c",
        ):
            self.assertNotIn(banned, MAIN)

    def test_no_absolute_ban_safe_claim(self):
        self.assertNotIn("BAN-SAFE", MAIN)
        self.assertNotIn("BAN-SAFE", README)

    def test_protected_apps_allowlist_is_wired_into_boost(self):
        self.assertIn("protected_packages", MAIN)
        self.assertIn("ex.addAll(protectedPackages())", MAIN)
        self.assertIn("setProtectedPackage", MAIN)
        self.assertIn("buildProtectedAppsCard", MAIN)

    def test_dnd_and_timeout_are_saved_and_restored(self):
        self.assertIn("saveGamingSettingsIfNeeded()", MAIN)
        self.assertIn("restoreGamingSettings()", MAIN)
        self.assertIn("saved_dnd_filter", MAIN)
        self.assertIn("saved_screen_timeout", MAIN)
        # Original values are only saved once, never overwritten by a boost.
        self.assertIn("!prefs.contains(PREF_SAVED_DND_FILTER)", MAIN)
        self.assertIn("!prefs.contains(PREF_SAVED_SCREEN_TIMEOUT)", MAIN)

    def test_unknown_packages_are_not_killed(self):
        self.assertIn("Unknown package state: do not close it.", MAIN)


class BuildTests(unittest.TestCase):
    def test_build_script_has_no_personal_paths(self):
        self.assertNotIn("your_files", BUILD)
        self.assertNotIn(str(Path.home()), BUILD)

    def test_build_script_supports_release_signing(self):
        self.assertIn("KEYSTORE", BUILD)
        self.assertIn("DEBUG", BUILD)

    def test_heaven_society_branding_and_compact_ui(self):
        self.assertIn('android:label="Heaven Society"', MANIFEST)
        self.assertIn("Ready check", MAIN)
        self.assertIn("Trust & privacy", MAIN)
        self.assertIn("ensureGamesPageBuilt", MAIN)
        self.assertIn('{"Home", "Games", "Settings"}', MAIN)

    def test_readme_documents_permissions_and_build(self):
        for text in ("QUERY_ALL_PACKAGES", "Protected apps", "./build.sh"):
            self.assertIn(text, README)


if __name__ == "__main__":
    unittest.main()
