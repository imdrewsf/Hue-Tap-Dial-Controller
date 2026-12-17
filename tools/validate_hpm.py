# SPDX-License-Identifier: MIT
# Hue Tap Dial Controller v0.1.9 beta
#
# MIT License
#
# Copyright (c) 2026 Andrew Peck
#
# Permission is hereby granted, free of charge, to any person obtaining a copy
# of this software and associated documentation files (the "Software"), to deal
# in the Software without restriction, including without limitation the rights
# to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
# copies of the Software, and to permit persons to whom the Software is
# furnished to do so, subject to the following conditions:
#
# The above copyright notice and this permission notice shall be included in all
# copies or substantial portions of the Software.
#
# THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
# IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
# FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
# AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
# LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
# OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
# SOFTWARE.

"""Static checks for the HTDC repository and HPM manifest."""
import json
import re
import uuid
from pathlib import Path
from urllib.parse import urlparse

ROOT = Path(__file__).resolve().parents[1]
manifest = json.loads((ROOT / "hpm/packageManifest.json").read_text())
repository = json.loads((ROOT / "hpm/repository.json").read_text())
rawbase = "https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/"
namespace = "imdrewsf"
assert manifest["packageName"] == repository["packages"][0]["name"]
assert manifest["author"] == repository["author"] == "Andrew Peck"
assert repository["packages"][0]["location"] == rawbase + "hpm/packageManifest.json"
assert re.fullmatch(r"\d+\.\d+\.\d+", manifest["version"])
assert len(manifest["apps"]) == 2 and len(manifest["drivers"]) == 11
assert manifest["apps"][0]["name"] == "Hue Tap Dial Controller"
ids = set()
for category in ("apps", "drivers"):
    paths = set()
    for entry in manifest[category]:
        uid = uuid.UUID(entry["id"])
        assert uid not in ids
        ids.add(uid)
        assert entry["namespace"] == namespace
        assert entry["required"] is True and entry["oauth"] is False
        assert entry["location"].startswith(rawbase + category + "/")
        path = ROOT / entry["location"].removeprefix(rawbase)
        assert path.is_file() and path not in paths
        paths.add(path)
        source = path.read_text()
        assert re.search(r"definition\(name:\s*'" + re.escape(entry["name"]) + r"'", source)
        assert re.search(r"namespace:\s*'imdrewsf'", source)
        assert re.search(r"author:\s*'Andrew Peck'", source)
        assert "lpcsoft.htdc" not in source
        assert "SPDX-License-Identifier: MIT" in source
        assert "Copyright (c) 2026 Andrew Peck" in source
        assert "THE SOFTWARE IS PROVIDED" in source
        assert "Hue Tap Dial Controller v" + manifest["version"] + " beta" in source
    assert paths == set((ROOT / category).glob("*.groovy"))
parent = (ROOT / "apps/hue-tap-dial-controller.groovy").read_text()
child = (ROOT / "apps/hue-tap-dial-function.groovy").read_text()
assert "parent:'imdrewsf:Hue Tap Dial Controller'" in child
assert "addChildApp('imdrewsf'" in parent
assert "addChildDevice('imdrewsf'" in parent and "addChildDevice('imdrewsf'" in child
assert "MIT License" in (ROOT / "LICENSE").read_text()
assert manifest["version"] + " beta" in parent
assert manifest["version"] + " beta" in child
# Output choices and compatibility with saved settings.
assert "options:[virtual:'Virtual only',direct:'Direct target control']" in child
assert "combined:'Direct and virtual'" not in child
assert "settings.delivery in ['direct','combined']" in child
assert "app.updateSetting('delivery',[type:'enum',value:'direct'])" in child
assert "def mainPage() {\n    migrateDelivery()" in child
assert "void initialize() {\n    migrateDelivery()" in child
assert "if (key == 'delivery' && value == 'combined') value = 'direct'" in child
assert "key == 'delivery' && entry.value == 'combined'" in child
assert "virtualDevice()?.publishValue(q,force)" in child
assert "if (output && direct()" in child
assert "Dimmer (brightness)" in child
for link in re.findall(r"\]\((docs/[^)]+)\)", (ROOT / "README.md").read_text()):
    assert (ROOT / link).is_file(), link
# Keep notices in valid JSON string fields, without adding JSON comments.
for contents in (manifest["releaseNotes"], repository["packages"][0]["description"]):
    assert "Copyright (c) 2026 Andrew Peck" in contents
    assert "MIT License" in contents
for doc in ("README.md", "CHANGELOG.md", "PUBLISHING.md"):
    contents = (ROOT / doc).read_text()
    assert "Andrew Peck" in contents and "MIT License" in contents
    assert "SPDX-License-Identifier: MIT" in contents
expected_guides = {f"HTDC-v{manifest['version']}-User-Guide.{ext}" for ext in ("docx", "pdf")}
assert {p.name for p in (ROOT / "docs").iterdir() if p.is_file()} == expected_guides
assert "Initial public beta" in manifest["releaseNotes"]
print("PASS: 2 apps, 11 drivers, 13 unique UUIDs, exact metadata, source paths, license headers and documentation links.")
print("Static validation only. Hosted URL and live hub tests are separate.")
